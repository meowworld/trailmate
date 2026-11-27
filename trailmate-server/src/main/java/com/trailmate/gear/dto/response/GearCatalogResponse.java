package com.trailmate.gear.dto.response;

import java.util.List;

public record GearCatalogResponse(
        List<GearItemResponse> items
) {
}
