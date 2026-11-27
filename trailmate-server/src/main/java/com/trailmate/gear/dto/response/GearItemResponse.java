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
