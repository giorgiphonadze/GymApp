package com.gymcrm.component.steps;

import com.gymcrm.domain.UserType;
import io.cucumber.java.ParameterType;

public class ParameterTypes {

    @ParameterType("trainee|trainer")
    public UserType role(String value) {
        return UserType.valueOf(value.toUpperCase());
    }
}
