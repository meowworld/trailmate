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
