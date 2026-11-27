package com.trailmate.ai.dto.response;

/**
 * 装备建议条目：code 必须来自装备字典。
 */
public record GearAdviceItemResponse(
        String code,
        String name,
        String reason
) {
}
