package com.fleetsense.telemetry_service.telemetry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class ColdChainHashTest {

    @Test
    void sameInputGivesSameHash() {
        String a = ColdChainService.hash("", 2, 1000L, "OUT_OF_RANGE", 9.0, "x");
        String b = ColdChainService.hash("", 2, 1000L, "OUT_OF_RANGE", 9.0, "x");
        assertEquals(a, b);
        assertEquals(64, a.length());
    }

    @Test
    void anyModifiedFieldChangesHash() {
        String base = ColdChainService.hash("", 2, 1000L, "OUT_OF_RANGE", 9.0, "x");
        assertNotEquals(base, ColdChainService.hash("", 2, 1000L, "OUT_OF_RANGE", 1.0, "x"));
        assertNotEquals(base, ColdChainService.hash("", 2, 1001L, "OUT_OF_RANGE", 9.0, "x"));
        assertNotEquals(base, ColdChainService.hash("", 3, 1000L, "OUT_OF_RANGE", 9.0, "x"));
    }

    @Test
    void previousHashIsChained() {
        String h1 = ColdChainService.hash("", 2, 1000L, "A", 9.0, "x");
        String h2a = ColdChainService.hash(h1, 2, 2000L, "B", 9.0, "x");
        String h2b = ColdChainService.hash("autre", 2, 2000L, "B", 9.0, "x");
        assertNotEquals(h2a, h2b);
    }
}