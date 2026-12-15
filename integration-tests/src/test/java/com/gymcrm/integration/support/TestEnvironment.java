package com.gymcrm.integration.support;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.apache.activemq.broker.BrokerService;
import org.apache.activemq.broker.TransportConnector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * The shared infrastructure of one test run: an ActiveMQ broker, a MongoDB server and both microservices started
 * from their jars. Every service talks to the others only over the network, as in a real deployment.
 */
public final class TestEnvironment {
    private static final Logger log = LoggerFactory.getLogger(TestEnvironment.class);
    private static TestEnvironment current;

    private final BrokerService broker;
    private final MongoServer mongo;
    private final ServiceProcess gymCrm;
    private final ServiceProcess workloadService;

    private TestEnvironment(BrokerService broker, MongoServer mongo, ServiceProcess gymCrm,
                            ServiceProcess workloadService) {
        this.broker = broker;
        this.mongo = mongo;
        this.gymCrm = gymCrm;
        this.workloadService = workloadService;
    }

    public static synchronized void start() {
        if (current != null) {
            return;
        }
        BrokerService broker = startBroker();
        String brokerUrl = connectUri(broker);
        MongoServer mongo = new MongoServer(new MemoryBackend());
        InetSocketAddress mongoAddress = mongo.bind();
        String mongoUri = "mongodb://" + mongoAddress.getHostString() + ":" + mongoAddress.getPort() + "/trainer_workload";
        log.info("Started ActiveMQ at {} and MongoDB at {}", brokerUrl, mongoUri);

        Path logs = Path.of(System.getProperty("integration.logs.dir", "target/integration-logs"));
        CompletableFuture<ServiceProcess> gymCrm = CompletableFuture.supplyAsync(() -> ServiceProcess.start(
                "gym-crm", jar("gym.app.jar"), freePort(), List.of(
                        "--spring.profiles.active=local",
                        "--spring.activemq.broker-url=" + brokerUrl,
                        "--spring.jpa.show-sql=false"), logs));
        CompletableFuture<ServiceProcess> workloadService = CompletableFuture.supplyAsync(() -> ServiceProcess.start(
                "trainer-workload-service", jar("workload.service.jar"), freePort(), List.of(
                        "--spring.profiles.active=local",
                        "--eureka.client.enabled=false",
                        "--spring.activemq.broker-url=" + brokerUrl,
                        "--spring.data.mongodb.uri=" + mongoUri,
                        "--management.health.mongo.enabled=false"), logs));

        try {
            current = new TestEnvironment(broker, mongo, gymCrm.join(), workloadService.join());
        } catch (CompletionException e) {
            log.error("Integration test environment could not be started", e.getCause());
            gymCrm.thenAccept(ServiceProcess::stop);
            workloadService.thenAccept(ServiceProcess::stop);
            stopInfrastructure(broker, mongo);
            throw e;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(TestEnvironment::stop));
    }

    public static synchronized void stop() {
        if (current == null) {
            return;
        }
        current.gymCrm.stop();
        current.workloadService.stop();
        stopInfrastructure(current.broker, current.mongo);
        current = null;
        log.info("Integration test environment stopped");
    }

    public static synchronized TestEnvironment current() {
        if (current == null) {
            throw new IllegalStateException("The integration test environment has not been started");
        }
        return current;
    }

    public String gymCrmUrl() {
        return gymCrm.baseUrl();
    }

    public String workloadServiceUrl() {
        return workloadService.baseUrl();
    }

    private static BrokerService startBroker() {
        try {
            BrokerService broker = new BrokerService();
            broker.setBrokerName("integration-test-broker");
            broker.setPersistent(false);
            broker.setUseJmx(false);
            broker.addConnector("tcp://127.0.0.1:0");
            broker.start();
            broker.waitUntilStarted();
            return broker;
        } catch (Exception e) {
            throw new IllegalStateException("Could not start the ActiveMQ broker", e);
        }
    }

    private static String connectUri(BrokerService broker) {
        try {
            TransportConnector connector = broker.getTransportConnectors().get(0);
            return connector.getConnectUri().toString();
        } catch (Exception e) {
            throw new IllegalStateException("ActiveMQ broker has no usable connector", e);
        }
    }

    private static void stopInfrastructure(BrokerService broker, MongoServer mongo) {
        mongo.shutdownNow();
        try {
            broker.stop();
        } catch (Exception e) {
            log.warn("ActiveMQ broker did not stop cleanly", e);
        }
    }

    private static Path jar(String property) {
        String location = System.getProperty(property);
        if (location == null) {
            throw new IllegalStateException("System property " + property + " must point to the service jar");
        }
        return Path.of(location).toAbsolutePath().normalize();
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException("No free port available", e);
        }
    }
}
