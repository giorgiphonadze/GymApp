package com.gymcrm.workload.repository;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryTrainerWorkloadRepositoryTest {

    private final InMemoryTrainerWorkloadRepository repository = new InMemoryTrainerWorkloadRepository();

    @Test
    void getOrCreateReturnsSameInstanceForSameUsername() {
        assertSame(repository.getOrCreate("a"), repository.getOrCreate("a"));
    }

    @Test
    void findByUsernameIsEmptyWhenAbsent() {
        assertTrue(repository.findByUsername("missing").isEmpty());
    }
}

