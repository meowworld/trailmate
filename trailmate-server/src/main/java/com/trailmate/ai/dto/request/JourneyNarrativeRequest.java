package com.trailmate.ai.dto.request;

import jakarta.validation.constraints.NotNull;

/**
 * AI 旅程解读请求：需指定本人旅程实例。
 */
public record JourneyNarrativeRequest(
        @NotNull(message = "instanceId 不能为空")
        Long instanceId
) {
}
