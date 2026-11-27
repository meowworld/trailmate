package com.trailmate.adventure.dto.response;

/**
 * 行动结果：最新旅程视图 + 本次结算摘要。
 */
public record ActionExecutionResponse(
        AdventureViewResponse adventure,
        String summary
) {
}
