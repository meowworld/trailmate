package com.trailmate.ai.dto.tool;

/**
 * 只读工具调用摘要：仅用于向前端展示"AI 查询了什么"，不包含查询结果。
 */
public record LeaderToolCall(
        String name,
        String label,
        boolean ok
) {
}
