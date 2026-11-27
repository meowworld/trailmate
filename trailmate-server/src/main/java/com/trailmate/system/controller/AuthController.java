package com.trailmate.system.controller;

import com.trailmate.common.api.Result;
import com.trailmate.system.dto.request.LoginRequest;
import com.trailmate.system.dto.request.RegisterRequest;
import com.trailmate.system.dto.response.AuthResponse;
import com.trailmate.system.dto.response.UserInfoResponse;
import com.trailmate.system.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：注册、登录、登出与当前用户。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * 注册账号（公开）：用户名唯一，成功后自动登录并返回令牌。
     * 用户名重复时返回业务码 409。
     */
    @PostMapping("/register")
    public Result<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return Result.success(authService.register(request));
    }

    /**
     * 账号密码登录（公开）：校验 BCrypt 密码并记录登录日志。
     * 凭证错误返回业务码 401，账号禁用返回 403。
     */
    @PostMapping("/login")
    public Result<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                      HttpServletRequest servletRequest) {
        return Result.success(authService.login(request, resolveClientIp(servletRequest)));
    }

    /**
     * 退出登录（需登录）：注销当前令牌。
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.success();
    }

    /**
     * 查询当前登录用户（需登录）：用户不存在时使会话失效并返回 401。
     */
    @GetMapping("/me")
    public Result<UserInfoResponse> me() {
        return Result.success(authService.currentUser());
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
