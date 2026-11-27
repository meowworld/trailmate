package com.trailmate.adventure.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.trailmate.adventure.dto.request.AdventureActionRequest;
import com.trailmate.adventure.dto.request.CreateAdventureRequest;
import com.trailmate.adventure.dto.request.EndAdventureRequest;
import com.trailmate.adventure.dto.response.ActionExecutionResponse;
import com.trailmate.adventure.dto.response.AdventureLogPageResponse;
import com.trailmate.adventure.dto.response.AdventureViewResponse;
import com.trailmate.adventure.dto.response.JourneyEventResponse;
import com.trailmate.adventure.dto.response.JourneyStatsResponse;
import com.trailmate.adventure.dto.response.JourneySummaryResponse;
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
import com.trailmate.adventure.mapper.AdventureInstanceMapper;
import com.trailmate.adventure.mapper.AdventureLocationLinkMapper;
import com.trailmate.adventure.mapper.AdventureLocationMapper;
import com.trailmate.adventure.mapper.AdventurePlayerStateMapper;
import com.trailmate.adventure.mapper.AdventureSceneMapper;
import com.trailmate.adventure.rule.AdventureActionType;
import com.trailmate.adventure.rule.AdventureRules;
import com.trailmate.adventure.rule.AdventureStatus;
import com.trailmate.adventure.rule.JourneyFootprintCalculator;
import com.trailmate.adventure.service.AdventureService;
import com.trailmate.adventure.service.support.AdventureViewAssembler;
import com.trailmate.adventure.service.support.LocationGalleryAssembler;
import com.trailmate.common.api.ErrorCodes;
import com.trailmate.common.exception.BizException;
import com.trailmate.event.dto.response.MissionProgressResponse;
import com.trailmate.event.dto.response.TriggeredEventResponse;
import com.trailmate.event.service.AdventureEventService;
import com.trailmate.gear.dto.response.GearChecklistResponse;
import com.trailmate.gear.service.GearService;
import com.trailmate.hiker.dto.response.HikerProfileResponse;
import com.trailmate.hiker.enums.AdventureStyle;
import com.trailmate.hiker.enums.FitnessLevel;
import com.trailmate.hiker.service.HikerProfileService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 旅程服务实现：行动结算、状态机与并发控制均以 Java 为唯一权威。
 */
@Service
public class AdventureServiceImpl implements AdventureService {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_PAUSED = "PAUSED";
    private static final int MAX_SUMMARY_LENGTH = 500;

    private final AdventureSceneMapper sceneMapper;
    private final AdventureLocationMapper locationMapper;
    private final AdventureLocationLinkMapper linkMapper;
    private final AdventureInstanceMapper instanceMapper;
    private final AdventurePlayerStateMapper playerStateMapper;
    private final AdventureActionLogMapper actionLogMapper;
    private final HikerProfileService hikerProfileService;
    private final GearService gearService;
    private final AdventureViewAssembler assembler;
    private final LocationGalleryAssembler galleryAssembler;
    private final AdventureEventService eventService;

    /**
     * 创建旅程业务实现并注入状态、事件和视图装配依赖。
     *
     * @param sceneMapper         场景 Mapper
     * @param locationMapper      地点 Mapper
     * @param linkMapper          地点连接 Mapper
     * @param instanceMapper      旅程实例 Mapper
     * @param playerStateMapper   玩家状态 Mapper
     * @param actionLogMapper     行动日志 Mapper
     * @param hikerProfileService 徒步者档案服务
     * @param gearService         装备清单服务
     * @param assembler           旅程视图装配器
     * @param galleryAssembler    地点相册装配器
     * @param eventService        任务、事件与 NPC 服务
     */
    public AdventureServiceImpl(AdventureSceneMapper sceneMapper,
                                AdventureLocationMapper locationMapper,
                                AdventureLocationLinkMapper linkMapper,
                                AdventureInstanceMapper instanceMapper,
                                AdventurePlayerStateMapper playerStateMapper,
                                AdventureActionLogMapper actionLogMapper,
                                HikerProfileService hikerProfileService,
                                GearService gearService,
                                AdventureViewAssembler assembler,
                                LocationGalleryAssembler galleryAssembler,
                                AdventureEventService eventService) {
        this.sceneMapper = sceneMapper;
        this.locationMapper = locationMapper;
        this.linkMapper = linkMapper;
        this.instanceMapper = instanceMapper;
        this.playerStateMapper = playerStateMapper;
        this.actionLogMapper = actionLogMapper;
        this.hikerProfileService = hikerProfileService;
        this.gearService = gearService;
        this.assembler = assembler;
        this.galleryAssembler = galleryAssembler;
        this.eventService = eventService;
    }

    /**
     * 创建旅程实例并初始化服务端权威玩家状态。
     *
     * <p>创建前校验场景、档案和必需装备。{@code active_token} 唯一索引解决并发重复开始：
     * 若同一用户并发请求同一场景，只保留一个活动实例，其余请求返回已创建实例。</p>
     */
    @Override
    @Transactional
    public AdventureViewResponse create(Long userId, CreateAdventureRequest request) {
        AdventureScene scene = sceneMapper.selectOne(new LambdaQueryWrapper<AdventureScene>()
                .eq(AdventureScene::getCode, request.sceneCode())
                .eq(AdventureScene::getStatus, 1));
        if (scene == null) {
            throw new BizException(ErrorCodes.NOT_FOUND, "场景不存在或未开放");
        }
        String token = activeToken(userId, scene.getId());
        AdventureInstance existing = findByActiveToken(token);
        if (existing != null) {
            return assemble(existing);
        }
        HikerProfileResponse profile = hikerProfileService.getByUserId(userId);
        if (profile == null || !Boolean.TRUE.equals(profile.profileCompleted())) {
            throw new BizException(ErrorCodes.CONFLICT, "请先完成徒步者档案再开始旅程");
        }
        GearChecklistResponse checklist = gearService.getChecklist(userId);
        if (!checklist.summary().ready()) {
            throw new BizException(ErrorCodes.CONFLICT,
                    "行前装备未备齐：" + String.join("、", checklist.summary().requiredMissing()));
        }
        AdventureLocation start = locationMapper.selectOne(new LambdaQueryWrapper<AdventureLocation>()
                .eq(AdventureLocation::getSceneId, scene.getId())
                .eq(AdventureLocation::getIsStart, true)
                .eq(AdventureLocation::getStatus, 1)
                .last("LIMIT 1"));
        if (start == null) {
            throw new BizException(ErrorCodes.CONFLICT, "场景缺少起点配置，暂时无法开始旅程");
        }

        AdventureInstance instance = new AdventureInstance();
        instance.setUserId(userId);
        instance.setSceneId(scene.getId());
        instance.setStatus(STATUS_ACTIVE);
        instance.setCurrentLocationId(start.getId());
        instance.setActiveToken(token);
        instance.setStartedAt(LocalDateTime.now());
        instance.setVersion(0);
        try {
            instanceMapper.insert(instance);
        } catch (DuplicateKeyException ex) {
            // 并发开始：唯一索引兜底，锁定读获取已提交的活动实例。
            AdventureInstance concurrent = instanceMapper.selectOne(new LambdaQueryWrapper<AdventureInstance>()
                    .eq(AdventureInstance::getActiveToken, token)
                    .last("FOR UPDATE"));
            if (concurrent != null) {
                return assemble(concurrent);
            }
            throw ex;
        }

        AdventurePlayerState state = new AdventurePlayerState();
        state.setInstanceId(instance.getId());
        state.setEnergy(AdventureRules.MAX_ENERGY);
        state.setMaxEnergy(AdventureRules.MAX_ENERGY);
        state.setTimeRemainingMin(AdventureRules.initialTimeRemaining(resolveStyle(profile)));
        state.setWaterUnits(AdventureRules.INITIAL_WATER_UNITS);
        state.setFoodUnits(AdventureRules.INITIAL_FOOD_UNITS);
        state.setVersion(0);
        playerStateMapper.insert(state);
        return assembler.assemble(instance, state);
    }

    /**
     * 查询用户最近的 ACTIVE/PAUSED 旅程，作为前端恢复入口。
     */
    @Override
    public AdventureViewResponse getActive(Long userId) {
        AdventureInstance instance = instanceMapper.selectOne(new LambdaQueryWrapper<AdventureInstance>()
                .eq(AdventureInstance::getUserId, userId)
                .in(AdventureInstance::getStatus, STATUS_ACTIVE, STATUS_PAUSED)
                .orderByDesc(AdventureInstance::getId)
                .last("LIMIT 1"));
        return instance == null ? null : assemble(instance);
    }

    /**
     * 校验旅程归属后组装详情，不向当前用户暴露他人的资源是否存在。
     */
    @Override
    public AdventureViewResponse getById(Long userId, Long instanceId) {
        return assemble(requireOwned(userId, instanceId));
    }

    /**
     * 执行一次确定性行动并在同一事务内持久化全部结果。
     *
     * <p>处理顺序：请求幂等检查、状态机、客户端期望版本、行动前置条件、数值结算、
     * 实例乐观锁更新、玩家状态更新、事件触发、行动日志写入。任何一步失败都会回滚事务。
     * 模型不参与该流程，客户端提交的最终体力、时间或物资值也不会被采用。</p>
     */
    @Override
    @Transactional
    public ActionExecutionResponse act(Long userId, Long instanceId, AdventureActionRequest request) {
        AdventureInstance instance = requireOwned(userId, instanceId);
        AdventureActionLog existingLog = actionLogMapper.selectOne(new LambdaQueryWrapper<AdventureActionLog>()
                .eq(AdventureActionLog::getInstanceId, instanceId)
                .eq(AdventureActionLog::getRequestId, request.requestId()));
        if (existingLog != null) {
            return new ActionExecutionResponse(assemble(instance), existingLog.getResultSummary());
        }
        AdventureStatus status = AdventureStatus.fromCode(instance.getStatus());
        if (status == null || !status.canAct()) {
            throw new BizException(ErrorCodes.CONFLICT, "当前旅程不可行动，请继续或重新开始旅程");
        }
        if (!Objects.equals(request.expectedVersion(), instance.getVersion())) {
            throw new BizException(ErrorCodes.CONFLICT, "旅程状态已更新，请刷新后重试");
        }
        AdventurePlayerState state = requireState(instanceId);
        AdventureLocation current = locationMapper.selectById(instance.getCurrentLocationId());
        if (current == null) {
            throw new BizException(ErrorCodes.INTERNAL_ERROR, "旅程地点数据缺失");
        }
        HikerProfileResponse profile = hikerProfileService.getByUserId(userId);

        Long fromLocationId = current.getId();
        Long toLocationId = null;
        AdventureStatus nextStatus = AdventureStatus.ACTIVE;
        String endReason = null;
        int energyDelta = 0;
        int timeDelta = 0;
        int waterDelta = 0;
        int foodDelta = 0;
        String summary = "";

        switch (request.actionType()) {
            case MOVE -> {
                if (request.targetLocationId() == null) {
                    throw new BizException(ErrorCodes.CONFLICT, "MOVE 行动缺少目的地");
                }
                AdventureLocationLink link = linkMapper.selectOne(new LambdaQueryWrapper<AdventureLocationLink>()
                        .eq(AdventureLocationLink::getFromLocationId, fromLocationId)
                        .eq(AdventureLocationLink::getToLocationId, request.targetLocationId())
                        .eq(AdventureLocationLink::getStatus, 1));
                if (link == null) {
                    throw new BizException(ErrorCodes.CONFLICT, "当前地点无法前往该目的地");
                }
                AdventureLocation target = locationMapper.selectById(request.targetLocationId());
                if (target == null || !Integer.valueOf(1).equals(target.getStatus())) {
                    throw new BizException(ErrorCodes.CONFLICT, "目的地暂不可达");
                }
                int cost = AdventureRules.moveEnergyCost(link.getEnergyCost(), resolveFitness(profile));
                energyDelta = -cost;
                timeDelta = -link.getDurationMin();
                toLocationId = target.getId();
                summary = "你从「" + current.getName() + "」行进至「" + target.getName()
                        + "」，耗时 " + link.getDurationMin() + " 分钟，体力 -" + cost + "。";
                if (Boolean.TRUE.equals(target.getIsEnd())) {
                    nextStatus = AdventureStatus.COMPLETED;
                    endReason = "reached_end";
                    summary += " 你已抵达旅程终点，旅程完成。";
                }
            }
            case REST -> {
                energyDelta = AdventureRules.REST_ENERGY_GAIN;
                timeDelta = -AdventureRules.REST_TIME_COST_MIN;
                summary = "你在「" + current.getName() + "」原地休息，体力恢复 "
                        + AdventureRules.REST_ENERGY_GAIN + "，时间 -" + AdventureRules.REST_TIME_COST_MIN + " 分钟。";
            }
            case DRINK -> {
                if (state.getWaterUnits() <= 0) {
                    throw new BizException(ErrorCodes.CONFLICT, "饮水已用完，请考虑安全结束旅程");
                }
                waterDelta = -1;
                energyDelta = AdventureRules.DRINK_ENERGY_GAIN;
                timeDelta = -AdventureRules.DRINK_TIME_COST_MIN;
                summary = "你喝了一份水，体力恢复 " + AdventureRules.DRINK_ENERGY_GAIN
                        + "，时间 -" + AdventureRules.DRINK_TIME_COST_MIN + " 分钟。";
            }
            case EAT -> {
                if (state.getFoodUnits() <= 0) {
                    throw new BizException(ErrorCodes.CONFLICT, "食物已用完，请考虑安全结束旅程");
                }
                foodDelta = -1;
                energyDelta = AdventureRules.EAT_ENERGY_GAIN;
                timeDelta = -AdventureRules.EAT_TIME_COST_MIN;
                summary = "你补充了一份食物，体力恢复 " + AdventureRules.EAT_ENERGY_GAIN
                        + "，时间 -" + AdventureRules.EAT_TIME_COST_MIN + " 分钟。";
            }
            case EXPLORE -> {
                if (explored(instanceId, fromLocationId)) {
                    throw new BizException(ErrorCodes.CONFLICT, "此处已经探索过，可以继续赶路");
                }
                energyDelta = -AdventureRules.EXPLORE_ENERGY_COST;
                timeDelta = -AdventureRules.EXPLORE_TIME_COST_MIN;
                summary = "你探索了「" + current.getName() + "」周边，记录下新的见闻：时间 -"
                        + AdventureRules.EXPLORE_TIME_COST_MIN + " 分钟，体力 -"
                        + AdventureRules.EXPLORE_ENERGY_COST + "。";
            }
            case OBSERVE -> {
                energyDelta = -AdventureRules.OBSERVE_ENERGY_COST;
                timeDelta = -AdventureRules.OBSERVE_TIME_COST_MIN;
                String description = current.getDescription() == null || current.getDescription().isBlank()
                        ? "四周安静下来，你留意着脚下的路。"
                        : current.getDescription();
                summary = "你停下脚步观察「" + current.getName() + "」：" + truncate(description, 400);
            }
        }

        int newEnergy = AdventureRules.clampEnergy(state.getEnergy() + energyDelta);
        int newTime = AdventureRules.clampTime(state.getTimeRemainingMin() + timeDelta);
        int newWater = Math.max(0, state.getWaterUnits() + waterDelta);
        int newFood = Math.max(0, state.getFoodUnits() + foodDelta);
        if (nextStatus == AdventureStatus.ACTIVE && (newEnergy == 0 || newTime == 0)) {
            nextStatus = AdventureStatus.ABORTED;
            endReason = newEnergy == 0 ? "energy_exhausted" : "time_exhausted";
            summary += " 体力或时间已耗尽，旅程自动安全结束；请以现实安全为先。";
        }

        int beforeVersion = instance.getVersion();
        int afterVersion = beforeVersion + 1;
        LocalDateTime now = LocalDateTime.now();
        LambdaUpdateWrapper<AdventureInstance> instanceUpdate = new LambdaUpdateWrapper<AdventureInstance>()
                .eq(AdventureInstance::getId, instanceId)
                .eq(AdventureInstance::getUserId, userId)
                .eq(AdventureInstance::getStatus, STATUS_ACTIVE)
                .eq(AdventureInstance::getVersion, beforeVersion)
                .set(AdventureInstance::getCurrentLocationId, toLocationId == null ? fromLocationId : toLocationId)
                .set(AdventureInstance::getStatus, nextStatus.name())
                .set(AdventureInstance::getVersion, afterVersion);
        if (nextStatus.isFinished()) {
            instanceUpdate
                    .set(AdventureInstance::getEndedAt, now)
                    .set(AdventureInstance::getEndReason, endReason)
                    .set(AdventureInstance::getActiveToken, null);
        }
        int updated = instanceMapper.update(null, instanceUpdate);
        if (updated == 0) {
            throw new BizException(ErrorCodes.CONFLICT, "旅程状态已更新，请刷新后重试");
        }

        playerStateMapper.update(null, new LambdaUpdateWrapper<AdventurePlayerState>()
                .eq(AdventurePlayerState::getInstanceId, instanceId)
                .set(AdventurePlayerState::getEnergy, newEnergy)
                .set(AdventurePlayerState::getTimeRemainingMin, newTime)
                .set(AdventurePlayerState::getWaterUnits, newWater)
                .set(AdventurePlayerState::getFoodUnits, newFood)
                .set(AdventurePlayerState::getVersion, state.getVersion() + 1));

        List<TriggeredEventResponse> triggeredEvents = triggerEvents(
                instance, request.actionType(), fromLocationId, toLocationId);
        if (!triggeredEvents.isEmpty()) {
            summary += " " + triggeredEvents.stream()
                    .map(event -> "触发见闻「" + event.title() + "」。")
                    .collect(Collectors.joining(" "));
        }

        String logSummary = truncate(summary, MAX_SUMMARY_LENGTH);
        AdventureActionLog log = new AdventureActionLog();
        log.setInstanceId(instanceId);
        log.setRequestId(request.requestId());
        log.setActionType(request.actionType().name());
        log.setFromLocationId(fromLocationId);
        log.setToLocationId(toLocationId);
        log.setEnergyDelta(newEnergy - state.getEnergy());
        log.setTimeDelta(newTime - state.getTimeRemainingMin());
        log.setWaterDelta(newWater - state.getWaterUnits());
        log.setFoodDelta(newFood - state.getFoodUnits());
        log.setStateVersionBefore(beforeVersion);
        log.setStateVersionAfter(afterVersion);
        log.setResultSummary(logSummary);
        actionLogMapper.insert(log);

        AdventureInstance refreshed = instanceMapper.selectById(instanceId);
        return new ActionExecutionResponse(
                assembler.assemble(refreshed, requireState(instanceId)),
                logSummary
        );
    }

    /**
     * 修正分页参数后查询当前用户旅程的行动日志。
     */
    @Override
    public AdventureLogPageResponse getLogs(Long userId, Long instanceId, int page, int pageSize) {
        AdventureInstance instance = requireOwned(userId, instanceId);
        int safePage = Math.max(1, page);
        int safeSize = Math.min(50, Math.max(1, pageSize));
        return assembler.pageLogs(instance, safePage, safeSize);
    }

    /**
     * 使用条件更新把 ACTIVE 旅程原子地切换为 PAUSED，避免与同时行动产生竞争。
     */
    @Override
    @Transactional
    public AdventureViewResponse pause(Long userId, Long instanceId) {
        AdventureInstance instance = requireOwned(userId, instanceId);
        AdventureStatus status = AdventureStatus.fromCode(instance.getStatus());
        if (status == null || !status.canPause()) {
            throw new BizException(ErrorCodes.CONFLICT, "仅进行中的旅程可以暂停");
        }
        int updated = instanceMapper.update(null, new LambdaUpdateWrapper<AdventureInstance>()
                .eq(AdventureInstance::getId, instanceId)
                .eq(AdventureInstance::getUserId, userId)
                .eq(AdventureInstance::getStatus, STATUS_ACTIVE)
                .set(AdventureInstance::getStatus, STATUS_PAUSED));
        if (updated == 0) {
            throw new BizException(ErrorCodes.CONFLICT, "旅程状态已变化，请刷新后重试");
        }
        return assemble(instanceMapper.selectById(instanceId));
    }

    /**
     * 使用条件更新把 PAUSED 旅程原子地切换为 ACTIVE。
     */
    @Override
    @Transactional
    public AdventureViewResponse resume(Long userId, Long instanceId) {
        AdventureInstance instance = requireOwned(userId, instanceId);
        AdventureStatus status = AdventureStatus.fromCode(instance.getStatus());
        if (status == null || !status.canResume()) {
            throw new BizException(ErrorCodes.CONFLICT, "仅暂停中的旅程可以继续");
        }
        int updated = instanceMapper.update(null, new LambdaUpdateWrapper<AdventureInstance>()
                .eq(AdventureInstance::getId, instanceId)
                .eq(AdventureInstance::getUserId, userId)
                .eq(AdventureInstance::getStatus, STATUS_PAUSED)
                .set(AdventureInstance::getStatus, STATUS_ACTIVE));
        if (updated == 0) {
            throw new BizException(ErrorCodes.CONFLICT, "旅程状态已变化，请刷新后重试");
        }
        return assemble(instanceMapper.selectById(instanceId));
    }

    /**
     * 主动安全结束 ACTIVE/PAUSED 旅程，记录原因、结束时间并释放活动占位。
     */
    @Override
    @Transactional
    public AdventureViewResponse end(Long userId, Long instanceId, EndAdventureRequest request) {
        AdventureInstance instance = requireOwned(userId, instanceId);
        AdventureStatus status = AdventureStatus.fromCode(instance.getStatus());
        if (status == null || !status.canEnd()) {
            throw new BizException(ErrorCodes.CONFLICT, "旅程已结束，无需重复操作");
        }
        String reason = request == null || request.reason() == null || request.reason().isBlank()
                ? "user_abort"
                : request.reason().trim();
        int updated = instanceMapper.update(null, new LambdaUpdateWrapper<AdventureInstance>()
                .eq(AdventureInstance::getId, instanceId)
                .eq(AdventureInstance::getUserId, userId)
                .in(AdventureInstance::getStatus, STATUS_ACTIVE, STATUS_PAUSED)
                .set(AdventureInstance::getStatus, AdventureStatus.ABORTED.name())
                .set(AdventureInstance::getEndedAt, LocalDateTime.now())
                .set(AdventureInstance::getEndReason, reason)
                .set(AdventureInstance::getActiveToken, null));
        if (updated == 0) {
            throw new BizException(ErrorCodes.CONFLICT, "旅程状态已变化，请刷新后重试");
        }
        return assemble(instanceMapper.selectById(instanceId));
    }

    /**
     * 从存档数据重建旅程总结，不调用模型猜测历史事实。
     *
     * <p>足迹按首次到达顺序去重；任务与事件来自持久化记录；行动统计只依据行动日志。
     * 进行中的旅程允许查看总结，但旅程时长保持为 {@code null}。</p>
     */
    @Override
    public JourneySummaryResponse getSummary(Long userId, Long instanceId) {
        AdventureInstance instance = requireOwned(userId, instanceId);
        AdventurePlayerState state = requireState(instanceId);
        AdventureScene scene = sceneMapper.selectById(instance.getSceneId());
        List<AdventureActionLog> logs = actionLogMapper.selectList(new LambdaQueryWrapper<AdventureActionLog>()
                .eq(AdventureActionLog::getInstanceId, instanceId)
                .orderByAsc(AdventureActionLog::getId));
        List<AdventureLocation> locations = locationMapper.selectList(new LambdaQueryWrapper<AdventureLocation>()
                .eq(AdventureLocation::getSceneId, instance.getSceneId())
                .orderByAsc(AdventureLocation::getSortOrder));
        Map<Long, AdventureLocation> locationById = locations.stream()
                .collect(Collectors.toMap(AdventureLocation::getId, Function.identity(), (first, second) -> first));
        Map<Long, List<LocationPhotoResponse>> photosByLocation = galleryAssembler.loadByLocation(locations);

        Long startLocationId = locations.stream()
                .filter(location -> Boolean.TRUE.equals(location.getIsStart()))
                .map(AdventureLocation::getId)
                .findFirst()
                .orElse(null);
        Set<Long> visitedIds = JourneyFootprintCalculator.visitedLocationIds(startLocationId, logs);
        List<SceneLocationResponse> visitedLocations = visitedIds.stream()
                .map(locationById::get)
                .filter(Objects::nonNull)
                .map(location -> SceneLocationResponse.from(
                        location, photosByLocation.getOrDefault(location.getId(), List.of())))
                .toList();

        int exploredCount = JourneyFootprintCalculator.exploredLocationIds(logs).size();
        boolean reachedEnd = AdventureStatus.COMPLETED.name().equals(instance.getStatus());
        List<MissionProgressResponse> missions = eventService.missionProgress(
                instance.getSceneId(), exploredCount, reachedEnd);
        List<JourneyEventResponse> events = assembler.assembleEvents(
                instance.getSceneId(), eventService.recordedEvents(instanceId));
        AdventureLocation finalLocation = locationById.get(instance.getCurrentLocationId());
        Long durationMinutes = instance.getEndedAt() == null || instance.getStartedAt() == null
                ? null
                : Math.max(0, Duration.between(instance.getStartedAt(), instance.getEndedAt()).toMinutes());
        return new JourneySummaryResponse(
                instanceId,
                instance.getStatus(),
                scene == null ? null : SceneSummaryResponse.from(scene),
                finalLocation == null
                        ? null
                        : SceneLocationResponse.from(
                                finalLocation, photosByLocation.getOrDefault(finalLocation.getId(), List.of())),
                PlayerStateResponse.from(state),
                instance.getStartedAt(),
                instance.getEndedAt(),
                instance.getEndReason(),
                durationMinutes,
                visitedLocations,
                exploredCount,
                missions,
                events,
                buildStats(logs),
                buildEndingNarrative(instance, finalLocation, missions),
                AdventureRules.SAFETY_TIP
        );
    }

    /**
     * 根据行动类型触发一次性事件：探索触发当前地点事件，移动触发目的地到达事件。
     */
    private List<TriggeredEventResponse> triggerEvents(AdventureInstance instance,
                                                       AdventureActionType actionType,
                                                       Long fromLocationId,
                                                       Long toLocationId) {
        if (actionType == AdventureActionType.EXPLORE) {
            return eventService.trigger(instance.getId(), instance.getSceneId(), fromLocationId, "EXPLORE");
        }
        if (actionType == AdventureActionType.MOVE && toLocationId != null) {
            return eventService.trigger(instance.getId(), instance.getSceneId(), toLocationId, "ARRIVE");
        }
        return List.of();
    }

    /**
     * 按行动类型统计旅程日志，未知历史类型只计入总数。
     */
    private JourneyStatsResponse buildStats(List<AdventureActionLog> logs) {
        int move = 0;
        int rest = 0;
        int drink = 0;
        int eat = 0;
        int explore = 0;
        int observe = 0;
        for (AdventureActionLog log : logs) {
            String type = log.getActionType();
            if (type == null) {
                continue;
            }
            switch (type) {
                case "MOVE" -> move++;
                case "REST" -> rest++;
                case "DRINK" -> drink++;
                case "EAT" -> eat++;
                case "EXPLORE" -> explore++;
                case "OBSERVE" -> observe++;
                default -> {
                }
            }
        }
        return new JourneyStatsResponse(logs.size(), move, rest, drink, eat, explore, observe);
    }

    /**
     * 根据完成、主动结束或进行中状态生成不含失败羞辱的总结文案。
     */
    private String buildEndingNarrative(AdventureInstance instance,
                                        AdventureLocation finalLocation,
                                        List<MissionProgressResponse> missions) {
        if (AdventureStatus.COMPLETED.name().equals(instance.getStatus())) {
            String name = finalLocation == null ? "终点" : finalLocation.getName();
            return "你已抵达「" + name + "」。游戏主线在此收束，请确认体力、时间与天气，按原路安全返程。";
        }
        if (AdventureStatus.ABORTED.name().equals(instance.getStatus())) {
            return "旅程已安全结束（" + reasonText(instance.getEndReason()) + "）。本次见闻已保存，随时可以重新出发。";
        }
        if (missions.isEmpty()) {
            return "旅程仍在进行中。";
        }
        long completed = missions.stream().filter(MissionProgressResponse::completed).count();
        return "旅程仍在进行中：" + completed + "/" + missions.size() + " 项目标已完成。";
    }

    /**
     * 将稳定结束原因码转换为用户可读文案。
     */
    private String reasonText(String reason) {
        if (reason == null) {
            return "安全结束";
        }
        return switch (reason) {
            case "reached_end" -> "抵达终点";
            case "energy_exhausted" -> "体力耗尽，自动安全结束";
            case "time_exhausted" -> "时间耗尽，自动安全结束";
            case "user_abort" -> "主动安全结束";
            default -> "安全结束";
        };
    }

    /**
     * 读取旅程并校验归属；不存在和他人旅程统一返回 404，避免资源枚举。
     */
    private AdventureInstance requireOwned(Long userId, Long instanceId) {
        AdventureInstance instance = instanceMapper.selectById(instanceId);
        if (instance == null || !Objects.equals(instance.getUserId(), userId)) {
            throw new BizException(ErrorCodes.NOT_FOUND, "旅程不存在");
        }
        return instance;
    }

    /**
     * 读取旅程唯一的玩家状态；数据缺失视为服务端一致性错误。
     */
    private AdventurePlayerState requireState(Long instanceId) {
        AdventurePlayerState state = playerStateMapper.selectOne(new LambdaQueryWrapper<AdventurePlayerState>()
                .eq(AdventurePlayerState::getInstanceId, instanceId));
        if (state == null) {
            throw new BizException(ErrorCodes.INTERNAL_ERROR, "旅程状态缺失，请稍后重试");
        }
        return state;
    }

    /**
     * 为已校验实例加载状态并委托装配器构建响应。
     */
    private AdventureViewResponse assemble(AdventureInstance instance) {
        return assembler.assemble(instance, requireState(instance.getId()));
    }

    /**
     * 按用户+场景活动令牌查询未结束旅程。
     */
    private AdventureInstance findByActiveToken(String token) {
        return instanceMapper.selectOne(new LambdaQueryWrapper<AdventureInstance>()
                .eq(AdventureInstance::getActiveToken, token)
                .last("LIMIT 1"));
    }

    /**
     * 生成用户与场景维度的活动占位键，由数据库唯一索引保证互斥。
     */
    private String activeToken(Long userId, Long sceneId) {
        return "user:" + userId + ":scene:" + sceneId;
    }

    /**
     * 解析档案冒险风格；缺失或历史脏值回退为 BALANCED。
     */
    private AdventureStyle resolveStyle(HikerProfileResponse profile) {
        if (profile == null || profile.adventureStyle() == null) {
            return AdventureStyle.BALANCED;
        }
        try {
            return AdventureStyle.valueOf(profile.adventureStyle());
        } catch (IllegalArgumentException ex) {
            return AdventureStyle.BALANCED;
        }
    }

    /**
     * 解析档案体能等级；缺失或历史脏值回退为 MEDIUM。
     */
    private FitnessLevel resolveFitness(HikerProfileResponse profile) {
        if (profile == null || profile.fitnessLevel() == null) {
            return FitnessLevel.MEDIUM;
        }
        try {
            return FitnessLevel.valueOf(profile.fitnessLevel());
        } catch (IllegalArgumentException ex) {
            return FitnessLevel.MEDIUM;
        }
    }

    /**
     * 判断当前地点是否已有探索日志，防止重复获得探索收益。
     */
    private boolean explored(Long instanceId, Long locationId) {
        return actionLogMapper.selectCount(new LambdaQueryWrapper<AdventureActionLog>()
                .eq(AdventureActionLog::getInstanceId, instanceId)
                .eq(AdventureActionLog::getActionType, "EXPLORE")
                .eq(AdventureActionLog::getFromLocationId, locationId)) > 0;
    }

    /**
     * 截断进入日志或响应的自由文本，控制单条记录长度。
     */
    private String truncate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength);
    }
}
