package com.trailmate.hiker.service;

import com.trailmate.hiker.dto.request.SaveHikerProfileRequest;
import com.trailmate.hiker.dto.response.HikerProfileResponse;

/**
 * 徒步者档案业务服务：每个用户最多维护一份主档案。
 */
public interface HikerProfileService {

    /**
     * 查询指定用户的档案；未创建时返回 {@code null}。
     *
     * @param userId 当前登录用户主键
     * @return 档案响应或 {@code null}
     */
    HikerProfileResponse getByUserId(Long userId);

    /**
     * 为指定用户创建首份档案。
     *
     * @param userId  当前登录用户主键
     * @param request 档案资料
     * @return 新建档案
     */
    HikerProfileResponse create(Long userId, SaveHikerProfileRequest request);

    /**
     * 覆盖指定用户的可编辑档案字段。
     *
     * @param userId  当前登录用户主键
     * @param request 档案资料
     * @return 更新后的档案
     */
    HikerProfileResponse update(Long userId, SaveHikerProfileRequest request);
}
