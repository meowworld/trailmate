package com.trailmate.ai.dto.tool;

import com.trailmate.ai.rule.LeaderToolErrors;

import java.util.List;

/**
 * 当前旅程状态工具结果：只读快照，无任何写能力。
 */
public record AdventureStatusToolResult(
        boolean hasAdventure,
        String error,
        Long instanceId,
        String status,
        String sceneName,
        String locationName,
        Integer energy,
        Integer maxEnergy,
        Integer timeRemainingMin,
        Integer waterUnits,
        Integer foodUnits,
        List<String> missions,
        String narrative
) {

    /**
     * 登录上下文缺失时的安全结果。
     *
     * @return 不包含任何用户数据的错误结果
     */
    public static AdventureStatusToolResult unauthorized() {
        return new AdventureStatusToolResult(false, LeaderToolErrors.UNAUTHORIZED, null, null, null, null,
                null, null, null, null, null, List.of(), null);
    }

    /**
     * 当前没有活动旅程时的结果。
     *
     * @return 明确告知模型无旅程，避免其编造状态
     */
    public static AdventureStatusToolResult noAdventure() {
        return new AdventureStatusToolResult(false, null, null, null, null, null,
                null, null, null, null, null, List.of(), null);
    }

    /**
     * 查询失败时的安全结果。
     *
     * @return 不含内部异常细节的错误结果
     */
    public static AdventureStatusToolResult queryFailed() {
        return new AdventureStatusToolResult(false, LeaderToolErrors.QUERY_FAILED, null, null, null, null,
                null, null, null, null, null, List.of(), null);
    }
}
