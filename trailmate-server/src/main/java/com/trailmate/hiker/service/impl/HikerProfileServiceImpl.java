package com.trailmate.hiker.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.trailmate.common.api.ErrorCodes;
import com.trailmate.common.exception.BizException;
import com.trailmate.hiker.dto.request.SaveHikerProfileRequest;
import com.trailmate.hiker.dto.response.HikerProfileResponse;
import com.trailmate.hiker.entity.HikerProfile;
import com.trailmate.hiker.mapper.HikerProfileMapper;
import com.trailmate.hiker.service.HikerProfileService;
import org.springframework.stereotype.Service;

@Service
public class HikerProfileServiceImpl implements HikerProfileService {

    private final HikerProfileMapper hikerProfileMapper;

    public HikerProfileServiceImpl(HikerProfileMapper hikerProfileMapper) {
        this.hikerProfileMapper = hikerProfileMapper;
    }

    @Override
    public HikerProfileResponse getByUserId(Long userId) {
        HikerProfile profile = findByUserId(userId);
        return profile == null ? null : HikerProfileResponse.from(profile);
    }

    @Override
    public HikerProfileResponse create(Long userId, SaveHikerProfileRequest request) {
        if (findByUserId(userId) != null) {
            throw new BizException(ErrorCodes.CONFLICT, "徒步者档案已存在");
        }

        HikerProfile profile = new HikerProfile();
        profile.setUserId(userId);
        applyRequest(profile, request);
        profile.setProfileCompleted(true);
        hikerProfileMapper.insert(profile);
        return HikerProfileResponse.from(hikerProfileMapper.selectById(profile.getId()));
    }

    @Override
    public HikerProfileResponse update(Long userId, SaveHikerProfileRequest request) {
        HikerProfile profile = findByUserId(userId);
        if (profile == null) {
            throw new BizException(ErrorCodes.NOT_FOUND, "尚未创建徒步者档案");
        }

        applyRequest(profile, request);
        profile.setProfileCompleted(true);
        hikerProfileMapper.updateById(profile);
        return HikerProfileResponse.from(hikerProfileMapper.selectById(profile.getId()));
    }

    private void applyRequest(HikerProfile profile, SaveHikerProfileRequest request) {
        profile.setExperienceLevel(request.experienceLevel().name());
        profile.setFitnessLevel(request.fitnessLevel().name());
        profile.setAdventureStyle(request.adventureStyle().name());
        profile.setPersonality(request.personality() == null || request.personality().isBlank()
                ? null
                : request.personality().trim());
    }

    private HikerProfile findByUserId(Long userId) {
        return hikerProfileMapper.selectOne(new LambdaQueryWrapper<HikerProfile>()
                .eq(HikerProfile::getUserId, userId));
    }
}
