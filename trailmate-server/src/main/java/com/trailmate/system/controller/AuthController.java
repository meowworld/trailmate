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

    /**
     * 创建认证接口控制器。
     *
     * @param authService 认证业务服务，负责注册、登录令牌签发和会话注销
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * 注册账号（公开）：用户名唯一，成功后自动登录并返回令牌。
     * 用户名重复时返回业务码 409。
     *
     * @param request 已通过字段校验的注册信息
     * @return 新用户信息及 SaToken 访问令牌
     */
    @PostMapping("/register")
    public Result<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return Result.success(authService.register(request));
    }

    /**
     * 账号密码登录（公开）：校验 BCrypt 密码并记录登录日志。
     * 凭证错误返回业务码 401，账号禁用返回 403。
     *
     * @param request        已通过字段校验的登录凭证
     * @param servletRequest 原始 HTTP 请求，用于提取客户端 IP
     * @return 当前用户信息及新的 SaToken 访问令牌
     */
    @PostMapping("/login")
    public Result<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                      HttpServletRequest servletRequest) {
        return Result.success(authService.login(request, resolveClientIp(servletRequest)));
    }

    /**
     * 退出登录（需登录）：注销当前令牌。
     *
     * @return 无业务数据的成功响应
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.success();
    }

    /**
     * 查询当前登录用户（需登录）：用户不存在时使会话失效并返回 401。
     *
     * @return 当前 SaToken 会话对应的用户概要
     */
    @GetMapping("/me")
    public Result<UserInfoResponse> me() {
        return Result.success(authService.currentUser());
    }

    /**
     * 解析登录审计使用的客户端 IP。
     *
     * <p>优先读取反向代理追加的 {@code X-Forwarded-For} 首段；缺失时回退到
     * Servlet 容器提供的远端地址。仅用于登录日志，不作为鉴权依据。</p>
     *
     * @param request 当前 HTTP 请求
     * @return 非空的客户端地址文本
     */
    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
