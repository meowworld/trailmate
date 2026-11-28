package com.trailmate.ai.dto.stream;

import java.util.List;

/**
 * SSE 结束事件：携带服务端校验后的最终文本，客户端应以该文本覆盖增量内容。
 *
 * <p>{@code degraded=true} 表示模型不可用、超时或输出未通过校验，此时 {@code reply}
 * 为固定安全兜底；{@code truncated=true} 表示模型输出超长，已截断到服务端上限。</p>
 */
public record AiStreamDone(
        String reply,
        boolean degraded,
        boolean truncated,
        String safetyTip,
        List<String> tools,
        long latencyMs,
        Integer promptTokens,
        Integer completionTokens,
        String error
) {
}
