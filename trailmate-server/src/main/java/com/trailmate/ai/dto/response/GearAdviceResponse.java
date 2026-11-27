package com.trailmate.ai.dto.response;

import java.util.List;

/**
 * 装备建议：items 中的装备编码已按字典白名单过滤。
 */
public record GearAdviceResponse(
        String summary,
        List<GearAdviceItemResponse> items,
        String safetyTip,
        boolean degraded
) {
}
