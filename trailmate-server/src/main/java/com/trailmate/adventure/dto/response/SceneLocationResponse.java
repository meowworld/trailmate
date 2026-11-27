package com.trailmate.adventure.dto.response;

import com.trailmate.adventure.entity.AdventureLocation;

/**
 * 地点摘要；海拔与距离均为游戏设定，前端需标注非实时信息。
 */
public record SceneLocationResponse(
        Long id,
        String code,
        String name,
        String description,
        Integer altitudeM,
        boolean start,
        boolean end
) {

    public static SceneLocationResponse from(AdventureLocation location) {
        return new SceneLocationResponse(
                location.getId(),
                location.getCode(),
                location.getName(),
                location.getDescription(),
                location.getAltitudeM(),
                Boolean.TRUE.equals(location.getIsStart()),
                Boolean.TRUE.equals(location.getIsEnd())
        );
    }
}
