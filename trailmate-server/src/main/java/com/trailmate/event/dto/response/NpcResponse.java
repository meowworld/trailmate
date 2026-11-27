package com.trailmate.event.dto.response;

/**
 * 当前地点 NPC 静态资料视图。
 */
public record NpcResponse(
        Long id,
        String code,
        String name,
        String role,
        String description,
        String safetyNote
) {
}
