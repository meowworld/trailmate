package com.trailmate.adventure.dto.response;

import java.util.List;

/**
 * 场景详情：地点串线、起终点与行前安全提示。
 */
public record SceneDetailResponse(
        SceneSummaryResponse scene,
        List<SceneLocationResponse> locations,
        String safetyTip
) {
}
