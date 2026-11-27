package com.trailmate.adventure.dto.response;

import com.trailmate.event.dto.response.TriggeredEventResponse;

import java.time.LocalDateTime;

/**
 * 旅程内的已触发事件视图：在 event 包数据上补齐地点名称。
 */
public record JourneyEventResponse(
        Long recordId,
        Long eventId,
        String code,
        String title,
        String triggerType,
        Long locationId,
        String locationName,
        String narrative,
        String safetyNote,
        LocalDateTime triggeredAt
) {

    /**
     * 将事件服务 DTO 补齐地点名称后转换为旅程事件视图。
     *
     * @param event        已触发事件
     * @param locationName 事件地点名称，可为 {@code null}
     * @return 旅程事件响应
     */
    public static JourneyEventResponse from(TriggeredEventResponse event, String locationName) {
        return new JourneyEventResponse(
                event.recordId(),
                event.eventId(),
                event.code(),
                event.title(),
                event.triggerType(),
                event.locationId(),
                locationName,
                event.narrative(),
                event.safetyNote(),
                event.triggeredAt()
        );
    }
}
