package com.trailmate.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.trailmate.system.entity.SysLoginLog;
import com.trailmate.system.entity.SysUser;
import com.trailmate.system.mapper.SysLoginLogMapper;
import com.trailmate.system.mapper.SysUserMapper;
import com.trailmate.system.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UserServiceImpl implements UserService {

    private final SysUserMapper sysUserMapper;
    private final SysLoginLogMapper sysLoginLogMapper;
    private final PasswordEncoder passwordEncoder;

    /**
     * 创建用户持久化服务。
     *
     * @param sysUserMapper      用户表 Mapper
     * @param sysLoginLogMapper  登录日志表 Mapper
     * @param passwordEncoder    密码哈希编码器
     */
    public UserServiceImpl(SysUserMapper sysUserMapper,
                           SysLoginLogMapper sysLoginLogMapper,
                           PasswordEncoder passwordEncoder) {
        this.sysUserMapper = sysUserMapper;
        this.sysLoginLogMapper = sysLoginLogMapper;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 使用登录名唯一查询用户。
     */
    @Override
    public SysUser getByUsername(String username) {
        return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
    }

    /**
     * 使用主键读取用户，最多返回一条记录。
     */
    @Override
    public SysUser getById(Long id) {
        return sysUserMapper.selectById(id);
    }

    /**
     * 写入新用户；调用方提供的明文密码在落库前转换为 BCrypt 哈希。
     */
    @Override
    public SysUser createUser(String username, String rawPassword, String nickname) {
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setNickname(nickname == null || nickname.isBlank() ? username : nickname.trim());
        user.setStatus(1);
        sysUserMapper.insert(user);
        return user;
    }

    /**
     * 只更新最近登录时间，避免覆盖用户其他字段。
     */
    @Override
    public void updateLastLoginTime(Long userId) {
        SysUser update = new SysUser();
        update.setId(userId);
        update.setLastLoginTime(LocalDateTime.now());
        sysUserMapper.updateById(update);
    }

    /**
     * 追加登录审计日志；状态值 1 表示成功、0 表示失败。
     */
    @Override
    public void recordLoginLog(Long userId, String username, String ip, boolean success, String reason) {
        SysLoginLog log = new SysLoginLog();
        log.setUserId(userId);
        log.setUsername(username);
        log.setLoginIp(ip);
        log.setLoginStatus(success ? 1 : 0);
        log.setFailureReason(reason);
        sysLoginLogMapper.insert(log);
    }
}
