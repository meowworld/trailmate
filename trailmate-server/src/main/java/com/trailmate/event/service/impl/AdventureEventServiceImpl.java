package com.trailmate.event.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.trailmate.event.dto.response.MissionProgressResponse;
import com.trailmate.event.dto.response.NpcResponse;
import com.trailmate.event.dto.response.TriggeredEventResponse;
import com.trailmate.event.entity.AdventureEvent;
import com.trailmate.event.entity.AdventureEventRecord;
import com.trailmate.event.entity.AdventureMission;
import com.trailmate.event.entity.NpcProfile;
import com.trailmate.event.mapper.AdventureEventMapper;
import com.trailmate.event.mapper.AdventureEventRecordMapper;
import com.trailmate.event.mapper.AdventureMissionMapper;
import com.trailmate.event.mapper.NpcProfileMapper;
import com.trailmate.event.rule.MissionProgressCalculator;
import com.trailmate.event.service.AdventureEventService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 任务、事件与 NPC 服务实现：事件触发依赖唯一索引保证幂等。
 */
@Service
public class AdventureEventServiceImpl implements AdventureEventService {

    private static final int MAX_LATEST_EVENTS = 20;

    private final AdventureMissionMapper missionMapper;
    private final AdventureEventMapper eventMapper;
    private final AdventureEventRecordMapper recordMapper;
    private final NpcProfileMapper npcMapper;

    /**
     * 创建任务、事件与 NPC 服务实现。
     *
     * @param missionMapper 任务定义 Mapper
     * @param eventMapper   事件定义 Mapper
     * @param recordMapper  事件触发记录 Mapper
     * @param npcMapper     NPC 资料 Mapper
     */
    public AdventureEventServiceImpl(AdventureMissionMapper missionMapper,
                                     AdventureEventMapper eventMapper,
                                     AdventureEventRecordMapper recordMapper,
                                     NpcProfileMapper npcMapper) {
        this.missionMapper = missionMapper;
        this.eventMapper = eventMapper;
        this.recordMapper = recordMapper;
        this.npcMapper = npcMapper;
    }

    /**
     * 查询地点上匹配类型的事件并逐条尝试写入触发记录。
     *
     * <p>预查询已记录事件可减少无效写入；并发场景仍由实例+事件唯一索引裁决，
     * 捕获冲突后视为已触发。方法只返回本次请求真正新增的事件。</p>
     */
    @Override
    @Transactional
    public List<TriggeredEventResponse> trigger(Long instanceId, Long sceneId, Long locationId, String triggerType) {
        if (instanceId == null || sceneId == null || locationId == null || triggerType == null) {
            return List.of();
        }
        List<AdventureEvent> candidates = eventMapper.selectList(new LambdaQueryWrapper<AdventureEvent>()
                .eq(AdventureEvent::getSceneId, sceneId)
                .eq(AdventureEvent::getLocationId, locationId)
                .eq(AdventureEvent::getTriggerType, triggerType)
                .eq(AdventureEvent::getStatus, 1)
                .orderByAsc(AdventureEvent::getSortOrder));
        if (candidates.isEmpty()) {
            return List.of();
        }
        List<Long> eventIds = candidates.stream().map(AdventureEvent::getId).toList();
        Set<Long> recorded = recordMapper.selectList(new LambdaQueryWrapper<AdventureEventRecord>()
                        .eq(AdventureEventRecord::getInstanceId, instanceId)
                        .in(AdventureEventRecord::getEventId, eventIds))
                .stream()
                .map(AdventureEventRecord::getEventId)
                .collect(Collectors.toSet());

        List<TriggeredEventResponse> triggered = new ArrayList<>();
        for (AdventureEvent event : candidates) {
            if (recorded.contains(event.getId())) {
                continue;
            }
            AdventureEventRecord record = new AdventureEventRecord();
            record.setInstanceId(instanceId);
            record.setEventId(event.getId());
            record.setTriggeredAt(LocalDateTime.now());
            try {
                recordMapper.insert(record);
            } catch (DuplicateKeyException ex) {
                // 并发行动下唯一索引兜底：视为已触发，不重复叙事。
                continue;
            }
            triggered.add(toResponse(record, event));
        }
        return triggered;
    }

    /**
     * 查询最近触发记录并批量加载事件定义，限制结果数量保护主视图性能。
     */
    @Override
    public List<TriggeredEventResponse> latestEvents(Long instanceId, int limit) {
        if (instanceId == null) {
            return List.of();
        }
        int safeLimit = Math.min(MAX_LATEST_EVENTS, Math.max(1, limit));
        List<AdventureEventRecord> records = recordMapper.selectList(new LambdaQueryWrapper<AdventureEventRecord>()
                .eq(AdventureEventRecord::getInstanceId, instanceId)
                .orderByDesc(AdventureEventRecord::getId)
                .last("LIMIT " + safeLimit));
        return toResponses(records);
    }

    /**
     * 查询旅程完整事件时间线，用于总结页还原已发生见闻。
     */
    @Override
    public List<TriggeredEventResponse> recordedEvents(Long instanceId) {
        if (instanceId == null) {
            return List.of();
        }
        List<AdventureEventRecord> records = recordMapper.selectList(new LambdaQueryWrapper<AdventureEventRecord>()
                .eq(AdventureEventRecord::getInstanceId, instanceId)
                .orderByAsc(AdventureEventRecord::getId));
        return toResponses(records);
    }

    /**
     * 加载启用任务并委托纯规则计算目标、进度和完成状态。
     */
    @Override
    public List<MissionProgressResponse> missionProgress(Long sceneId, int exploredCount, boolean reachedEnd) {
        if (sceneId == null) {
            return List.of();
        }
        List<AdventureMission> missions = missionMapper.selectList(new LambdaQueryWrapper<AdventureMission>()
                .eq(AdventureMission::getSceneId, sceneId)
                .eq(AdventureMission::getStatus, 1)
                .orderByAsc(AdventureMission::getSortOrder)
                .orderByAsc(AdventureMission::getId));
        return missions.stream()
                .map(mission -> {
                    int target = MissionProgressCalculator.targetOf(mission.getObjectiveValue());
                    int progress = MissionProgressCalculator.progress(
                            mission.getObjectiveType(), target, exploredCount, reachedEnd);
                    boolean completed = MissionProgressCalculator.completed(
                            mission.getObjectiveType(), target, exploredCount, reachedEnd);
                    return new MissionProgressResponse(
                            mission.getId(),
                            mission.getCode(),
                            mission.getName(),
                            mission.getDescription(),
                            mission.getObjectiveType(),
                            target,
                            progress,
                            completed,
                            mission.getRewardText()
                    );
                })
                .toList();
    }

    /**
     * 查询当前地点启用的静态 NPC，并按配置顺序返回。
     */
    @Override
    public List<NpcResponse> npcsAt(Long sceneId, Long locationId) {
        if (sceneId == null || locationId == null) {
            return List.of();
        }
        List<NpcProfile> npcs = npcMapper.selectList(new LambdaQueryWrapper<NpcProfile>()
                .eq(NpcProfile::getSceneId, sceneId)
                .eq(NpcProfile::getLocationId, locationId)
                .eq(NpcProfile::getStatus, 1)
                .orderByAsc(NpcProfile::getSortOrder)
                .orderByAsc(NpcProfile::getId));
        return npcs.stream()
                .map(npc -> new NpcResponse(
                        npc.getId(),
                        npc.getCode(),
                        npc.getName(),
                        npc.getRole(),
                        npc.getDescription(),
                        npc.getSafetyNote()))
                .toList();
    }

    /**
     * 批量加载事件定义并把触发记录转换为 DTO，避免逐条查询。
     */
    private List<TriggeredEventResponse> toResponses(List<AdventureEventRecord> records) {
        if (records.isEmpty()) {
            return List.of();
        }
        Set<Long> eventIds = records.stream()
                .map(AdventureEventRecord::getEventId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (eventIds.isEmpty()) {
            return List.of();
        }
        Map<Long, AdventureEvent> eventById = eventMapper.selectBatchIds(eventIds).stream()
                .collect(Collectors.toMap(AdventureEvent::getId, Function.identity(), (first, second) -> first));
        List<TriggeredEventResponse> responses = new ArrayList<>();
        for (AdventureEventRecord record : records) {
            AdventureEvent event = eventById.get(record.getEventId());
            if (event != null) {
                responses.add(toResponse(record, event));
            }
        }
        return responses;
    }

    /**
     * 合并事件定义和本次旅程触发时间，生成稳定的响应结构。
     */
    private TriggeredEventResponse toResponse(AdventureEventRecord record, AdventureEvent event) {
        return new TriggeredEventResponse(
                record.getId(),
                event.getId(),
                event.getCode(),
                event.getTitle(),
                event.getTriggerType(),
                event.getLocationId(),
                event.getNarrative(),
                event.getSafetyNote(),
                record.getTriggeredAt()
        );
    }
}
