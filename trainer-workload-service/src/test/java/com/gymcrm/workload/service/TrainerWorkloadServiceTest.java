package com.gymcrm.workload.service;

import com.gymcrm.workload.dto.WorkloadSummaryResponse;
import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import com.gymcrm.workload.exception.TrainerNotFoundException;
import com.gymcrm.workload.model.ActionType;
import com.gymcrm.workload.repository.InMemoryTrainerWorkloadRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainerWorkloadServiceTest {

    private TrainerWorkloadService service;

    @BeforeEach
    void setUp() {
        service = new TrainerWorkloadService(new InMemoryTrainerWorkloadRepository());
    }

    private WorkloadUpdateRequest request(LocalDate date, long minutes, ActionType action) {
        return new WorkloadUpdateRequest("Jane.Doe", "Jane", "Doe", true, date, minutes, action);
    }

    @Test
    void addActionsAccumulateMinutesPerMonth() {
        service.update(request(LocalDate.of(2026, 3, 1), 60, ActionType.ADD));
        service.update(request(LocalDate.of(2026, 3, 20), 30, ActionType.ADD));
        service.update(request(LocalDate.of(2026, 4, 2), 45, ActionType.ADD));

        WorkloadSummaryResponse summary = service.getSummary("Jane.Doe");

        assertEquals(90L, summary.minutesByYearAndMonth().get(2026).get(3));
        assertEquals(45L, summary.minutesByYearAndMonth().get(2026).get(4));
        assertTrue(summary.isActive());
    }

    @Test
    void deleteActionSubtractsMinutes() {
        service.update(request(LocalDate.of(2026, 3, 1), 60, ActionType.ADD));
        service.update(request(LocalDate.of(2026, 3, 1), 20, ActionType.DELETE));

        assertEquals(40L, service.getSummary("Jane.Doe").minutesByYearAndMonth().get(2026).get(3));
    }

    @Test
    void deletingMoreThanStoredNeverGoesNegativeAndDropsEmptyPeriods() {
        service.update(request(LocalDate.of(2026, 3, 1), 30, ActionType.ADD));
        service.update(request(LocalDate.of(2026, 3, 1), 90, ActionType.DELETE));

        assertTrue(service.getSummary("Jane.Doe").minutesByYearAndMonth().isEmpty());
    }

    @Test
    void summaryOfUnknownTrainerFails() {
        assertThrows(TrainerNotFoundException.class, () -> service.getSummary("nobody"));
    }
}

