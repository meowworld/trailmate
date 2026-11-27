package com.trailmate.adventure.dto.response;

import java.time.LocalDateTime;

/**
 * 行动日志项；delta 为服务端实际结算值。
 */
public record AdventureLogResponse(
        Long id,
        String actionType,
        String fromLocationName,
        String toLocationName,
        int energyDelta,
        int timeDelta,
        int waterDelta,
        int foodDelta,
        String summary,
        LocalDateTime createTime
) {
}
