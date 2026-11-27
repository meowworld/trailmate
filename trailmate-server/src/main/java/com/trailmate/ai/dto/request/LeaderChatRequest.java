package com.trailmate.ai.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * AI 领队问答请求：单轮消息，长度受限以控制成本与风险。
 */
public record LeaderChatRequest(
        @NotBlank(message = "问题不能为空")
        @Size(max = 500, message = "问题不能超过 500 字")
        String message
) {
}
