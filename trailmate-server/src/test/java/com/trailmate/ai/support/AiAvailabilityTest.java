package com.trailmate.ai.support;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiAvailabilityTest {

    @Test
    void blankOrPlaceholderKeyIsUnavailable() {
        assertFalse(new AiAvailability(null, "gpt-4o-mini").isAvailable());
        assertFalse(new AiAvailability("   ", "gpt-4o-mini").isAvailable());
        assertFalse(new AiAvailability("trailmate-ai-inactive", "gpt-4o-mini").isAvailable());
    }

    @Test
    void placeholderKeyReportsInactiveModel() {
        assertEquals("inactive", new AiAvailability("trailmate-ai-inactive", "gpt-4o-mini").modelName());
        assertEquals("inactive", new AiAvailability("", "gpt-4o-mini").modelName());
    }

    @Test
    void realKeyIsAvailableAndReportsConfiguredModel() {
        AiAvailability availability = new AiAvailability("sk-test-key", "gpt-4o-mini");
        assertTrue(availability.isAvailable());
        assertEquals("gpt-4o-mini", availability.modelName());
    }

    @Test
    void missingModelFallsBackToUnknown() {
        assertEquals("unknown", new AiAvailability("sk-test-key", " ").modelName());
    }
}
