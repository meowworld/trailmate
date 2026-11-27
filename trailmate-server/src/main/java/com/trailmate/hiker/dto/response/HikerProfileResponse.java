package com.trailmate.hiker.dto.response;

import com.trailmate.hiker.entity.HikerProfile;

import java.time.LocalDateTime;

public record HikerProfileResponse(
        Long id,
        String experienceLevel,
        String fitnessLevel,
        String adventureStyle,
        String personality,
        Boolean profileCompleted,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {

    /**
     * 将档案实体映射为稳定的 API 响应，避免直接暴露数据库实体。
     *
     * @param profile 档案实体
     * @return 档案响应
     */
    public static HikerProfileResponse from(HikerProfile profile) {
        return new HikerProfileResponse(
                profile.getId(),
                profile.getExperienceLevel(),
                profile.getFitnessLevel(),
                profile.getAdventureStyle(),
                profile.getPersonality(),
                profile.getProfileCompleted(),
                profile.getCreateTime(),
                profile.getUpdateTime()
        );
    }
}
