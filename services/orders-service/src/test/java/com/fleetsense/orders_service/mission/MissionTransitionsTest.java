package com.fleetsense.orders_service.mission;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MissionTransitionsTest {

    @Test
    void normalFlowIsAllowed() {
        assertTrue(MissionTransitions.allowed("CREATED", "PREPARED"));
        assertTrue(MissionTransitions.allowed("PREPARED", "LOADED"));
        assertTrue(MissionTransitions.allowed("LOADED", "IN_TRANSIT"));
        assertTrue(MissionTransitions.allowed("IN_TRANSIT", "AT_PORT_BORDER"));
        assertTrue(MissionTransitions.allowed("AT_PORT_BORDER", "DELIVERED"));
        assertTrue(MissionTransitions.allowed("IN_TRANSIT", "DELIVERED"));
    }

    @Test
    void stepsCannotBeSkipped() {
        assertFalse(MissionTransitions.allowed("CREATED", "DELIVERED"));
        assertFalse(MissionTransitions.allowed("PREPARED", "DELIVERED"));
        assertFalse(MissionTransitions.allowed("IN_TRANSIT", "PREPARED"));
    }

    @Test
    void deliveredIsFinal() {
        assertTrue(MissionTransitions.next("DELIVERED").isEmpty());
        assertFalse(MissionTransitions.allowed("DELIVERED", "IN_TRANSIT"));
    }

    @Test
    void incidentCanOnlyResumeTransit() {
        assertTrue(MissionTransitions.allowed("IN_TRANSIT", "INCIDENT"));
        assertTrue(MissionTransitions.allowed("INCIDENT", "IN_TRANSIT"));
        assertFalse(MissionTransitions.allowed("INCIDENT", "DELIVERED"));
    }

    @Test
    void unknownStatusAllowsNothing() {
        assertFalse(MissionTransitions.allowed("FOO", "DELIVERED"));
        assertTrue(MissionTransitions.next("FOO").isEmpty());
    }
}