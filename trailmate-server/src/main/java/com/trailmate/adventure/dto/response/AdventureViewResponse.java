package com.trailmate.adventure.dto.response;

import com.trailmate.event.dto.response.MissionProgressResponse;
import com.trailmate.event.dto.response.NpcResponse;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 旅程视图：场景、地点、状态、可用行动、任务进度、NPC、最近事件与日志一次返回。
 */
public record AdventureViewResponse(
        Long instanceId,
        String status,
        SceneSummaryResponse scene,
        SceneLocationResponse currentLocation,
        PlayerStateResponse playerState,
        List<AvailableActionResponse> availableActions,
        List<AdventureLogResponse> latestLogs,
        List<JourneyRouteNodeResponse> routeNodes,
        List<MissionProgressResponse> missions,
        List<NpcResponse> currentNpcs,
        List<JourneyEventResponse> latestEvents,
        LocalDateTime startedAt,
        LocalDateTime endedAt,
        String endReason,
        String narrative,
        String safetyTip
) {
}
