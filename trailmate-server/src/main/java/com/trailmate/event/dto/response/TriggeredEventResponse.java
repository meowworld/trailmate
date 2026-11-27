package com.trailmate.event.dto.response;

import java.time.LocalDateTime;

/**
 * 已触发事件视图。地点名称由调用方（adventure 包）补齐，event 包不依赖 adventure 领域。
 */
public record TriggeredEventResponse(
        Long recordId,
        Long eventId,
        String code,
        String title,
        String triggerType,
        Long locationId,
        String narrative,
        String safetyNote,
        LocalDateTime triggeredAt
) {
}
