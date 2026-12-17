package com.gymcrm.workload.support;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import java.net.InetSocketAddress;

@TestConfiguration(proxyBeanMethods = false)
public class InMemoryMongoConfig {

    @Bean(destroyMethod = "shutdownNow")
    public MongoServer mongoServer() {
        return new MongoServer(new MemoryBackend());
    }

    @Bean(destroyMethod = "close")
    public MongoClient mongoClient(MongoServer mongoServer) {
        InetSocketAddress address = mongoServer.bind();
        return MongoClients.create("mongodb://" + address.getHostString() + ":" + address.getPort());
    }
}
