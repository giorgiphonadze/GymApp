package com.gymcrm.workload.repository;

import com.gymcrm.workload.model.TrainerWorkload;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryTrainerWorkloadRepository implements TrainerWorkloadRepository {
    private final Map<String, TrainerWorkload> storage = new ConcurrentHashMap<>();

    @Override
    public TrainerWorkload getOrCreate(String username) {
        return storage.computeIfAbsent(username, TrainerWorkload::new);
    }

    @Override
    public Optional<TrainerWorkload> findByUsername(String username) {
        return Optional.ofNullable(storage.get(username));
    }
}

