package com.gymcrm.client;

import com.gymcrm.dto.TrainerWorkloadRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
public class TrainerWorkloadClientFallbackFactory implements FallbackFactory<TrainerWorkloadClient> {
    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadClientFallbackFactory.class);

    @Override
    public TrainerWorkloadClient create(Throwable cause) {
        return request -> log.warn("Trainer workload service unavailable, {} workload update for trainer {} on {} was not delivered: {}",
                request.actionType(), request.trainerUsername(), request.trainingDate(), cause.toString());
    }
}

