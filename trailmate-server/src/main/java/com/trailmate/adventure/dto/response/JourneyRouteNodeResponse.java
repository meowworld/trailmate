package com.trailmate.adventure.dto.response;

/**
 * 路线节点：由服务端根据地点顺序、实例当前地点和行动日志计算激活状态。
 */
public record JourneyRouteNodeResponse(
        SceneLocationResponse location,
        boolean visited,
        boolean current,
        boolean explored
) {
}
