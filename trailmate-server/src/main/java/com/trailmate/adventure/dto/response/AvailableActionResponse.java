package com.trailmate.adventure.dto.response;

/**
 * 可用行动；MOVE 携带目的地与预估消耗，其余行动仅需类型。
 */
public record AvailableActionResponse(
        String type,
        Long targetLocationId,
        String targetLocationName,
        String label,
        Integer durationMin,
        Integer energyCost
) {
}
