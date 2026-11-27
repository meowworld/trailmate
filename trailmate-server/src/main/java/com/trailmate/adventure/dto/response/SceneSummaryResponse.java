package com.trailmate.adventure.dto.response;

import com.trailmate.adventure.entity.AdventureScene;

/**
 * 场景摘要。
 */
public record SceneSummaryResponse(
        Long id,
        String code,
        String name,
        String description,
        String difficulty
) {

    public static SceneSummaryResponse from(AdventureScene scene) {
        return new SceneSummaryResponse(
                scene.getId(),
                scene.getCode(),
                scene.getName(),
                scene.getDescription(),
                scene.getDifficulty()
        );
    }
}
