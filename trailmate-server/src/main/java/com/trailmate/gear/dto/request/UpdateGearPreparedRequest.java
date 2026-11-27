package com.trailmate.gear.dto.request;

import jakarta.validation.constraints.NotNull;

public record UpdateGearPreparedRequest(
        @NotNull(message = "请提供准备状态")
        Boolean prepared
) {
}
