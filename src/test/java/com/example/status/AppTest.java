package com.example.status;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {
    @Test
    void reportsServiceAndStatus() {
        var json = JsonParser.parseString(App.buildStatusJson()).getAsJsonObject();
        assertEquals("java-status-service", json.get("service").getAsString());
        assertEquals("UP", json.get("status").getAsString());
    }

    @Test
    void reportsRelease() {
        var json = JsonParser.parseString(App.buildStatusJson()).getAsJsonObject();
        assertEquals("1.1.0", json.get("version").getAsString());
    }

    @Test
    void timestampIsFreshAndUtc() {
        Instant before = Instant.now();
        var json = JsonParser.parseString(App.buildStatusJson()).getAsJsonObject();
        String value = json.get("timestamp").getAsString();
        assertTrue(value.endsWith("Z"));
        Instant actual = Instant.parse(value);
        assertFalse(actual.isBefore(before));
        assertFalse(actual.isAfter(Instant.now()));
    }
}
