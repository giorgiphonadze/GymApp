package com.gymcrm.workload.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainerWorkloadTest {

    private final TrainerWorkload workload = TrainerWorkload.create("Jane.Doe", "Jane", "Doe", true);

    private long minutes(int year, int month) {
        return workload.findYear(year).orElseThrow().findMonth(month).orElseThrow().getTrainingsSummaryDuration();
    }

    @Test
    void firstDurationCreatesYearAndMonth() {
        assertEquals(60, workload.addDuration(2026, 3, 60));

        assertEquals(60, minutes(2026, 3));
    }

    @Test
    void durationsAreAddedToTheMatchingMonthOnly() {
        workload.addDuration(2026, 3, 60);
        workload.addDuration(2026, 4, 15);
        workload.addDuration(2027, 3, 10);

        assertEquals(90, workload.addDuration(2026, 3, 30));
        assertEquals(15, minutes(2026, 4));
        assertEquals(10, minutes(2027, 3));
    }

    @Test
    void negativeDurationNeverGoesBelowZeroAndDropsEmptyPeriods() {
        workload.addDuration(2026, 3, 30);

        assertEquals(0, workload.addDuration(2026, 3, -90));
        assertTrue(workload.getYears().isEmpty());
    }

    @Test
    void profileIsUpdated() {
        workload.updateProfile("Janet", "Smith", false);

        assertEquals("Janet", workload.getTrainerFirstName());
        assertEquals("Smith", workload.getTrainerLastName());
        assertEquals(Boolean.FALSE, workload.getTrainerStatus());
    }

    @Test
    void yearsCannotBeModifiedFromOutside() {
        workload.addDuration(2026, 3, 30);

        assertThrows(UnsupportedOperationException.class, () -> workload.getYears().clear());
        assertThrows(UnsupportedOperationException.class, () -> workload.getYears().get(0).getMonths().clear());
    }
}
