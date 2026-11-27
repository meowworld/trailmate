package com.trailmate.hiker.service;

import com.trailmate.hiker.dto.request.SaveHikerProfileRequest;
import com.trailmate.hiker.dto.response.HikerProfileResponse;

public interface HikerProfileService {

    /** 查询当前用户档案；未创建时返回 null。 */
    HikerProfileResponse getByUserId(Long userId);

    HikerProfileResponse create(Long userId, SaveHikerProfileRequest request);

    HikerProfileResponse update(Long userId, SaveHikerProfileRequest request);
}
