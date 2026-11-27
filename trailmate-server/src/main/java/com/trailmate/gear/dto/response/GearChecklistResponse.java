package com.trailmate.gear.dto.response;

import java.util.List;

public record GearChecklistResponse(
        List<GearItemResponse> items,
        GearChecklistSummary summary
) {
}
