package com.trailmate.gear.rule;

import com.trailmate.gear.dto.response.GearChecklistSummary;
import com.trailmate.gear.dto.response.GearItemResponse;

import java.util.List;

/**
 * 行前检查规则：必需装备齐全才允许出发。纯规则类，不依赖数据库与模型。
 */
public final class GearChecklistCalculator {

    /**
     * 工具类禁止实例化。
     */
    private GearChecklistCalculator() {
    }

    /**
     * 计算装备完成度和必需项缺口。
     *
     * <p>{@code ready} 只在所有必需装备均已准备时为 {@code true}；缺失编码保持
     * 输入顺序，供前端直接展示和冒险入口做规则拦截。</p>
     *
     * @param items 当前用户的装备状态
     * @return 总数、已准备数、必需项统计与缺失编码
     */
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
