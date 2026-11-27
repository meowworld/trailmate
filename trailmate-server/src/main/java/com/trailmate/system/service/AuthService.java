package com.trailmate.system.service;

import com.trailmate.system.dto.request.LoginRequest;
import com.trailmate.system.dto.request.RegisterRequest;
import com.trailmate.system.dto.response.AuthResponse;
import com.trailmate.system.dto.response.UserInfoResponse;

/**
 * 认证业务服务：封装凭据校验、用户注册和 SaToken 会话生命周期。
 */
public interface AuthService {

    /**
     * 注册新用户并在成功后立即建立登录会话。
     *
     * @param request 注册资料
     * @return 用户信息与访问令牌
     */
    AuthResponse register(RegisterRequest request);

    /**
     * 校验账号密码和账号状态，成功后签发新的访问令牌。
     *
     * @param request  登录凭证
     * @param clientIp 登录日志使用的客户端地址
     * @return 用户信息与访问令牌
     */
    AuthResponse login(LoginRequest request, String clientIp);

    /**
     * 根据当前 SaToken 会话读取用户信息；用户已不存在时注销失效会话。
     *
     * @return 当前登录用户概要
     */
    UserInfoResponse currentUser();

    /**
     * 注销当前浏览器的登录会话。
     */
    void logout();
}
