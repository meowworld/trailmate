package com.trailmate.hiker.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.trailmate.common.api.Result;
import com.trailmate.hiker.dto.request.SaveHikerProfileRequest;
import com.trailmate.hiker.dto.response.HikerProfileResponse;
import com.trailmate.hiker.service.HikerProfileService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 徒步者档案接口：用户身份一律取自服务端登录态。
 */
@RestController
@RequestMapping("/api/hikers")
public class HikerProfileController {

    private final HikerProfileService hikerProfileService;

    /**
     * 创建徒步者档案接口控制器。
     *
     * @param hikerProfileService 档案业务服务
     */
    public HikerProfileController(HikerProfileService hikerProfileService) {
        this.hikerProfileService = hikerProfileService;
    }

    /**
     * 查询当前用户档案（需登录）：尚未建档时 data 为 null，便于前端判断首次建档。
     *
     * @return 当前登录用户档案；未建档时数据为 {@code null}
     */
    @GetMapping("/profile")
    public Result<HikerProfileResponse> getProfile() {
        return Result.success(hikerProfileService.getByUserId(StpUtil.getLoginIdAsLong()));
    }

    /**
     * 创建当前用户档案（需登录）：创建后 profileCompleted=true。
     * 档案已存在时返回业务码 409。
     *
     * @param request 已通过枚举与字段校验的档案资料
     * @return 新建后的档案
     */
    @PostMapping("/profile")
    public Result<HikerProfileResponse> createProfile(@Valid @RequestBody SaveHikerProfileRequest request) {
        return Result.success(hikerProfileService.create(StpUtil.getLoginIdAsLong(), request));
    }

    /**
     * 更新当前用户档案（需登录）：档案不存在时返回业务码 404。
     *
     * @param request 已通过枚举与字段校验的档案资料
     * @return 更新后的档案
     */
    @PutMapping("/profile")
    public Result<HikerProfileResponse> updateProfile(@Valid @RequestBody SaveHikerProfileRequest request) {
        return Result.success(hikerProfileService.update(StpUtil.getLoginIdAsLong(), request));
    }
}
