package com.gymcrm.component.support;

import com.gymcrm.domain.UserType;

public record RegisteredUser(String username, String password, String token, UserType type) {

    public String bearer() {
        return "Bearer " + token;
    }

    public RegisteredUser withToken(String newToken) {
        return new RegisteredUser(username, password, newToken, type);
    }
}
