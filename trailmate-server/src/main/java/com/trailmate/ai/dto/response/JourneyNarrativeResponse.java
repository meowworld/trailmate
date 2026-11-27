package com.trailmate.ai.dto.response;

import java.util.List;

/**
 * AI 旅程解读：summary 与 highlights 均为展示文本，不改变游戏状态。
 */
public record JourneyNarrativeResponse(
        String summary,
        List<String> highlights,
        String safetyTip,
        boolean degraded
) {
}
