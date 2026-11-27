package com.trailmate.adventure.dto.response;

import com.trailmate.adventure.entity.AdventurePlayerState;

/**
 * 玩家状态快照；version 用于行动请求的乐观锁校验。
 */
public record PlayerStateResponse(
        int energy,
        int maxEnergy,
        int timeRemainingMin,
        int waterUnits,
        int foodUnits,
        int version
) {

    /**
     * 将玩家状态实体转换为 API 快照。
     *
     * @param state 玩家状态实体
     * @return 包含乐观锁版本的状态响应
     */
    public static PlayerStateResponse from(AdventurePlayerState state) {
        return new PlayerStateResponse(
                state.getEnergy(),
                state.getMaxEnergy(),
                state.getTimeRemainingMin(),
                state.getWaterUnits(),
                state.getFoodUnits(),
                state.getVersion()
        );
    }
}
