package com.trailmate.ai.dto.response;

import java.util.List;

/**
 * AI 状态：未配置模型时 available=false，前端据此展示降级提示。
 */
public record AiStatusResponse(
        boolean available,
        String model,
        List<String> capabilities,
        String degradedMessage
) {
}
