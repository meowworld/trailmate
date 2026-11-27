package com.trailmate.system.dto;

/**
 * 健康检查结果：数据库状态用于启动自检，不等同于游戏业务状态。
 */
public record HealthStatusResponse(
        String status,
        String application,
        String database,
        String serverTime
) {
}
