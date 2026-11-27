package com.trailmate.adventure.dto.response;

import java.util.List;

/**
 * 开放场景列表。
 */
public record SceneListResponse(
        List<SceneSummaryResponse> items
) {
}
