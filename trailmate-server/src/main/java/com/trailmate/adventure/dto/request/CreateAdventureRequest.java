package com.trailmate.adventure.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 开始旅程请求；requestId 预留给客户端幂等追踪，重复开始由 active_token 兜底。
 */
public record CreateAdventureRequest(
        @NotBlank(message = "场景编码不能为空")
        @Size(max = 50, message = "场景编码长度不能超过 50")
        String sceneCode,

        @Size(max = 64, message = "requestId 长度不能超过 64")
        String requestId
) {
}
