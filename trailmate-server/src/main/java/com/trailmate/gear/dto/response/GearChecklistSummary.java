package com.trailmate.gear.dto.response;

import java.util.List;

public record GearChecklistSummary(
        int total,
        int prepared,
        int requiredTotal,
        int requiredPrepared,
        List<String> requiredMissing,
        boolean ready
) {
}
