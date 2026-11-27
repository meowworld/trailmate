package com.trailmate.gear.rule;

import com.trailmate.gear.dto.response.GearChecklistSummary;
import com.trailmate.gear.dto.response.GearItemResponse;

import java.util.List;

/**
 * 行前检查规则：必需装备齐全才允许出发。纯规则类，不依赖数据库与模型。
 */
public final class GearChecklistCalculator {

    private GearChecklistCalculator() {
    }

    public static GearChecklistSummary summarize(List<GearItemResponse> items) {
        int total = items.size();
        int prepared = (int) items.stream()
                .filter(item -> Boolean.TRUE.equals(item.prepared()))
                .count();
        int requiredTotal = (int) items.stream()
                .filter(item -> Boolean.TRUE.equals(item.required()))
                .count();
        int requiredPrepared = (int) items.stream()
                .filter(item -> Boolean.TRUE.equals(item.required()) && Boolean.TRUE.equals(item.prepared()))
                .count();
        List<String> requiredMissing = items.stream()
                .filter(item -> Boolean.TRUE.equals(item.required()) && !Boolean.TRUE.equals(item.prepared()))
                .map(GearItemResponse::code)
                .toList();
        return new GearChecklistSummary(
                total,
                prepared,
                requiredTotal,
                requiredPrepared,
                requiredMissing,
                requiredMissing.isEmpty()
        );
    }
}
