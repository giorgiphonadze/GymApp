package com.gymcrm.workload.repository;

import com.gymcrm.workload.config.MongoConfig;
import com.gymcrm.workload.model.TrainerWorkload;
import com.gymcrm.workload.support.InMemoryMongoConfig;
import jakarta.validation.ConstraintViolationException;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexField;
import org.springframework.data.mongodb.core.index.IndexInfo;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataMongoTest(properties = "spring.data.mongodb.auto-index-creation=true")
@Import({InMemoryMongoConfig.class, MongoConfig.class})
@ImportAutoConfiguration(ValidationAutoConfiguration.class)
class TrainerWorkloadRepositoryTest {

    @Autowired
    private TrainerWorkloadRepository repository;
    @Autowired
    private MongoTemplate mongoTemplate;

    @BeforeEach
    void cleanCollection() {
        repository.deleteAll();
    }

    private TrainerWorkload saved(String username, String firstName, String lastName) {
        TrainerWorkload workload = TrainerWorkload.create(username, firstName, lastName, true);
        workload.addDuration(2026, 3, 60);
        return repository.save(workload);
    }

    @Test
    void documentIsFoundByUsernameWithItsYearsAndMonths() {
        saved("Jane.Doe", "Jane", "Doe");

        TrainerWorkload found = repository.findByTrainerUsername("Jane.Doe").orElseThrow();

        assertEquals("Jane", found.getTrainerFirstName());
        assertEquals(Boolean.TRUE, found.getTrainerStatus());
        assertEquals(60L, found.findYear(2026).orElseThrow().findMonth(3).orElseThrow().getTrainingsSummaryDuration());
    }

    @Test
    void unknownUsernameIsNotFound() {
        assertTrue(repository.findByTrainerUsername("nobody").isEmpty());
    }

    @Test
    void updatedDocumentIsPersistedByUsername() {
        saved("Jane.Doe", "Jane", "Doe");
        TrainerWorkload workload = repository.findByTrainerUsername("Jane.Doe").orElseThrow();
        workload.addDuration(2026, 3, 30);
        workload.updateProfile("Janet", "Doe", false);

        repository.save(workload);

        TrainerWorkload reloaded = repository.findByTrainerUsername("Jane.Doe").orElseThrow();
        assertEquals("Janet", reloaded.getTrainerFirstName());
        assertEquals(Boolean.FALSE, reloaded.getTrainerStatus());
        assertEquals(90L, reloaded.findYear(2026).orElseThrow().findMonth(3).orElseThrow().getTrainingsSummaryDuration());
    }

    @Test
    void documentsAreSearchedByFirstAndLastName() {
        saved("Jane.Doe", "Jane", "Doe");
        saved("Jane.Doe1", "Jane", "Doe");
        saved("John.Doe", "John", "Doe");

        List<TrainerWorkload> found = repository.findByTrainerFirstNameAndTrainerLastName("Jane", "Doe");

        assertEquals(List.of("Jane.Doe", "Jane.Doe1"),
                found.stream().map(TrainerWorkload::getTrainerUsername).sorted().toList());
    }

    @Test
    void usernameIsUniqueAndFullNameIsIndexed() {
        Map<String, IndexInfo> indexes = mongoTemplate.indexOps(TrainerWorkload.class).getIndexInfo().stream()
                .collect(Collectors.toMap(IndexInfo::getName, index -> index));

        assertTrue(indexes.get(TrainerWorkload.USERNAME_INDEX).isUnique());
        assertEquals(List.of("trainerFirstName", "trainerLastName"),
                indexes.get(TrainerWorkload.FULL_NAME_INDEX).getIndexFields().stream()
                        .map(IndexField::getKey).toList());
    }

    @Test
    void secondDocumentWithSameUsernameIsRejected() {
        saved("Jane.Doe", "Jane", "Doe");

        assertThrows(DuplicateKeyException.class, () -> saved("Jane.Doe", "Other", "Person"));
    }

    @Test
    void concurrentModificationOfTheSameDocumentIsDetected() {
        TrainerWorkload original = saved("Jane.Doe", "Jane", "Doe");
        TrainerWorkload stale = repository.findById(original.getId()).orElseThrow();
        original.addDuration(2026, 4, 15);
        repository.save(original);

        stale.addDuration(2026, 5, 15);

        assertThrows(OptimisticLockingFailureException.class, () -> repository.save(stale));
    }

    @Test
    void invalidDocumentIsNotStored() {
        TrainerWorkload invalid = TrainerWorkload.create("Jane.Doe", " ", "Doe", true);

        assertThrows(ConstraintViolationException.class, () -> repository.save(invalid));
        assertEquals(0, mongoTemplate.getCollection(TrainerWorkload.COLLECTION).countDocuments(new Document()));
    }
}
