package com.trailmate.adventure.controller;

import com.trailmate.adventure.dto.response.SceneDetailResponse;
import com.trailmate.adventure.dto.response.SceneListResponse;
import com.trailmate.adventure.service.SceneService;
import com.trailmate.common.api.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 场景接口（需登录）：场景列表与详情，数值均为游戏设定。
 */
@RestController
@RequestMapping("/api/scenes")
public class SceneController {

    private final SceneService sceneService;

    public SceneController(SceneService sceneService) {
        this.sceneService = sceneService;
    }

    /**
     * 开放场景列表（需登录）：仅返回状态为开放的场景摘要。
     */
    @GetMapping
    public Result<SceneListResponse> list() {
        return Result.success(sceneService.listScenes());
    }

    /**
     * 场景详情（需登录）：返回地点串线、起终点与行前安全提示。
     * 场景不存在或未开放时返回业务码 404。
     */
    @GetMapping("/{code}")
    public Result<SceneDetailResponse> detail(@PathVariable String code) {
        return Result.success(sceneService.getScene(code));
    }
}
