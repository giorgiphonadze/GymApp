package com.gymcrm.workload.repository;

import com.gymcrm.workload.model.TrainerWorkload;

import java.util.Optional;

public interface TrainerWorkloadRepository {

    TrainerWorkload getOrCreate(String username);

    Optional<TrainerWorkload> findByUsername(String username);
}

