# Gym CRM – Docker setup

Files: `Dockerfile` (multi-stage, non-root JRE 21 image), `.dockerignore`, `compose.yml` (app + PostgreSQL), `.env.example`.

The app runs with the existing Spring `dev` profile (`application-dev.properties`), which reads `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` from the environment. `JWT_SECRET` is also injected at startup. No credentials are in the image. Logs go to stdout (Spring Boot default).
The DB host in `DB_URL` is the Compose service name `db` (`jdbc:postgresql://db:5432/...`), reachable over the `gymcrm-net` network.

## 1. Configure
```powershell
Copy-Item .env.example .env     # then edit the values (.env is git-ignored)
```

## 2. Build and run
```powershell
docker compose build                 # builds image gymcrm-app:1.0
docker compose up -d                 # starts db, then app (waits for db healthcheck)
```

Without Compose (manual equivalent):
```powershell
docker build -t gymcrm-app:1.0 .
docker network create gymcrm-net
docker run -d --name gymcrm-db --network gymcrm-net -e POSTGRES_DB=gymcrm-dev -e POSTGRES_USER=gymcrm_dev -e POSTGRES_PASSWORD=change-me postgres:16-alpine
docker run -d --name gymcrm-app --network gymcrm-net -p 8080:8080 -e SPRING_PROFILES_ACTIVE=dev -e DB_URL=jdbc:postgresql://gymcrm-db:5432/gymcrm-dev -e DB_USERNAME=gymcrm_dev -e DB_PASSWORD=change-me -e JWT_SECRET=random-string-of-at-least-32-chars gymcrm-app:1.0
```

## 3. Verify
```powershell
docker compose ps                                   # both should be (healthy)
curl.exe localhost:8080/actuator/health             # {"status":"UP", db: UP ...}
docker logs gymcrm-app                              # or: docker compose logs -f
docker exec -it gymcrm-app sh                       # diagnostic shell

# Store data
curl.exe -X POST localhost:8080/trainees -H "Content-Type: application/json" -d '{\"firstName\":\"John\",\"lastName\":\"Doe\",\"address\":\"Tbilisi\"}'
# -> returns username + generated password
curl.exe -X POST localhost:8080/auth/login -H "Content-Type: application/json" -d '{\"username\":\"John.Doe\",\"password\":\"<password>\"}'
# Retrieve data (use the returned token)
curl.exe -H "Authorization: Bearer <token>" localhost:8080/trainees/John.Doe
curl.exe -H "Authorization: Bearer <token>" localhost:8080/training-types
```
Swagger UI: http://localhost:8080/swagger-ui.html

## 4. Stop / restart
```powershell
docker compose restart app          # app reconnects to db; data is still there (check HikariPool in logs)
docker compose stop && docker compose start
docker compose down                 # remove containers, keep data volume
docker compose down -v              # also delete database data
```


## Microservices stack

`compose.yml` runs `db`, `activemq` (ActiveMQ Classic broker), `mongo` (workload summaries), `eureka` (Discovery Server, `eureka-server/`), `trainer-workload` (`trainer-workload-service/`, 2 replicas by default) and `app` (Gym CRM), each with its own image and healthcheck.

    docker compose up -d --build
    docker compose ps                                  # every service should become (healthy)
    docker compose logs -f trainer-workload            # logs of all workload replicas
    curl http://localhost:8761                         # Eureka dashboard: GYM-CRM and TRAINER-WORKLOAD-SERVICE registered
    curl http://localhost:8081/actuator/health         # Trainer Workload health (replicas use ports 8081-8085)
    curl http://localhost:8081/swagger-ui.html         # Trainer Workload Swagger contract
    start http://localhost:8161/admin/queues.jsp       # ActiveMQ console (ACTIVEMQ_WEB_USER / ACTIVEMQ_WEB_PASSWORD)

Startup: `eureka` and `activemq` must be healthy before `trainer-workload` and `app` start; `trainer-workload` also waits for `mongo`.

### Workload storage (MongoDB)

The workload service keeps one document per trainer in the `trainer_workloads` collection: username, first name, last name, status (boolean) and a list of years, each with a list of months holding the numeric `trainingsSummaryDuration`.

- Indexes: unique `trainer_username_uq` on `trainerUsername`, compound `trainer_first_name_last_name_idx` on `trainerFirstName` + `trainerLastName` (used by `GET /api/trainer-workloads?firstName=..&lastName=..`).
- Documents are validated before every save and use optimistic locking, so a concurrent update is rolled back and the message redelivered.
- Connection: `MONGODB_URI` (required in `stg` and `prod`, defaults to `mongodb://localhost:27017/trainer_workload` in `local` and `dev`); compose builds it from `MONGO_USER` / `MONGO_PASSWORD`.

### Transaction logging

Every REST request to either application gets a transaction id: the `X-Transaction-Id` request header when it is safe (letters, digits and dashes, up to 64 characters), otherwise a generated UUID. The id is returned in the response header, printed in every log line as `[txId=...]`, and sent with each workload message as the `transactionId` JMS property, so one id follows a training from Gym CRM into the workload service.

- Transaction level: `Transaction started / completed / failed` with method and path (or JMS message id), outcome and duration.
- Operation level: `Operation [search] / [create] / [update] / [save]` lines inside a transaction.

### Asynchronous communication (ActiveMQ)

Gym CRM no longer calls the workload service over REST. When a training is added or a trainee is deleted it publishes a JSON message to the `trainer.workload.updates` queue; the workload service consumes it with a Spring `@JmsListener`.

- Messages are sent only after the database transaction commits, so a rolled back operation never changes a trainer workload. If the broker is unreachable the failure is logged and the user request still succeeds.
- Each message carries `JMSXGroupID = trainer username`, so updates of one trainer are always processed in order while different trainers are processed in parallel.
- Horizontal scaling: every replica competes for messages on the same queue, and each replica runs `WORKLOAD_MIN_CONSUMERS`..`WORKLOAD_MAX_CONSUMERS` concurrent consumers. Scale with `docker compose up -d --scale trainer-workload=4`.
- Messages with missing required information are moved to `trainer.workload.updates.dlq` with a `deadLetterReason` property.
- Messages that cannot be read (broken JSON) or keep failing are rolled back and redelivered with exponential back-off (3 times in dev, 5 in prod); after that the broker moves them to `ActiveMQ.DLQ`.
- Broker URL, credentials, consumer concurrency and redelivery are configured per Spring profile (`local`, `dev`, `stg`, `prod`) and can be overridden with `ACTIVEMQ_BROKER_URL`, `ACTIVEMQ_USER`, `ACTIVEMQ_PASSWORD`, `WORKLOAD_QUEUE`, `WORKLOAD_DLQ`.

Failure demo: `docker compose stop trainer-workload`, add a few trainings (they wait in the queue, see the ActiveMQ console), `docker compose start trainer-workload` and the backlog is processed.

Run without Docker: start a broker (`docker run -d -p 61616:61616 -p 8161:8161 apache/activemq-classic:6.1.3`) and MongoDB (`docker run -d -p 27017:27017 mongo:7.0`), then run both applications with the default `local` profile.
