package com.trailmate.ai.rule;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiOutputValidatorTest {

    @Test
    void sanitizeTextFallsBackForBlankAndTruncatesLongText() {
        assertEquals("兜底", AiOutputValidator.sanitizeText(null, 10, "兜底"));
        assertEquals("兜底", AiOutputValidator.sanitizeText("   ", 10, "兜底"));
        assertEquals("安全提示", AiOutputValidator.sanitizeText("  安全提示  ", 10, "兜底"));
        assertEquals("12345", AiOutputValidator.sanitizeText("1234567890", 5, "兜底"));
        assertTrue(AiOutputValidator.sanitizeText("", 5, null) == null);
    }

    @Test
    void filterGearCodesOnlyKeepsWhitelistedCodes() {
        Set<String> valid = Set.of("HEADLAMP", "RAINCOAT", "WATER");
        List<String> filtered = AiOutputValidator.filterGearCodes(
                List.of("HEADLAMP", "MAGIC_SWORD", "RAINCOAT", "HEADLAMP", " NULL "), valid, 5);
        assertEquals(List.of("HEADLAMP", "RAINCOAT"), filtered);
    }

    @Test
    void filterGearCodesRespectsMaxCountAndEmptyInputs() {
        Set<String> valid = Set.of("A", "B", "C");
        assertEquals(List.of("A", "B"), AiOutputValidator.filterGearCodes(List.of("A", "B", "C"), valid, 2));
        assertEquals(List.of(), AiOutputValidator.filterGearCodes(null, valid, 5));
        assertEquals(List.of(), AiOutputValidator.filterGearCodes(List.of("A"), Set.of(), 5));
        assertEquals(List.of(), AiOutputValidator.filterGearCodes(List.of("A"), valid, 0));
    }

    @Test
    void sanitizeHighlightsDropsBlankItemsAndLimitsCountAndLength() {
        List<String> highlights = AiOutputValidator.sanitizeHighlights(
                List.of(" 第一条 ", "  ", "第二条很长很长", "第三条", "第四条"), 3, 4);
        assertEquals(List.of("第一条", "第二条很", "第三条"), highlights);
        assertEquals(List.of(), AiOutputValidator.sanitizeHighlights(null, 3, 10));
    }
}
