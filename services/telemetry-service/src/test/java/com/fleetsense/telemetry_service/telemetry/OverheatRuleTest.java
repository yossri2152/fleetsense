package com.fleetsense.telemetry_service.telemetry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OverheatRuleTest {

    @Test
    void alertAfterThreeConsecutiveMeasuresAboveThreshold() {
        var rule = new OverheatRule(105, 3);
        assertTrue(rule.evaluate("TN-4521", 106).isEmpty());
        assertTrue(rule.evaluate("TN-4521", 107).isEmpty());
        assertEquals(108.0, rule.evaluate("TN-4521", 108).orElseThrow());
    }

    @Test
    void normalMeasureResetsCounter() {
        var rule = new OverheatRule(105, 3);
        rule.evaluate("TN-4521", 106);
        rule.evaluate("TN-4521", 90);
        assertTrue(rule.evaluate("TN-4521", 107).isEmpty());
    }

    @Test
    void alertFiresOnlyOncePerEpisode() {
        var rule = new OverheatRule(105, 3);
        rule.evaluate("A", 106);
        rule.evaluate("A", 106);
        rule.evaluate("A", 106);
        assertTrue(rule.evaluate("A", 107).isEmpty());
    }
}