package com.trailmate.adventure.dto.response;

import com.trailmate.event.dto.response.MissionProgressResponse;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 旅程总结：足迹、任务、事件与行动统计均可追溯到实例、玩家状态与行动日志。
 * 进行中的旅程也可查看，此时 durationMinutes 为 null。
 */
public record JourneySummaryResponse(
        Long instanceId,
        String status,
        SceneSummaryResponse scene,
        SceneLocationResponse finalLocation,
        PlayerStateResponse playerState,
        LocalDateTime startedAt,
        LocalDateTime endedAt,
        String endReason,
        Long durationMinutes,
        List<SceneLocationResponse> visitedLocations,
        int exploredLocationCount,
        List<MissionProgressResponse> missions,
        List<JourneyEventResponse> events,
        JourneyStatsResponse stats,
        String endingNarrative,
        String safetyTip
) {
}
