package com.trailmate.adventure.service;

import com.trailmate.adventure.dto.response.SceneDetailResponse;
import com.trailmate.adventure.dto.response.SceneListResponse;

/**
 * 场景查询服务。
 */
public interface SceneService {

    SceneListResponse listScenes();

    SceneDetailResponse getScene(String code);
}
