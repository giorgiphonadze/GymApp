package com.gymcrm.workload.service;

import com.gymcrm.workload.dto.WorkloadSummaryResponse;
import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import com.gymcrm.workload.exception.TrainerNotFoundException;
import com.gymcrm.workload.model.ActionType;
import com.gymcrm.workload.model.TrainerWorkload;
import com.gymcrm.workload.repository.TrainerWorkloadRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TrainerWorkloadService {
    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadService.class);

    private final TrainerWorkloadRepository repository;

    public TrainerWorkloadService(TrainerWorkloadRepository repository) {
        this.repository = repository;
    }

    public void update(WorkloadUpdateRequest request) {
        TrainerWorkload workload = repository.getOrCreate(request.trainerUsername());
        workload.updateProfile(request.trainerFirstName(), request.trainerLastName(), request.isActive());
        long delta = request.actionType() == ActionType.ADD
                ? request.trainingDurationMinutes()
                : -request.trainingDurationMinutes();
        long total = workload.adjustMinutes(request.trainingDate().getYear(), request.trainingDate().getMonthValue(), delta);
        log.info("Applied {} of {} minutes for trainer {}, month total is now {}",
                request.actionType(), request.trainingDurationMinutes(), request.trainerUsername(), total);
    }

    public WorkloadSummaryResponse getSummary(String username) {
        TrainerWorkload workload = repository.findByUsername(username)
                .orElseThrow(() -> new TrainerNotFoundException(username));
        log.debug("Returning workload summary for trainer {}", username);
        return new WorkloadSummaryResponse(workload.getUsername(), workload.getFirstName(), workload.getLastName(),
                workload.isActive(), workload.snapshot());
    }
}

