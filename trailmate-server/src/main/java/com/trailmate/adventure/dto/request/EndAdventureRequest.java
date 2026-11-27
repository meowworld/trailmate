package com.trailmate.adventure.dto.request;

import jakarta.validation.constraints.Size;

/**
 * 结束旅程请求；reason 为空时按 user_abort 记录。
 */
public record EndAdventureRequest(
        @Size(max = 255, message = "结束原因长度不能超过 255")
        String reason
) {
}
