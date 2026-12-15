package com.gymcrm.integration.support;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;

/**
 * A Spring Boot service started from its executable jar in a separate JVM, exactly as it runs in production.
 */
public final class ServiceProcess {
    private static final Logger log = LoggerFactory.getLogger(ServiceProcess.class);
    private static final Duration STARTUP_TIMEOUT = Duration.ofMinutes(3);
    private static final Duration SHUTDOWN_TIMEOUT = Duration.ofSeconds(15);

    private final String name;
    private final Process process;
    private final String baseUrl;

    private ServiceProcess(String name, Process process, String baseUrl) {
        this.name = name;
        this.process = process;
        this.baseUrl = baseUrl;
    }

    public static ServiceProcess start(String name, Path jar, int port, List<String> arguments, Path logDirectory) {
        if (!Files.isRegularFile(jar)) {
            throw new IllegalStateException("Executable jar of " + name + " not found at " + jar
                    + ". Build it first with 'mvn package -DskipTests'.");
        }
        List<String> command = new ArrayList<>(List.of(javaExecutable(), "-jar", jar.toString(),
                "--server.port=" + port));
        command.addAll(arguments);
        Path logFile = logDirectory.resolve(name + ".log");
        log.info("Starting {} on port {} from {}, output goes to {}", name, port, jar, logFile);
        try {
            Files.createDirectories(logDirectory);
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .redirectOutput(logFile.toFile())
                    .start();
            ServiceProcess service = new ServiceProcess(name, process, "http://localhost:" + port);
            service.awaitHealthy(logFile);
            return service;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not start " + name, e);
        }
    }

    public String baseUrl() {
        return baseUrl;
    }

    public void stop() {
        log.info("Stopping {}", name);
        process.destroy();
        try {
            if (!process.waitFor(SHUTDOWN_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) {
                log.warn("{} did not stop within {}, killing it", name, SHUTDOWN_TIMEOUT);
                process.destroyForcibly();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
        }
    }

    private void awaitHealthy(Path logFile) {
        HttpJsonClient client = new HttpJsonClient(baseUrl);
        long startedAt = System.nanoTime();
        try {
            await().atMost(STARTUP_TIMEOUT)
                    .pollInterval(Duration.ofSeconds(1))
                    .ignoreExceptions()
                    .failFast(name + " exited during startup, see " + logFile, () -> !process.isAlive())
                    .until(() -> client.get("/actuator/health", null).status() == 200);
        } catch (RuntimeException e) {
            stop();
            throw e;
        }
        log.info("{} is healthy after {} s", name, TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - startedAt));
    }

    private static String javaExecutable() {
        return Path.of(System.getProperty("java.home"), "bin", "java").toString();
    }
}
