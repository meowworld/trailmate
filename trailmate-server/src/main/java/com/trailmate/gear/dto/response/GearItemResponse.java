package com.trailmate.gear.dto.response;

import com.trailmate.gear.entity.GearItem;

public record GearItemResponse(
        Long gearItemId,
        String code,
        String name,
        String category,
        String description,
        Boolean required,
        Boolean prepared
) {

    /**
     * 将装备字典实体与用户准备状态合并为 API DTO。
     *
     * @param item     装备字典实体
     * @param prepared 当前用户是否已准备
     * @return 装备响应
     */
    public static GearItemResponse from(GearItem item, boolean prepared) {
        return new GearItemResponse(
                item.getId(),
                item.getCode(),
                item.getName(),
                item.getCategory(),
                item.getDescription(),
                Boolean.TRUE.equals(item.getRequiredDefault()),
                prepared
        );
    }
}
