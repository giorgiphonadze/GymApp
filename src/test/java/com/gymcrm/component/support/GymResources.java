package com.gymcrm.component.support;

import com.gymcrm.domain.UserType;

public final class GymResources {

    private GymResources() {
    }

    public static String collection(UserType type) {
        return type == UserType.TRAINEE ? "/trainees" : "/trainers";
    }

    public static String profile(UserType type, String username) {
        return collection(type) + "/" + username;
    }
}
