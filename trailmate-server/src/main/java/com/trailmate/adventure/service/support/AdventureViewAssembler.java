package com.trailmate.adventure.service.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.trailmate.adventure.dto.response.AdventureLogPageResponse;
import com.trailmate.adventure.dto.response.AdventureLogResponse;
import com.trailmate.adventure.dto.response.AdventureViewResponse;
import com.trailmate.adventure.dto.response.AvailableActionResponse;
import com.trailmate.adventure.dto.response.JourneyEventResponse;
import com.trailmate.adventure.dto.response.JourneyRouteNodeResponse;
import com.trailmate.adventure.dto.response.LocationPhotoResponse;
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
import com.trailmate.adventure.rule.JourneyFootprintCalculator;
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
import java.util.Set;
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
    private final LocationGalleryAssembler galleryAssembler;
    private final AdventureActionLogMapper actionLogMapper;
    private final HikerProfileMapper hikerProfileMapper;
    private final AdventureEventService eventService;

    /**
     * 创建旅程视图装配器。
     *
     * @param sceneMapper        场景 Mapper
     * @param locationMapper     地点 Mapper
     * @param linkMapper         地点连接 Mapper
     * @param galleryAssembler   地点相册装配器
     * @param actionLogMapper    行动日志 Mapper
     * @param hikerProfileMapper 徒步者档案 Mapper
     * @param eventService       事件与任务只读服务
     */
    public AdventureViewAssembler(AdventureSceneMapper sceneMapper,
                                  AdventureLocationMapper locationMapper,
                                  AdventureLocationLinkMapper linkMapper,
                                  LocationGalleryAssembler galleryAssembler,
                                  AdventureActionLogMapper actionLogMapper,
                                  HikerProfileMapper hikerProfileMapper,
                                  AdventureEventService eventService) {
        this.sceneMapper = sceneMapper;
        this.locationMapper = locationMapper;
        this.linkMapper = linkMapper;
        this.galleryAssembler = galleryAssembler;
        this.actionLogMapper = actionLogMapper;
        this.hikerProfileMapper = hikerProfileMapper;
        this.eventService = eventService;
    }

    /**
     * 组装完整旅程视图；非 ACTIVE 状态不返回可用行动。
     *
     * <p>本方法只读取持久化数据。可用行动由当前地点连接、库存和已探索日志动态计算，
     * 并补齐任务、NPC、最近事件和最近日志，确保前端不需要复制游戏规则。</p>
     *
     * @param instance 旅程实例
     * @param state    对应的玩家状态
     * @return 完整 API 旅程视图
     */
    public AdventureViewResponse assemble(AdventureInstance instance, AdventurePlayerState state) {
        AdventureScene scene = sceneMapper.selectById(instance.getSceneId());
        AdventureLocation current = locationMapper.selectById(instance.getCurrentLocationId());
        List<AdventureLocation> sceneLocations = loadSceneLocations(instance.getSceneId());
        Map<Long, AdventureLocation> locationById = sceneLocations.stream()
                .collect(Collectors.toMap(AdventureLocation::getId, Function.identity(), (first, second) -> first));
        Map<Long, List<LocationPhotoResponse>> photosByLocation =
                galleryAssembler.loadByLocation(sceneLocations);
        AdventureStatus status = AdventureStatus.fromCode(instance.getStatus());
        List<AvailableActionResponse> actions = status != null && status.canAct()
                ? buildActions(instance, state, current, locationById)
                : List.of();
        List<AdventureLogResponse> latestLogs = loadLatestLogs(instance, locationById);
        List<JourneyRouteNodeResponse> routeNodes = buildRouteNodes(
                instance, sceneLocations, photosByLocation);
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
                current == null
                        ? null
                        : SceneLocationResponse.from(
                                current, photosByLocation.getOrDefault(current.getId(), List.of())),
                PlayerStateResponse.from(state),
                actions,
                latestLogs,
                routeNodes,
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
     *
     * @param sceneId 场景主键
     * @param events  已触发事件列表
     * @return 带地点名称的事件视图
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
     *
     * @param instance 已校验归属的旅程实例
     * @param page     已修正的页码
     * @param pageSize 已限制的页大小
     * @return 行动日志分页结果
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

    /**
     * 根据当前地点、玩家库存和体能生成服务端权威的可用行动列表。
     *
     * <p>移动选项只包含启用地点之间的启用连接；饮水/进食仅在库存大于零时出现；
     * 探索只对本次旅程尚未探索的当前地点开放。</p>
     */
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

    /**
     * 判断指定地点在本次旅程中是否已有探索记录。
     */
    private boolean explored(Long instanceId, Long locationId) {
        return actionLogMapper.selectCount(new LambdaQueryWrapper<AdventureActionLog>()
                .eq(AdventureActionLog::getInstanceId, instanceId)
                .eq(AdventureActionLog::getActionType, "EXPLORE")
                .eq(AdventureActionLog::getFromLocationId, locationId)) > 0;
    }

    /**
     * 统计本次旅程探索过的不同地点数量，用于任务进度计算。
     */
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

    /**
     * 批量把事件 DTO 映射为带地点名称的旅程视图。
     */
    private List<JourneyEventResponse> toEventViews(List<TriggeredEventResponse> events,
                                                    Map<Long, AdventureLocation> locationById) {
        if (events == null || events.isEmpty()) {
            return List.of();
        }
        return events.stream()
                .map(event -> JourneyEventResponse.from(event, locationName(event.locationId(), locationById)))
                .toList();
    }

    /**
     * 读取旅程最近固定数量的行动日志，避免主视图随历史记录无限增长。
     */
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

    /**
     * 按地点顺序构建路线节点。到达状态来自实例起点与全部行动日志，探索状态仅来自 EXPLORE 日志。
     */
    private List<JourneyRouteNodeResponse> buildRouteNodes(
            AdventureInstance instance,
            List<AdventureLocation> locations,
            Map<Long, List<LocationPhotoResponse>> photosByLocation) {
        List<AdventureActionLog> logs = actionLogMapper.selectList(new LambdaQueryWrapper<AdventureActionLog>()
                .eq(AdventureActionLog::getInstanceId, instance.getId())
                .orderByAsc(AdventureActionLog::getId));
        Long startLocationId = locations.stream()
                .filter(location -> Boolean.TRUE.equals(location.getIsStart()))
                .map(AdventureLocation::getId)
                .findFirst()
                .orElse(null);
        Set<Long> visitedIds = JourneyFootprintCalculator.visitedLocationIds(startLocationId, logs);
        Set<Long> exploredIds = JourneyFootprintCalculator.exploredLocationIds(logs);
        return locations.stream()
                .filter(location -> Integer.valueOf(1).equals(location.getStatus()))
                .map(location -> new JourneyRouteNodeResponse(
                        SceneLocationResponse.from(
                                location, photosByLocation.getOrDefault(location.getId(), List.of())),
                        visitedIds.contains(location.getId()),
                        Objects.equals(instance.getCurrentLocationId(), location.getId()),
                        exploredIds.contains(location.getId())))
                .toList();
    }


    /**
     * 将行动日志实体转换为带出发地/目的地名称的 API DTO。
     */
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

    /**
     * 安全查询地点名称；空地点或已删除地点返回 {@code null}。
     */
    private String locationName(Long locationId, Map<Long, AdventureLocation> locationById) {
        if (locationId == null) {
            return null;
        }
        AdventureLocation location = locationById.get(locationId);
        return location == null ? null : location.getName();
    }

    /**
     * 根据旅程状态和当前地点生成展示叙事，终态叙事始终包含安全返程提示。
     */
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

    /**
     * 为可能缺失的终点地点提供安全兜底名称。
     */
    private String safeName(AdventureLocation location) {
        return location == null ? "终点" : location.getName();
    }

    /**
     * 加载场景全部地点，并用于一次性构建地点名称映射。
     */
    private List<AdventureLocation> loadSceneLocations(Long sceneId) {
        return locationMapper.selectList(new LambdaQueryWrapper<AdventureLocation>()
                .eq(AdventureLocation::getSceneId, sceneId)
                .orderByAsc(AdventureLocation::getSortOrder));
    }

    /**
     * 读取用户体能枚举；档案缺失或历史脏值统一回退为中等体能。
     */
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
