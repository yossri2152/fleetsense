package com.fleetsense.telemetry_service.telemetry;

import static com.fleetsense.telemetry_service.telemetry.ColdChainRule.Result.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ColdChainRuleTest {

    @Test
    void inRangeDoesNothing() {
        var r = new ColdChainRule();
        assertEquals(NONE, r.evaluate("A", 4.0, 2, 8, 60, 0));
    }

    @Test
    void alertOnlyAfterMaxDurationOutOfRange() {
        var r = new ColdChainRule();
        assertEquals(OUT_OF_RANGE, r.evaluate("A", 9.0, 2, 8, 60, 0));
        assertEquals(NONE, r.evaluate("A", 9.2, 2, 8, 60, 30));
        assertEquals(ALERT, r.evaluate("A", 9.5, 2, 8, 60, 60));
        assertEquals(NONE, r.evaluate("A", 9.9, 2, 8, 60, 90));   // une seule alerte
    }

    @Test
    void returnToRangeResetsEpisode() {
        var r = new ColdChainRule();
        r.evaluate("A", 9.0, 2, 8, 60, 0);
        assertEquals(BACK_IN_RANGE, r.evaluate("A", 5.0, 2, 8, 60, 10));
        assertEquals(OUT_OF_RANGE, r.evaluate("A", 9.0, 2, 8, 60, 20));
    }
}