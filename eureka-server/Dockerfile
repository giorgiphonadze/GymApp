# syntax=docker/dockerfile:1

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S eureka && adduser -S eureka -G eureka
WORKDIR /app
COPY --from=build /workspace/target/eureka-server-*.jar app.jar
USER eureka
EXPOSE 8761
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

