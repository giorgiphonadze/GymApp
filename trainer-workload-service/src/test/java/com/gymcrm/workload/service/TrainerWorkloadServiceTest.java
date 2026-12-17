package com.gymcrm.workload.service;

import com.gymcrm.workload.dto.WorkloadSummaryResponse;
import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import com.gymcrm.workload.exception.TrainerNotFoundException;
import com.gymcrm.workload.model.ActionType;
import com.gymcrm.workload.model.TrainerWorkload;
import com.gymcrm.workload.repository.TrainerWorkloadRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadServiceTest {
    private static final String USERNAME = "Jane.Doe";
    private static final LocalDate MARCH_2026 = LocalDate.of(2026, 3, 5);

    @Mock
    private TrainerWorkloadRepository repository;
    @InjectMocks
    private TrainerWorkloadService service;

    private static WorkloadUpdateRequest request(LocalDate date, long minutes, ActionType action) {
        return new WorkloadUpdateRequest(USERNAME, "Jane", "Doe", true, date, minutes, action);
    }

    private static TrainerWorkload storedWithMarchMinutes(long minutes) {
        TrainerWorkload workload = TrainerWorkload.create(USERNAME, "Jane", "Doe", true);
        workload.addDuration(2026, 3, minutes);
        return workload;
    }

    private TrainerWorkload savedWorkload() {
        ArgumentCaptor<TrainerWorkload> captor = ArgumentCaptor.forClass(TrainerWorkload.class);
        verify(repository).save(captor.capture());
        return captor.getValue();
    }

    private static long minutes(TrainerWorkload workload, int year, int month) {
        return workload.findYear(year).orElseThrow().findMonth(month).orElseThrow().getTrainingsSummaryDuration();
    }

    @Test
    void unknownTrainerGetsNewDocumentWithYearAndMonthOfTheTraining() {
        when(repository.findByTrainerUsername(USERNAME)).thenReturn(Optional.empty());

        service.update(request(MARCH_2026, 60, ActionType.ADD));

        TrainerWorkload saved = savedWorkload();
        assertEquals(USERNAME, saved.getTrainerUsername());
        assertEquals("Jane", saved.getTrainerFirstName());
        assertEquals("Doe", saved.getTrainerLastName());
        assertEquals(Boolean.TRUE, saved.getTrainerStatus());
        assertEquals(60, minutes(saved, 2026, 3));
    }

    @Test
    void trainingDurationIsAddedToTheStoredMonthSummary() {
        when(repository.findByTrainerUsername(USERNAME)).thenReturn(Optional.of(storedWithMarchMinutes(60)));

        service.update(request(MARCH_2026.plusDays(10), 30, ActionType.ADD));

        assertEquals(90, minutes(savedWorkload(), 2026, 3));
    }

    @Test
    void trainingInAnotherMonthStartsItsOwnSummary() {
        when(repository.findByTrainerUsername(USERNAME)).thenReturn(Optional.of(storedWithMarchMinutes(60)));

        service.update(request(LocalDate.of(2027, 1, 2), 45, ActionType.ADD));

        TrainerWorkload saved = savedWorkload();
        assertEquals(60, minutes(saved, 2026, 3));
        assertEquals(45, minutes(saved, 2027, 1));
    }

    @Test
    void deletedTrainingDurationIsSubtracted() {
        when(repository.findByTrainerUsername(USERNAME)).thenReturn(Optional.of(storedWithMarchMinutes(60)));

        service.update(request(MARCH_2026, 20, ActionType.DELETE));

        assertEquals(40, minutes(savedWorkload(), 2026, 3));
    }

    @Test
    void deletingMoreThanStoredDropsTheEmptyPeriod() {
        when(repository.findByTrainerUsername(USERNAME)).thenReturn(Optional.of(storedWithMarchMinutes(30)));

        service.update(request(MARCH_2026, 90, ActionType.DELETE));

        assertTrue(savedWorkload().getYears().isEmpty());
    }

    @Test
    void deleteForTrainerWithoutWorkloadIsIgnored() {
        when(repository.findByTrainerUsername(USERNAME)).thenReturn(Optional.empty());

        service.update(request(MARCH_2026, 30, ActionType.DELETE));

        verify(repository, never()).save(any());
    }

    @Test
    void trainerProfileIsRefreshedFromTheEvent() {
        when(repository.findByTrainerUsername(USERNAME)).thenReturn(Optional.of(storedWithMarchMinutes(60)));

        service.update(new WorkloadUpdateRequest(USERNAME, "Janet", "Smith", false, MARCH_2026, 10, ActionType.ADD));

        TrainerWorkload saved = savedWorkload();
        assertEquals("Janet", saved.getTrainerFirstName());
        assertEquals("Smith", saved.getTrainerLastName());
        assertEquals(Boolean.FALSE, saved.getTrainerStatus());
    }

    @Test
    void storageFailureIsPropagatedSoTheMessageIsRedelivered() {
        when(repository.findByTrainerUsername(USERNAME)).thenReturn(Optional.empty());
        when(repository.save(any())).thenThrow(new DataAccessResourceFailureException("mongo down"));

        WorkloadUpdateRequest request = request(MARCH_2026, 60, ActionType.ADD);

        assertThrows(DataAccessResourceFailureException.class, () -> service.update(request));
    }

    @Test
    void summaryGroupsMinutesByYearAndMonth() {
        TrainerWorkload stored = storedWithMarchMinutes(60);
        stored.addDuration(2026, 4, 15);
        when(repository.findByTrainerUsername(USERNAME)).thenReturn(Optional.of(stored));

        WorkloadSummaryResponse summary = service.getSummary(USERNAME);

        assertEquals(new WorkloadSummaryResponse(USERNAME, "Jane", "Doe", true, Map.of(2026, Map.of(3, 60L, 4, 15L))),
                summary);
    }

    @Test
    void summaryOfUnknownTrainerFails() {
        when(repository.findByTrainerUsername("nobody")).thenReturn(Optional.empty());

        assertThrows(TrainerNotFoundException.class, () -> service.getSummary("nobody"));
    }

    @Test
    void workloadsAreFoundByTrainerFullName() {
        when(repository.findByTrainerFirstNameAndTrainerLastName("Jane", "Doe"))
                .thenReturn(List.of(storedWithMarchMinutes(60)));

        List<WorkloadSummaryResponse> found = service.findByFullName("Jane", "Doe");

        assertEquals(1, found.size());
        assertEquals(USERNAME, found.get(0).trainerUsername());
    }
}
