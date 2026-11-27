package com.trailmate.adventure.service.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.trailmate.adventure.dto.response.AdventureLogPageResponse;
import com.trailmate.adventure.dto.response.AdventureLogResponse;
import com.trailmate.adventure.dto.response.AdventureViewResponse;
import com.trailmate.adventure.dto.response.AvailableActionResponse;
import com.trailmate.adventure.dto.response.JourneyEventResponse;
import com.trailmate.adventure.dto.response.PlayerStateResponse;
import com.trailmate.adventure.dto.response.SceneLocationResponse;
import com.trailmate.adventure.dto.response.SceneSummaryResponse;
import com.trailmate.adventure.entity.AdventureActionLog;
import com.trailmate.adventure.entity.AdventureInstance;
import com.trailmate.adventure.entity.AdventureLocation;
import com.trailmate.adventure.entity.AdventureLocationLink;
import com.trailmate.adventure.entity.AdventurePlayerState;
import com.trailmate.adventure.entity.AdventureScene;
import com.trailmate.adventure.mapper.AdventureActionLogMapper;
import com.trailmate.adventure.mapper.AdventureLocationLinkMapper;
import com.trailmate.adventure.mapper.AdventureLocationMapper;
import com.trailmate.adventure.mapper.AdventureSceneMapper;
import com.trailmate.adventure.rule.AdventureRules;
import com.trailmate.adventure.rule.AdventureStatus;
import com.trailmate.event.dto.response.MissionProgressResponse;
import com.trailmate.event.dto.response.NpcResponse;
import com.trailmate.event.dto.response.TriggeredEventResponse;
import com.trailmate.event.service.AdventureEventService;
import com.trailmate.hiker.entity.HikerProfile;
import com.trailmate.hiker.enums.FitnessLevel;
import com.trailmate.hiker.mapper.HikerProfileMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 旅程视图装配：只读取状态并组装 DTO，不修改任何数据。
 */
@Component
public class AdventureViewAssembler {

    private static final int LATEST_LOG_LIMIT = 10;
    private static final int LATEST_EVENT_LIMIT = 5;

    private final AdventureSceneMapper sceneMapper;
    private final AdventureLocationMapper locationMapper;
    private final AdventureLocationLinkMapper linkMapper;
    private final AdventureActionLogMapper actionLogMapper;
    private final HikerProfileMapper hikerProfileMapper;
    private final AdventureEventService eventService;

    public AdventureViewAssembler(AdventureSceneMapper sceneMapper,
                                  AdventureLocationMapper locationMapper,
                                  AdventureLocationLinkMapper linkMapper,
                                  AdventureActionLogMapper actionLogMapper,
                                  HikerProfileMapper hikerProfileMapper,
                                  AdventureEventService eventService) {
        this.sceneMapper = sceneMapper;
        this.locationMapper = locationMapper;
        this.linkMapper = linkMapper;
        this.actionLogMapper = actionLogMapper;
        this.hikerProfileMapper = hikerProfileMapper;
        this.eventService = eventService;
    }

    /**
     * 组装完整旅程视图；非 ACTIVE 状态不返回可用行动。
     */
    public AdventureViewResponse assemble(AdventureInstance instance, AdventurePlayerState state) {
        AdventureScene scene = sceneMapper.selectById(instance.getSceneId());
        AdventureLocation current = locationMapper.selectById(instance.getCurrentLocationId());
        Map<Long, AdventureLocation> locationById = loadSceneLocations(instance.getSceneId()).stream()
                .collect(Collectors.toMap(AdventureLocation::getId, Function.identity(), (first, second) -> first));
        AdventureStatus status = AdventureStatus.fromCode(instance.getStatus());
        List<AvailableActionResponse> actions = status != null && status.canAct()
                ? buildActions(instance, state, current, locationById)
                : List.of();
        List<AdventureLogResponse> latestLogs = loadLatestLogs(instance, locationById);
        int exploredCount = exploredCount(instance.getId());
        boolean reachedEnd = AdventureStatus.COMPLETED.name().equals(instance.getStatus());
        List<MissionProgressResponse> missions = eventService.missionProgress(
                instance.getSceneId(), exploredCount, reachedEnd);
        List<NpcResponse> currentNpcs = current == null
                ? List.of()
                : eventService.npcsAt(instance.getSceneId(), current.getId());
        List<JourneyEventResponse> latestEvents = toEventViews(
                eventService.latestEvents(instance.getId(), LATEST_EVENT_LIMIT), locationById);
        return new AdventureViewResponse(
                instance.getId(),
                instance.getStatus(),
                scene == null ? null : SceneSummaryResponse.from(scene),
                current == null ? null : SceneLocationResponse.from(current),
                PlayerStateResponse.from(state),
                actions,
                latestLogs,
                missions,
                currentNpcs,
                latestEvents,
                instance.getStartedAt(),
                instance.getEndedAt(),
                instance.getEndReason(),
                buildNarrative(instance, status, current),
                AdventureRules.SAFETY_TIP
        );
    }

    /**
     * 把事件包数据转换为带地点名称的视图，供旅程视图与总结复用。
     */
    public List<JourneyEventResponse> assembleEvents(Long sceneId, List<TriggeredEventResponse> events) {
        if (events == null || events.isEmpty()) {
            return List.of();
        }
        Map<Long, AdventureLocation> locationById = loadSceneLocations(sceneId).stream()
                .collect(Collectors.toMap(AdventureLocation::getId, Function.identity(), (first, second) -> first));
        return toEventViews(events, locationById);
    }

    /**
     * 分页查询行动日志（倒序），地点名称由场景内地点映射补齐。
     */
    public AdventureLogPageResponse pageLogs(AdventureInstance instance, int page, int pageSize) {
        long total = actionLogMapper.selectCount(new LambdaQueryWrapper<AdventureActionLog>()
                .eq(AdventureActionLog::getInstanceId, instance.getId()));
        long offset = (long) (page - 1) * pageSize;
        List<AdventureActionLog> logs = actionLogMapper.selectList(new LambdaQueryWrapper<AdventureActionLog>()
                .eq(AdventureActionLog::getInstanceId, instance.getId())
                .orderByDesc(AdventureActionLog::getId)
                .last("LIMIT " + pageSize + " OFFSET " + offset));
        Map<Long, AdventureLocation> locationById = loadSceneLocations(instance.getSceneId()).stream()
                .collect(Collectors.toMap(AdventureLocation::getId, Function.identity(), (first, second) -> first));
        List<AdventureLogResponse> items = logs.stream()
                .map(log -> toLogResponse(log, locationById))
                .toList();
        return new AdventureLogPageResponse(items, total, page, pageSize);
    }

    private List<AvailableActionResponse> buildActions(AdventureInstance instance,
                                                       AdventurePlayerState state,
                                                       AdventureLocation current,
                                                       Map<Long, AdventureLocation> locationById) {
        List<AvailableActionResponse> actions = new ArrayList<>();
        if (current != null) {
            FitnessLevel fitness = resolveFitness(instance.getUserId());
            List<AdventureLocationLink> links = linkMapper.selectList(new LambdaQueryWrapper<AdventureLocationLink>()
                    .eq(AdventureLocationLink::getFromLocationId, current.getId())
                    .eq(AdventureLocationLink::getStatus, 1));
            for (AdventureLocationLink link : links) {
                AdventureLocation target = locationById.get(link.getToLocationId());
                if (target == null || !Integer.valueOf(1).equals(target.getStatus())) {
                    continue;
                }
                actions.add(new AvailableActionResponse(
                        "MOVE",
                        target.getId(),
                        target.getName(),
                        "前往" + target.getName(),
                        link.getDurationMin(),
                        AdventureRules.moveEnergyCost(link.getEnergyCost(), fitness)
                ));
            }
        }
        actions.add(new AvailableActionResponse("REST", null, null, "原地休息",
                AdventureRules.REST_TIME_COST_MIN, null));
        if (state.getWaterUnits() > 0) {
            actions.add(new AvailableActionResponse("DRINK", null, null, "喝水",
                    AdventureRules.DRINK_TIME_COST_MIN, null));
        }
        if (state.getFoodUnits() > 0) {
            actions.add(new AvailableActionResponse("EAT", null, null, "进食",
                    AdventureRules.EAT_TIME_COST_MIN, null));
        }
        if (current != null && !explored(instance.getId(), current.getId())) {
            actions.add(new AvailableActionResponse("EXPLORE", null, null, "探索周边",
                    AdventureRules.EXPLORE_TIME_COST_MIN, AdventureRules.EXPLORE_ENERGY_COST));
        }
        actions.add(new AvailableActionResponse("OBSERVE", null, null, "观察环境",
                AdventureRules.OBSERVE_TIME_COST_MIN, AdventureRules.OBSERVE_ENERGY_COST));
        return actions;
    }

    private boolean explored(Long instanceId, Long locationId) {
        return actionLogMapper.selectCount(new LambdaQueryWrapper<AdventureActionLog>()
                .eq(AdventureActionLog::getInstanceId, instanceId)
                .eq(AdventureActionLog::getActionType, "EXPLORE")
                .eq(AdventureActionLog::getFromLocationId, locationId)) > 0;
    }

    private int exploredCount(Long instanceId) {
        List<AdventureActionLog> logs = actionLogMapper.selectList(new LambdaQueryWrapper<AdventureActionLog>()
                .eq(AdventureActionLog::getInstanceId, instanceId)
                .eq(AdventureActionLog::getActionType, "EXPLORE")
                .select(AdventureActionLog::getFromLocationId));
        return (int) logs.stream()
                .map(AdventureActionLog::getFromLocationId)
                .filter(Objects::nonNull)
                .distinct()
                .count();
    }

    private List<JourneyEventResponse> toEventViews(List<TriggeredEventResponse> events,
                                                    Map<Long, AdventureLocation> locationById) {
        if (events == null || events.isEmpty()) {
            return List.of();
        }
        return events.stream()
                .map(event -> JourneyEventResponse.from(event, locationName(event.locationId(), locationById)))
                .toList();
    }

    private List<AdventureLogResponse> loadLatestLogs(AdventureInstance instance,
                                                      Map<Long, AdventureLocation> locationById) {
        List<AdventureActionLog> logs = actionLogMapper.selectList(new LambdaQueryWrapper<AdventureActionLog>()
                .eq(AdventureActionLog::getInstanceId, instance.getId())
                .orderByDesc(AdventureActionLog::getId)
                .last("LIMIT " + LATEST_LOG_LIMIT));
        return logs.stream()
                .map(log -> toLogResponse(log, locationById))
                .toList();
    }

    private AdventureLogResponse toLogResponse(AdventureActionLog log, Map<Long, AdventureLocation> locationById) {
        return new AdventureLogResponse(
                log.getId(),
                log.getActionType(),
                locationName(log.getFromLocationId(), locationById),
                locationName(log.getToLocationId(), locationById),
                log.getEnergyDelta(),
                log.getTimeDelta(),
                log.getWaterDelta(),
                log.getFoodDelta(),
                log.getResultSummary(),
                log.getCreateTime()
        );
    }

    private String locationName(Long locationId, Map<Long, AdventureLocation> locationById) {
        if (locationId == null) {
            return null;
        }
        AdventureLocation location = locationById.get(locationId);
        return location == null ? null : location.getName();
    }

    private String buildNarrative(AdventureInstance instance, AdventureStatus status, AdventureLocation current) {
        if (status == AdventureStatus.COMPLETED) {
            return "你已抵达旅程终点「" + safeName(current) + "」。完成体验后请按原路安全返程。";
        }
        if (status == AdventureStatus.ABORTED) {
            String reason = instance.getEndReason() == null ? "安全结束" : instance.getEndReason();
            return "旅程已安全结束（" + reason + "）。请以现实安全为先，量力而行。";
        }
        if (current != null && current.getDescription() != null && !current.getDescription().isBlank()) {
            return current.getDescription();
        }
        return current == null ? "旅程已创建。" : "你正在「" + current.getName() + "」。";
    }

    private String safeName(AdventureLocation location) {
        return location == null ? "终点" : location.getName();
    }

    private List<AdventureLocation> loadSceneLocations(Long sceneId) {
        return locationMapper.selectList(new LambdaQueryWrapper<AdventureLocation>()
                .eq(AdventureLocation::getSceneId, sceneId)
                .orderByAsc(AdventureLocation::getSortOrder));
    }

    private FitnessLevel resolveFitness(Long userId) {
        HikerProfile profile = hikerProfileMapper.selectOne(new LambdaQueryWrapper<HikerProfile>()
                .eq(HikerProfile::getUserId, userId));
        if (profile == null || profile.getFitnessLevel() == null) {
            return FitnessLevel.MEDIUM;
        }
        try {
            return FitnessLevel.valueOf(profile.getFitnessLevel());
        } catch (IllegalArgumentException ex) {
            return FitnessLevel.MEDIUM;
        }
    }
}
