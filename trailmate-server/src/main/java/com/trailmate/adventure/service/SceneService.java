package com.trailmate.adventure.service;

import com.trailmate.adventure.dto.response.SceneDetailResponse;
import com.trailmate.adventure.dto.response.SceneListResponse;

/**
 * 场景查询服务。
 */
public interface SceneService {

    /**
     * 查询所有启用场景。
     *
     * @return 场景摘要列表
     */
    SceneListResponse listScenes();

    /**
     * 按稳定编码查询启用场景及地点。
     *
     * @param code 场景编码
     * @return 场景详情
     */
    SceneDetailResponse getScene(String code);
}
