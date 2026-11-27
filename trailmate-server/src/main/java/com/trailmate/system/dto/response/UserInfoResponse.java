package com.trailmate.system.dto.response;

import com.trailmate.system.entity.SysUser;

public record UserInfoResponse(Long id, String username, String nickname) {

    /**
     * 从数据库用户实体提取可公开的会话用户字段。
     *
     * @param user 用户实体
     * @return 不包含密码哈希等敏感字段的用户概要
     */
    public static UserInfoResponse from(SysUser user) {
        return new UserInfoResponse(user.getId(), user.getUsername(), user.getNickname());
    }
}
