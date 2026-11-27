package com.trailmate.adventure.dto.response;

/**
 * 旅程行动次数统计，全部来自行动日志。
 */
public record JourneyStatsResponse(
        int actionCount,
        int moveCount,
        int restCount,
        int drinkCount,
        int eatCount,
        int exploreCount,
        int observeCount
) {
}
