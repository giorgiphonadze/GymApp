package com.gymcrm.workload.exception;

public class TrainerNotFoundException extends RuntimeException {
    public TrainerNotFoundException(String username) {
        super("No workload registered for trainer " + username);
    }
}

