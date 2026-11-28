package com.trailmate.ai.dto.tool;

import com.trailmate.ai.rule.LeaderToolErrors;

import java.util.List;

/**
 * 装备清单工具结果：仅当前登录用户，必需项缺失由 Java 规则计算。
 */
public record GearChecklistToolResult(
        String error,
        int total,
        int prepared,
        int requiredTotal,
        int requiredPrepared,
        List<String> requiredMissing,
        boolean ready
) {

    /**
     * 登录上下文缺失时的安全结果。
     *
     * @return 不含用户数据的错误结果
     */
    public static GearChecklistToolResult unauthorized() {
        return new GearChecklistToolResult(LeaderToolErrors.UNAUTHORIZED, 0, 0, 0, 0, List.of(), false);
    }

    /**
     * 查询失败时的安全结果。
     *
     * @return 不含内部异常细节的错误结果
     */
    public static GearChecklistToolResult queryFailed() {
        return new GearChecklistToolResult(LeaderToolErrors.QUERY_FAILED, 0, 0, 0, 0, List.of(), false);
    }
}
