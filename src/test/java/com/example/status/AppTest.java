package com.example.status;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppTest {
    @Test
    void statusJsonContainsServiceAndStatus() {
        String json = App.buildStatusJson();
        assertTrue(json.contains("\"service\":\"java-status-service\""));
        assertTrue(json.contains("\"status\":\"UP\""));
    }
}