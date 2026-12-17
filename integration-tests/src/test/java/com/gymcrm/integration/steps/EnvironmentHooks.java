package com.gymcrm.integration.steps;

import com.gymcrm.integration.support.TestEnvironment;
import io.cucumber.java.AfterAll;
import io.cucumber.java.BeforeAll;

public class EnvironmentHooks {

    @BeforeAll
    public static void startEnvironment() {
        TestEnvironment.start();
    }

    @AfterAll
    public static void stopEnvironment() {
        TestEnvironment.stop();
    }
}
