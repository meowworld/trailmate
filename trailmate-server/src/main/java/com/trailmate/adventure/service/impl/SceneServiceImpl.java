package com.trailmate.adventure.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.trailmate.adventure.dto.response.SceneDetailResponse;
import com.trailmate.adventure.dto.response.SceneListResponse;
import com.trailmate.adventure.dto.response.SceneLocationResponse;
import com.trailmate.adventure.dto.response.SceneSummaryResponse;
import com.trailmate.adventure.entity.AdventureLocation;
import com.trailmate.adventure.entity.AdventureScene;
import com.trailmate.adventure.mapper.AdventureLocationMapper;
import com.trailmate.adventure.mapper.AdventureSceneMapper;
import com.trailmate.adventure.rule.AdventureRules;
import com.trailmate.adventure.service.SceneService;
import com.trailmate.common.api.ErrorCodes;
import com.trailmate.common.exception.BizException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SceneServiceImpl implements SceneService {

    private final AdventureSceneMapper sceneMapper;
    private final AdventureLocationMapper locationMapper;

    public SceneServiceImpl(AdventureSceneMapper sceneMapper,
                            AdventureLocationMapper locationMapper) {
        this.sceneMapper = sceneMapper;
        this.locationMapper = locationMapper;
    }

    @Override
    public SceneListResponse listScenes() {
        List<AdventureScene> scenes = sceneMapper.selectList(new LambdaQueryWrapper<AdventureScene>()
                .eq(AdventureScene::getStatus, 1)
                .orderByAsc(AdventureScene::getId));
        return new SceneListResponse(scenes.stream()
                .map(SceneSummaryResponse::from)
                .toList());
    }

    @Override
    public SceneDetailResponse getScene(String code) {
        AdventureScene scene = sceneMapper.selectOne(new LambdaQueryWrapper<AdventureScene>()
                .eq(AdventureScene::getCode, code)
                .eq(AdventureScene::getStatus, 1));
        if (scene == null) {
            throw new BizException(ErrorCodes.NOT_FOUND, "场景不存在或未开放");
        }
        List<SceneLocationResponse> locations = locationMapper.selectList(new LambdaQueryWrapper<AdventureLocation>()
                        .eq(AdventureLocation::getSceneId, scene.getId())
                        .eq(AdventureLocation::getStatus, 1)
                        .orderByAsc(AdventureLocation::getSortOrder))
                .stream()
                .map(SceneLocationResponse::from)
                .toList();
        return new SceneDetailResponse(
                SceneSummaryResponse.from(scene),
                locations,
                AdventureRules.SAFETY_TIP
        );
    }
}
