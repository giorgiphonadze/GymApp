package com.gymcrm.workload.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.PersistenceCreator;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Document(collection = TrainerWorkload.COLLECTION)
@CompoundIndex(name = TrainerWorkload.FULL_NAME_INDEX, def = "{'trainerFirstName': 1, 'trainerLastName': 1}")
public class TrainerWorkload {
    public static final String COLLECTION = "trainer_workloads";
    public static final String USERNAME_INDEX = "trainer_username_uq";
    public static final String FULL_NAME_INDEX = "trainer_first_name_last_name_idx";

    @Id
    private String id;
    @Version
    private Long version;
    @NotBlank
    @Indexed(name = USERNAME_INDEX, unique = true)
    private final String trainerUsername;
    @NotBlank
    private String trainerFirstName;
    @NotBlank
    private String trainerLastName;
    @NotNull
    private Boolean trainerStatus;
    @Valid
    @NotNull
    private final List<YearSummary> years;

    @PersistenceCreator
    TrainerWorkload(String id, Long version, String trainerUsername, String trainerFirstName, String trainerLastName,
                    Boolean trainerStatus, List<YearSummary> years) {
        this.id = id;
        this.version = version;
        this.trainerUsername = trainerUsername;
        this.trainerFirstName = trainerFirstName;
        this.trainerLastName = trainerLastName;
        this.trainerStatus = trainerStatus;
        this.years = years == null ? new ArrayList<>() : new ArrayList<>(years);
    }

    public static TrainerWorkload create(String username, String firstName, String lastName, boolean status) {
        return new TrainerWorkload(null, null, username, firstName, lastName, status, List.of());
    }

    public void updateProfile(String firstName, String lastName, boolean status) {
        this.trainerFirstName = firstName;
        this.trainerLastName = lastName;
        this.trainerStatus = status;
    }

    public long addDuration(int year, int month, long deltaMinutes) {
        YearSummary summary = findYear(year).orElseGet(() -> {
            YearSummary created = new YearSummary(year, List.of());
            years.add(created);
            return created;
        });
        long total = summary.addDuration(month, deltaMinutes);
        if (summary.isEmpty()) {
            years.remove(summary);
        }
        return total;
    }

    public Optional<YearSummary> findYear(int year) {
        return years.stream().filter(summary -> summary.getYear() == year).findFirst();
    }

    public String getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public String getTrainerUsername() {
        return trainerUsername;
    }

    public String getTrainerFirstName() {
        return trainerFirstName;
    }

    public String getTrainerLastName() {
        return trainerLastName;
    }

    public Boolean getTrainerStatus() {
        return trainerStatus;
    }

    public List<YearSummary> getYears() {
        return Collections.unmodifiableList(years);
    }
}
