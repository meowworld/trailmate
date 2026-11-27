package com.trailmate.ai.dto.response;

/**
 * AI 领队回复：degraded=true 时 reply 为固定安全兜底文案。
 */
public record LeaderChatResponse(
        String reply,
        boolean degraded,
        String safetyTip
) {
}
