package com.trailmate.system.dto.response;

import com.trailmate.system.entity.SysUser;

public record UserInfoResponse(Long id, String username, String nickname) {

    public static UserInfoResponse from(SysUser user) {
        return new UserInfoResponse(user.getId(), user.getUsername(), user.getNickname());
    }
}
