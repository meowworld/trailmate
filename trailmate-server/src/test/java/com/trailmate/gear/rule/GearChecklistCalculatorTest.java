package com.trailmate.gear.rule;

import com.trailmate.gear.dto.response.GearChecklistSummary;
import com.trailmate.gear.dto.response.GearItemResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GearChecklistCalculatorTest {

    @Test
    void readyWhenAllRequiredPrepared() {
        List<GearItemResponse> items = List.of(
                item(1L, "hiking_boots", true, true),
                item(2L, "headlamp", true, true),
                item(3L, "trekking_poles", false, false)
        );

        GearChecklistSummary summary = GearChecklistCalculator.summarize(items);

        assertEquals(3, summary.total());
        assertEquals(2, summary.prepared());
        assertEquals(2, summary.requiredTotal());
        assertEquals(2, summary.requiredPrepared());
        assertTrue(summary.requiredMissing().isEmpty());
        assertTrue(summary.ready());
    }

    @Test
    void requiredMissingReportedInCatalogOrder() {
        List<GearItemResponse> items = List.of(
                item(1L, "hiking_boots", true, true),
                item(2L, "rain_jacket", true, false),
                item(3L, "headlamp", true, false),
                item(4L, "sun_protection", false, true)
        );

        GearChecklistSummary summary = GearChecklistCalculator.summarize(items);

        assertEquals(4, summary.total());
        assertEquals(2, summary.prepared());
        assertEquals(3, summary.requiredTotal());
        assertEquals(1, summary.requiredPrepared());
        assertEquals(List.of("rain_jacket", "headlamp"), summary.requiredMissing());
        assertFalse(summary.ready());
    }

    @Test
    void unpreparedOptionalItemsDoNotBlockReady() {
        List<GearItemResponse> items = List.of(
                item(1L, "water_bottle", true, true),
                item(2L, "offline_map", false, false),
                item(3L, "trekking_poles", false, false)
        );

        GearChecklistSummary summary = GearChecklistCalculator.summarize(items);

        assertEquals(1, summary.requiredTotal());
        assertEquals(1, summary.requiredPrepared());
        assertTrue(summary.requiredMissing().isEmpty());
        assertTrue(summary.ready());
    }

    private static GearItemResponse item(long id, String code, boolean required, boolean prepared) {
        return new GearItemResponse(id, code, code, "TOOL", null, required, prepared);
    }
}
