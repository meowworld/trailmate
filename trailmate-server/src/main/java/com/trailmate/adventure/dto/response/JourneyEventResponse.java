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
