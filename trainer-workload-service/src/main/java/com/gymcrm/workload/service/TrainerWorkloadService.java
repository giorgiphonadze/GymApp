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

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class TrainerWorkloadService {
    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadService.class);

    private final TrainerWorkloadRepository repository;

    public TrainerWorkloadService(TrainerWorkloadRepository repository) {
        this.repository = repository;
    }

    public void update(WorkloadUpdateRequest request) {
        String username = request.trainerUsername();
        Optional<TrainerWorkload> existing = findByUsername(username);
        if (existing.isEmpty() && request.actionType() == ActionType.DELETE) {
            log.warn("Operation [update]: skipped DELETE of {} minutes for trainer {} because no workload is stored",
                    request.trainingDurationMinutes(), username);
            return;
        }
        TrainerWorkload workload = existing.orElseGet(() -> create(request));
        workload.updateProfile(request.trainerFirstName(), request.trainerLastName(), request.isActive());

        LocalDate date = request.trainingDate();
        long total = workload.addDuration(date.getYear(), date.getMonthValue(), signedDuration(request));
        log.debug("Operation [update]: applied {} of {} minutes for trainer {} in {}-{}, month total is {} minutes",
                request.actionType(), request.trainingDurationMinutes(), username,
                date.getYear(), date.getMonthValue(), total);

        repository.save(workload);
        log.info("Operation [save]: workload of trainer {} saved, {}-{} total is {} minutes",
                username, date.getYear(), date.getMonthValue(), total);
    }

    public WorkloadSummaryResponse getSummary(String username) {
        return findByUsername(username)
                .map(WorkloadSummaryResponse::from)
                .orElseThrow(() -> new TrainerNotFoundException(username));
    }

    public List<WorkloadSummaryResponse> findByFullName(String firstName, String lastName) {
        List<WorkloadSummaryResponse> summaries = repository
                .findByTrainerFirstNameAndTrainerLastName(firstName, lastName).stream()
                .map(WorkloadSummaryResponse::from)
                .toList();
        log.debug("Operation [search]: found {} workloads of trainers named {} {}", summaries.size(), firstName, lastName);
        return summaries;
    }

    private Optional<TrainerWorkload> findByUsername(String username) {
        Optional<TrainerWorkload> workload = repository.findByTrainerUsername(username);
        log.debug("Operation [search]: workload of trainer {} {}", username, workload.isPresent() ? "found" : "not found");
        return workload;
    }

    private TrainerWorkload create(WorkloadUpdateRequest request) {
        log.info("Operation [create]: new workload document for trainer {}", request.trainerUsername());
        return TrainerWorkload.create(request.trainerUsername(), request.trainerFirstName(),
                request.trainerLastName(), request.isActive());
    }

    private static long signedDuration(WorkloadUpdateRequest request) {
        return request.actionType() == ActionType.ADD
                ? request.trainingDurationMinutes()
                : -request.trainingDurationMinutes();
    }
}
