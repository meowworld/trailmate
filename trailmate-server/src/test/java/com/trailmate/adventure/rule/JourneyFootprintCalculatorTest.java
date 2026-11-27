package com.trailmate.adventure.rule;

import com.trailmate.adventure.entity.AdventureActionLog;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JourneyFootprintCalculatorTest {

    @Test
    void startLocationIsVisitedBeforeAnyAction() {
        assertEquals(List.of(10L),
                List.copyOf(JourneyFootprintCalculator.visitedLocationIds(10L, List.of())));
    }

    @Test
    void movementLogsKeepFirstVisitOrderAndDeduplicateBacktracking() {
        AdventureActionLog first = move(10L, 20L);
        AdventureActionLog second = move(20L, 30L);
        AdventureActionLog back = move(30L, 20L);

        assertEquals(List.of(10L, 20L, 30L),
                List.copyOf(JourneyFootprintCalculator.visitedLocationIds(
                        10L, List.of(first, second, back))));
    }

    @Test
    void onlyExploreActionsContributeToExploredLocations() {
        AdventureActionLog exploreA = action("EXPLORE", 10L, null);
        AdventureActionLog exploreAgain = action("EXPLORE", 10L, null);
        AdventureActionLog exploreB = action("EXPLORE", 20L, null);
        AdventureActionLog move = move(10L, 20L);

        Set<Long> explored = JourneyFootprintCalculator.exploredLocationIds(
                List.of(exploreA, exploreAgain, exploreB, move));
        assertEquals(Set.of(10L, 20L), explored);
        assertTrue(explored.containsAll(Set.of(10L, 20L)));
    }

    private AdventureActionLog move(Long fromLocationId, Long toLocationId) {
        return action("MOVE", fromLocationId, toLocationId);
    }

    private AdventureActionLog action(String type, Long fromLocationId, Long toLocationId) {
        AdventureActionLog log = new AdventureActionLog();
        log.setActionType(type);
        log.setFromLocationId(fromLocationId);
        log.setToLocationId(toLocationId);
        return log;
    }
}
