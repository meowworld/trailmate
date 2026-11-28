package com.trailmate.ai.dto.tool;

import com.trailmate.ai.rule.LeaderToolErrors;

import java.util.List;

/**
 * 可用行动工具结果：由服务端规则计算，模型只能据此建议，不能直接执行。
 */
public record AvailableActionsToolResult(
        boolean hasAdventure,
        String error,
        Long instanceId,
        String status,
        List<Action> actions
) {

    /**
     * 单个候选行动摘要。
     */
    public record Action(
            String type,
            String label,
            String targetLocationName,
            Integer durationMin,
            Integer energyCost
    ) {
    }

    /**
     * 登录上下文缺失时的安全结果。
     *
     * @return 不含用户数据的错误结果
     */
    public static AvailableActionsToolResult unauthorized() {
        return new AvailableActionsToolResult(false, LeaderToolErrors.UNAUTHORIZED, null, null, List.of());
    }

    /**
     * 当前没有活动旅程时的结果。
     *
     * @return 空行动列表
     */
    public static AvailableActionsToolResult noAdventure() {
        return new AvailableActionsToolResult(false, null, null, null, List.of());
    }

    /**
     * 查询失败时的安全结果。
     *
     * @return 不含内部异常细节的错误结果
     */
    public static AvailableActionsToolResult queryFailed() {
        return new AvailableActionsToolResult(false, LeaderToolErrors.QUERY_FAILED, null, null, List.of());
    }
}
