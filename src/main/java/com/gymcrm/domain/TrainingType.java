package com.gymcrm.domain;

import java.util.Arrays;

public enum TrainingType {
    YOGA("Yoga"),
    BJJ("BJJ"),
    CARDIO("Cardio"),
    STRENGTH("Strength"),
    ZUMBA("Zumba"),
    PILATES("Pilates"),
    BOXING("Boxing");

    private final String name;

    TrainingType(String name) {
        this.name = name;
    }

    public String getTrainingTypeName() {
        return name;
    }

    public static TrainingType fromName(String value) {
        return Arrays.stream(values())
                .filter(type -> type.name().equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown training type: " + value));
    }

    @Override
    public String toString() {
        return name;
    }
}
