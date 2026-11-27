package com.trailmate.event.dto.response;

/**
 * 主线任务进度视图：进度由 Java 规则计算，前端只展示。
 */
public record MissionProgressResponse(
        Long missionId,
        String code,
        String name,
        String description,
        String objectiveType,
        int objectiveValue,
        int progress,
        boolean completed,
        String rewardText
) {
}
