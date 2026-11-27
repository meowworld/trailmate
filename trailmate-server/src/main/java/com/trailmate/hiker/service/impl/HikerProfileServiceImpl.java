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

    /**
     * 创建档案业务实现。
     *
     * @param hikerProfileMapper 档案表 Mapper
     */
    public HikerProfileServiceImpl(HikerProfileMapper hikerProfileMapper) {
        this.hikerProfileMapper = hikerProfileMapper;
    }

    /**
     * 查询档案并转换为与实体解耦的 API DTO。
     */
    @Override
    public HikerProfileResponse getByUserId(Long userId) {
        HikerProfile profile = findByUserId(userId);
        return profile == null ? null : HikerProfileResponse.from(profile);
    }

    /**
     * 创建首份档案；预查询冲突并依赖用户唯一索引防止并发重复建档。
     */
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

    /**
     * 更新已有档案并回读数据库结果，确保返回时间戳等持久化字段。
     */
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

    /**
     * 将受控枚举和可选性格描述写入实体；枚举在 DTO 层已完成类型校验。
     */
    private void applyRequest(HikerProfile profile, SaveHikerProfileRequest request) {
        profile.setExperienceLevel(request.experienceLevel().name());
        profile.setFitnessLevel(request.fitnessLevel().name());
        profile.setAdventureStyle(request.adventureStyle().name());
        profile.setPersonality(request.personality() == null || request.personality().isBlank()
                ? null
                : request.personality().trim());
    }

    /**
     * 按用户主键查询唯一档案。
     */
    private HikerProfile findByUserId(Long userId) {
        return hikerProfileMapper.selectOne(new LambdaQueryWrapper<HikerProfile>()
                .eq(HikerProfile::getUserId, userId));
    }
}
