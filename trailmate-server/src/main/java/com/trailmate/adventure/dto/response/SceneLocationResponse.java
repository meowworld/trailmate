package com.trailmate.adventure.dto.response;

import com.trailmate.adventure.entity.AdventureLocation;

import java.util.List;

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
        boolean end,
        int sortOrder,
        List<LocationPhotoResponse> photos
) {

    /**
     * 将地点实体转换为 API 摘要。
     *
     * @param location 地点实体
     * @return 地点响应
     */
    public static SceneLocationResponse from(AdventureLocation location) {
        return from(location, List.of());
    }

    /**
     * 将地点实体和相册转换为 API 摘要。
     *
     * @param location 地点实体
     * @param photos   已启用的地点相册
     * @return 含路线顺序与相册的地点响应
     */
    public static SceneLocationResponse from(AdventureLocation location, List<LocationPhotoResponse> photos) {
        return new SceneLocationResponse(
                location.getId(),
                location.getCode(),
                location.getName(),
                location.getDescription(),
                location.getAltitudeM(),
                Boolean.TRUE.equals(location.getIsStart()),
                Boolean.TRUE.equals(location.getIsEnd()),
                location.getSortOrder() == null ? 0 : location.getSortOrder(),
                photos == null ? List.of() : List.copyOf(photos)
        );
    }
}
