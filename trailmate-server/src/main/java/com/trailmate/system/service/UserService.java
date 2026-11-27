package com.trailmate.system.service;

import com.trailmate.system.entity.SysUser;

public interface UserService {

    SysUser getByUsername(String username);

    SysUser getById(Long id);

    SysUser createUser(String username, String rawPassword, String nickname);

    void updateLastLoginTime(Long userId);

    void recordLoginLog(Long userId, String username, String ip, boolean success, String reason);
}
