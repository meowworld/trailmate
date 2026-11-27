package com.trailmate.adventure.dto.request;

import com.trailmate.adventure.rule.AdventureActionType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 执行行动请求；MOVE 必须携带 targetLocationId，其余行动忽略该字段。
 */
public record AdventureActionRequest(
        @NotNull(message = "行动类型不能为空")
        AdventureActionType actionType,

        Long targetLocationId,

        @NotBlank(message = "requestId 不能为空")
        @Size(max = 64, message = "requestId 长度不能超过 64")
        String requestId,

        @NotNull(message = "expectedVersion 不能为空")
        @Min(value = 0, message = "expectedVersion 不能为负数")
        Integer expectedVersion
) {
}
