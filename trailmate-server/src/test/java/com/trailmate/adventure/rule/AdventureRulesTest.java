package com.trailmate.adventure.rule;

import com.trailmate.hiker.enums.AdventureStyle;
import com.trailmate.hiker.enums.FitnessLevel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdventureRulesTest {

    @Test
    void initialTimeFollowsAdventureStyle() {
        assertEquals(540, AdventureRules.initialTimeRemaining(AdventureStyle.RELAXED));
        assertEquals(480, AdventureRules.initialTimeRemaining(AdventureStyle.BALANCED));
        assertEquals(420, AdventureRules.initialTimeRemaining(AdventureStyle.CHALLENGING));
        assertEquals(480, AdventureRules.initialTimeRemaining(null));
    }

    @Test
    void moveEnergyCostAppliesFitnessModifier() {
        assertEquals(18, AdventureRules.moveEnergyCost(15, FitnessLevel.LOW));
        assertEquals(15, AdventureRules.moveEnergyCost(15, FitnessLevel.MEDIUM));
        assertEquals(13, AdventureRules.moveEnergyCost(15, FitnessLevel.HIGH));
        assertEquals(7, AdventureRules.moveEnergyCost(8, FitnessLevel.HIGH));
        assertEquals(1, AdventureRules.moveEnergyCost(0, FitnessLevel.HIGH));
    }

    @Test
    void energyAndTimeStayWithinBounds() {
        assertEquals(0, AdventureRules.clampEnergy(-10));
        assertEquals(100, AdventureRules.clampEnergy(120));
        assertEquals(0, AdventureRules.clampTime(-1));
        assertEquals(480, AdventureRules.clampTime(480));
    }

    @Test
    void statusMachineOnlyAllowsLegalTransitions() {
        assertTrue(AdventureStatus.ACTIVE.canAct());
        assertTrue(AdventureStatus.ACTIVE.canPause());
        assertFalse(AdventureStatus.ACTIVE.canResume());
        assertTrue(AdventureStatus.ACTIVE.canEnd());
        assertTrue(AdventureStatus.PAUSED.canResume());
        assertFalse(AdventureStatus.PAUSED.canAct());
        assertFalse(AdventureStatus.COMPLETED.canEnd());
        assertTrue(AdventureStatus.COMPLETED.isFinished());
        assertTrue(AdventureStatus.ABORTED.isFinished());
        assertNull(AdventureStatus.fromCode("UNKNOWN"));
    }
}
