package com.trailmate.system.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.trailmate.common.api.ErrorCodes;
import com.trailmate.common.exception.BizException;
import com.trailmate.system.dto.request.LoginRequest;
import com.trailmate.system.dto.request.RegisterRequest;
import com.trailmate.system.dto.response.AuthResponse;
import com.trailmate.system.dto.response.UserInfoResponse;
import com.trailmate.system.entity.SysUser;
import com.trailmate.system.service.AuthService;
import com.trailmate.system.service.UserService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    /**
     * 创建认证业务实现。
     *
     * @param userService     用户持久化服务
     * @param passwordEncoder BCrypt 密码编码器
     */
    public AuthServiceImpl(UserService userService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 创建账号、处理并发唯一键冲突并立即登录。
     *
     * <p>预查询用于给出稳定错误；数据库唯一索引仍是并发场景的最终裁决。</p>
     */
    @Override
    public AuthResponse register(RegisterRequest request) {
        if (userService.getByUsername(request.username()) != null) {
            throw new BizException(ErrorCodes.CONFLICT, "用户名已被注册");
        }

        SysUser user;
        try {
            user = userService.createUser(request.username(), request.password(), request.nickname());
        } catch (DuplicateKeyException ex) {
            throw new BizException(ErrorCodes.CONFLICT, "用户名已被注册");
        }

        StpUtil.login(user.getId());
        return new AuthResponse(StpUtil.getTokenValue(), UserInfoResponse.from(user));
    }

    /**
     * 校验凭据与账号状态，记录成功/失败审计后签发 SaToken。
     *
     * <p>错误密码和不存在账号统一返回相同提示，避免向调用方泄露账号是否存在。
     * 登录失败不会改变用户资料，只追加登录日志。</p>
     */
    @Override
    public AuthResponse login(LoginRequest request, String clientIp) {
        SysUser user = userService.getByUsername(request.username());
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            userService.recordLoginLog(user == null ? null : user.getId(),
                    request.username(), clientIp, false, "用户名或密码错误");
            throw new BizException(ErrorCodes.UNAUTHORIZED, "用户名或密码错误");
        }

        if (!Integer.valueOf(1).equals(user.getStatus())) {
            userService.recordLoginLog(user.getId(), user.getUsername(), clientIp, false, "账号已被禁用");
            throw new BizException(ErrorCodes.FORBIDDEN, "账号已被禁用");
        }

        userService.updateLastLoginTime(user.getId());
        userService.recordLoginLog(user.getId(), user.getUsername(), clientIp, true, null);

        StpUtil.login(user.getId());
        return new AuthResponse(StpUtil.getTokenValue(), UserInfoResponse.from(user));
    }

    /**
     * 从当前 SaToken 会话读取用户，并清理指向已删除用户的失效会话。
     */
    @Override
    public UserInfoResponse currentUser() {
        Long userId = StpUtil.getLoginIdAsLong();
        SysUser user = userService.getById(userId);
        if (user == null) {
            StpUtil.logout();
            throw new BizException(ErrorCodes.UNAUTHORIZED, "登录状态无效");
        }
        return UserInfoResponse.from(user);
    }

    /**
     * 注销当前 SaToken 会话。
     */
    @Override
    public void logout() {
        StpUtil.logout();
    }
}
