package com.trailmate.system.dto.response;

/**
 * 认证结果：访问令牌 + 当前用户信息。
 */
public record AuthResponse(String token, UserInfoResponse user) {
}
