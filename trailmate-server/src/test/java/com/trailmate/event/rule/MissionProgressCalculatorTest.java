package com.trailmate.event.rule;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MissionProgressCalculatorTest {

    @Test
    void reachEndOnlyCompletesAfterReachingDestination() {
        assertEquals(0, MissionProgressCalculator.progress(
                MissionProgressCalculator.REACH_END, 1, 0, false));
        assertEquals(1, MissionProgressCalculator.progress(
                MissionProgressCalculator.REACH_END, 1, 0, true));
        assertEquals(3, MissionProgressCalculator.progress(
                MissionProgressCalculator.REACH_END, 3, 0, true));
        assertFalse(MissionProgressCalculator.completed(
                MissionProgressCalculator.REACH_END, 1, 5, false));
        assertTrue(MissionProgressCalculator.completed(
                MissionProgressCalculator.REACH_END, 1, 0, true));
    }

    @Test
    void exploreCountCapsAtTargetAndIgnoresNegativeInput() {
        assertEquals(0, MissionProgressCalculator.progress(
                MissionProgressCalculator.EXPLORE_COUNT, 3, -2, false));
        assertEquals(2, MissionProgressCalculator.progress(
                MissionProgressCalculator.EXPLORE_COUNT, 3, 2, true));
        assertEquals(3, MissionProgressCalculator.progress(
                MissionProgressCalculator.EXPLORE_COUNT, 3, 5, false));
        assertFalse(MissionProgressCalculator.completed(
                MissionProgressCalculator.EXPLORE_COUNT, 3, 2, true));
        assertTrue(MissionProgressCalculator.completed(
                MissionProgressCalculator.EXPLORE_COUNT, 3, 3, false));
    }

    @Test
    void invalidTargetFallsBackToOne() {
        assertEquals(1, MissionProgressCalculator.targetOf(null));
        assertEquals(1, MissionProgressCalculator.targetOf(0));
        assertEquals(1, MissionProgressCalculator.targetOf(-5));
        assertEquals(5, MissionProgressCalculator.targetOf(5));
        assertEquals(1, MissionProgressCalculator.progress(
                MissionProgressCalculator.EXPLORE_COUNT, 0, 4, false));
    }

    @Test
    void unknownObjectiveTypeNeverCompletes() {
        assertEquals(0, MissionProgressCalculator.progress("UNKNOWN", 3, 5, true));
        assertFalse(MissionProgressCalculator.completed("UNKNOWN", 3, 5, true));
    }
}
