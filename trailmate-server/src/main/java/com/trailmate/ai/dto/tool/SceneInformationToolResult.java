package com.trailmate.ai.dto.tool;

import com.trailmate.ai.rule.LeaderToolErrors;

import java.util.List;

/**
 * 场景信息工具结果：只返回场景与地点摘要，不包含相册二进制或其他用户数据。
 */
public record SceneInformationToolResult(
        boolean found,
        String error,
        String code,
        String name,
        String description,
        String difficulty,
        String safetyTip,
        List<Location> locations
) {

    /**
     * 地点摘要；海拔为游戏设定值。
     */
    public record Location(
            String code,
            String name,
            String description,
            Integer altitudeM,
            boolean start,
            boolean end
    ) {
    }

    /**
     * 登录上下文缺失时的安全结果。
     *
     * @return 不含用户数据的错误结果
     */
    public static SceneInformationToolResult unauthorized() {
        return new SceneInformationToolResult(false, LeaderToolErrors.UNAUTHORIZED, null, null, null, null,
                null, List.of());
    }

    /**
     * 场景编码未通过白名单时的结果。
     *
     * @return 明确拒绝非法编码
     */
    public static SceneInformationToolResult invalidCode() {
        return new SceneInformationToolResult(false, LeaderToolErrors.INVALID_SCENE_CODE, null, null, null, null,
                null, List.of());
    }

    /**
     * 场景不存在或未开放时的结果。
     *
     * @return 不含资源存在性细节的错误结果
     */
    public static SceneInformationToolResult notFound() {
        return new SceneInformationToolResult(false, LeaderToolErrors.SCENE_NOT_FOUND, null, null, null, null,
                null, List.of());
    }

    /**
     * 查询失败时的安全结果。
     *
     * @return 不含内部异常细节的错误结果
     */
    public static SceneInformationToolResult queryFailed() {
        return new SceneInformationToolResult(false, LeaderToolErrors.QUERY_FAILED, null, null, null, null,
                null, List.of());
    }
}
