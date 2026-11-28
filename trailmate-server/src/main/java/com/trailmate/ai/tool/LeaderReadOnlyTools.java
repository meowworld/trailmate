package com.trailmate.ai.tool;

import com.trailmate.adventure.dto.response.AdventureViewResponse;
import com.trailmate.adventure.dto.response.AvailableActionResponse;
import com.trailmate.adventure.dto.response.SceneDetailResponse;
import com.trailmate.adventure.dto.response.SceneLocationResponse;
import com.trailmate.adventure.service.AdventureService;
import com.trailmate.adventure.service.SceneService;
import com.trailmate.ai.dto.tool.AdventureStatusToolResult;
import com.trailmate.ai.dto.tool.AvailableActionsToolResult;
import com.trailmate.ai.dto.tool.GearChecklistToolResult;
import com.trailmate.ai.dto.tool.SceneInformationToolResult;
import com.trailmate.common.api.ErrorCodes;
import com.trailmate.common.exception.BizException;
import com.trailmate.event.dto.response.MissionProgressResponse;
import com.trailmate.gear.dto.response.GearChecklistResponse;
import com.trailmate.gear.dto.response.GearChecklistSummary;
import com.trailmate.gear.service.GearService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * AI 领队只读工具集合。
 *
 * <p>所有工具只调用业务 Service 的查询方法，不持有 Mapper、不写数据库、不执行行动。
 * 登录身份从服务端注入的 {@link ToolContext} 读取，模型无法传入或伪造 userId；
 * 工具内部再次校验登录态、资源归属与参数白名单。工具异常统一转换为安全错误码，
 * 不把堆栈、SQL 或供应商信息返回给模型。</p>
 */
@Component
public class LeaderReadOnlyTools {

    private static final Logger log = LoggerFactory.getLogger(LeaderReadOnlyTools.class);

    public static final String TOOL_STATUS = "getCurrentAdventureStatus";
    public static final String TOOL_ACTIONS = "getAvailableActions";
    public static final String TOOL_GEAR = "getGearChecklist";
    public static final String TOOL_SCENE = "getSceneInformation";

    private static final String LABEL_STATUS = "当前旅程状态";
    private static final String LABEL_ACTIONS = "可执行行动";
    private static final String LABEL_GEAR = "装备清单";
    private static final String LABEL_SCENE = "场景信息";

    /**
     * 场景编码白名单：小写字母开头，仅允许小写字母、数字与下划线，最长 40 位。
     * 用于阻断 SQL、路径、空白与超长输入。
     */
    private static final Pattern SCENE_CODE_PATTERN = Pattern.compile("^[a-z][a-z0-9_]{0,39}$");

    private final AdventureService adventureService;
    private final GearService gearService;
    private final SceneService sceneService;

    /**
     * 创建只读工具集合。
     *
     * @param adventureService 旅程只读查询服务
     * @param gearService      装备清单服务
     * @param sceneService     场景只读查询服务
     */
    public LeaderReadOnlyTools(AdventureService adventureService,
                               GearService gearService,
                               SceneService sceneService) {
        this.adventureService = adventureService;
        this.gearService = gearService;
        this.sceneService = sceneService;
    }

    /**
     * 查询当前登录玩家正在进行的旅程状态。
     *
     * <p>无活动旅程时返回 {@code hasAdventure=false}，不抛异常；
     * 未注入登录身份或查询异常时返回安全错误码，绝不使用客户端传入的身份。</p>
     *
     * @param toolContext 服务端注入的工具上下文
     * @return 只读旅程状态摘要
     */
    @Tool(name = TOOL_STATUS,
            description = "查询当前登录玩家正在进行的旅程状态：场景、地点、体力、时间、饮水、食物和任务进度。"
                    + "只读，不能修改任何游戏状态。没有进行中的旅程时 hasAdventure=false。")
    public AdventureStatusToolResult getCurrentAdventureStatus(ToolContext toolContext) {
        Long userId = userId(toolContext);
        LeaderToolCallRecorder recorder = recorder(toolContext);
        if (userId == null) {
            record(recorder, TOOL_STATUS, LABEL_STATUS, false);
            return AdventureStatusToolResult.unauthorized();
        }
        try {
            AdventureViewResponse view = adventureService.getActive(userId);
            record(recorder, TOOL_STATUS, LABEL_STATUS, true);
            if (view == null) {
                return AdventureStatusToolResult.noAdventure();
            }
            return new AdventureStatusToolResult(
                    true,
                    null,
                    view.instanceId(),
                    view.status(),
                    view.scene() == null ? null : view.scene().name(),
                    view.currentLocation() == null ? null : view.currentLocation().name(),
                    view.playerState() == null ? null : view.playerState().energy(),
                    view.playerState() == null ? null : view.playerState().maxEnergy(),
                    view.playerState() == null ? null : view.playerState().timeRemainingMin(),
                    view.playerState() == null ? null : view.playerState().waterUnits(),
                    view.playerState() == null ? null : view.playerState().foodUnits(),
                    missionLines(view.missions()),
                    view.narrative()
            );
        } catch (RuntimeException e) {
            log.warn("AI tool {} failed: {}", TOOL_STATUS, e.getClass().getSimpleName());
            record(recorder, TOOL_STATUS, LABEL_STATUS, false);
            return AdventureStatusToolResult.queryFailed();
        }
    }

    /**
     * 查询当前旅程允许的下一步行动。
     *
     * <p>行动列表完全由 Java 规则计算；工具只返回候选，不执行行动。</p>
     *
     * @param toolContext 服务端注入的工具上下文
     * @return 候选行动列表
     */
    @Tool(name = TOOL_ACTIONS,
            description = "查询当前登录玩家当前地点允许执行的行动，例如可前往的地点、休息、喝水、进食、探索。"
                    + "只读，返回的是候选行动；真正执行仍需玩家在页面确认。")
    public AvailableActionsToolResult getAvailableActions(ToolContext toolContext) {
        Long userId = userId(toolContext);
        LeaderToolCallRecorder recorder = recorder(toolContext);
        if (userId == null) {
            record(recorder, TOOL_ACTIONS, LABEL_ACTIONS, false);
            return AvailableActionsToolResult.unauthorized();
        }
        try {
            AdventureViewResponse view = adventureService.getActive(userId);
            record(recorder, TOOL_ACTIONS, LABEL_ACTIONS, true);
            if (view == null) {
                return AvailableActionsToolResult.noAdventure();
            }
            List<AvailableActionsToolResult.Action> actions = view.availableActions() == null
                    ? List.of()
                    : view.availableActions().stream()
                            .filter(Objects::nonNull)
                            .map(this::action)
                            .toList();
            return new AvailableActionsToolResult(true, null, view.instanceId(), view.status(), actions);
        } catch (RuntimeException e) {
            log.warn("AI tool {} failed: {}", TOOL_ACTIONS, e.getClass().getSimpleName());
            record(recorder, TOOL_ACTIONS, LABEL_ACTIONS, false);
            return AvailableActionsToolResult.queryFailed();
        }
    }

    /**
     * 查询当前登录用户的装备准备情况。
     *
     * <p>只读取当前用户清单；必需项判断由 Java 规则完成，模型不能修改准备状态。</p>
     *
     * @param toolContext 服务端注入的工具上下文
     * @return 装备准备摘要
     */
    @Tool(name = TOOL_GEAR,
            description = "查询当前登录用户的装备准备清单：必需装备完成度、缺失项与是否可出发。"
                    + "只读，不能修改装备状态。")
    public GearChecklistToolResult getGearChecklist(ToolContext toolContext) {
        Long userId = userId(toolContext);
        LeaderToolCallRecorder recorder = recorder(toolContext);
        if (userId == null) {
            record(recorder, TOOL_GEAR, LABEL_GEAR, false);
            return GearChecklistToolResult.unauthorized();
        }
        try {
            GearChecklistResponse checklist = gearService.getChecklist(userId);
            record(recorder, TOOL_GEAR, LABEL_GEAR, true);
            if (checklist == null || checklist.summary() == null) {
                return GearChecklistToolResult.queryFailed();
            }
            GearChecklistSummary summary = checklist.summary();
            return new GearChecklistToolResult(
                    null,
                    summary.total(),
                    summary.prepared(),
                    summary.requiredTotal(),
                    summary.requiredPrepared(),
                    summary.requiredMissing() == null ? List.of() : List.copyOf(summary.requiredMissing()),
                    summary.ready()
            );
        } catch (RuntimeException e) {
            log.warn("AI tool {} failed: {}", TOOL_GEAR, e.getClass().getSimpleName());
            record(recorder, TOOL_GEAR, LABEL_GEAR, false);
            return GearChecklistToolResult.queryFailed();
        }
    }

    /**
     * 按场景编码查询场景静态介绍与地点列表。
     *
     * <p>编码先经过长度与字符白名单校验，再调用只读场景服务；不存在或未开放统一返回
     * {@code SCENE_NOT_FOUND}，不泄露资源存在性细节。</p>
     *
     * @param sceneCode   场景编码，例如 haizigou
     * @param toolContext 服务端注入的工具上下文
     * @return 场景信息或安全错误码
     */
    @Tool(name = TOOL_SCENE,
            description = "按场景编码查询场景介绍、难度、安全提示和地点列表。"
                    + "sceneCode 只能使用小写字母、数字与下划线，例如 haizigou。")
    public SceneInformationToolResult getSceneInformation(
            @ToolParam(description = "场景编码，小写字母/数字/下划线，例如 haizigou") String sceneCode,
            ToolContext toolContext) {
        Long userId = userId(toolContext);
        LeaderToolCallRecorder recorder = recorder(toolContext);
        if (userId == null) {
            record(recorder, TOOL_SCENE, LABEL_SCENE, false);
            return SceneInformationToolResult.unauthorized();
        }
        String code = sceneCode == null ? null : sceneCode.trim();
        if (code == null || !SCENE_CODE_PATTERN.matcher(code).matches()) {
            record(recorder, TOOL_SCENE, LABEL_SCENE, false);
            return SceneInformationToolResult.invalidCode();
        }
        try {
            SceneDetailResponse detail = sceneService.getScene(code);
            record(recorder, TOOL_SCENE, LABEL_SCENE, true);
            if (detail == null || detail.scene() == null) {
                return SceneInformationToolResult.notFound();
            }
            List<SceneInformationToolResult.Location> locations = detail.locations() == null
                    ? List.of()
                    : detail.locations().stream()
                            .filter(Objects::nonNull)
                            .map(this::location)
                            .toList();
            return new SceneInformationToolResult(
                    true,
                    null,
                    detail.scene().code(),
                    detail.scene().name(),
                    detail.scene().description(),
                    detail.scene().difficulty(),
                    detail.safetyTip(),
                    locations
            );
        } catch (BizException e) {
            record(recorder, TOOL_SCENE, LABEL_SCENE, false);
            if (e.getCode() == ErrorCodes.NOT_FOUND) {
                return SceneInformationToolResult.notFound();
            }
            log.warn("AI tool {} rejected with code {}", TOOL_SCENE, e.getCode());
            return SceneInformationToolResult.queryFailed();
        } catch (RuntimeException e) {
            log.warn("AI tool {} failed: {}", TOOL_SCENE, e.getClass().getSimpleName());
            record(recorder, TOOL_SCENE, LABEL_SCENE, false);
            return SceneInformationToolResult.queryFailed();
        }
    }

    /**
     * 从服务端注入的上下文读取登录用户主键；只接受正数 Long/Number，拒绝字符串。
     */
    private Long userId(ToolContext toolContext) {
        if (toolContext == null || toolContext.getContext() == null) {
            return null;
        }
        Object value = toolContext.getContext().get(LeaderToolContext.USER_ID);
        if (value instanceof Long longValue) {
            return longValue > 0 ? longValue : null;
        }
        if (value instanceof Number number) {
            long longValue = number.longValue();
            return longValue > 0 ? longValue : null;
        }
        return null;
    }

    /**
     * 读取可选的调用记录器；不存在时静默跳过，不影响工具执行。
     */
    private LeaderToolCallRecorder recorder(ToolContext toolContext) {
        if (toolContext == null || toolContext.getContext() == null) {
            return null;
        }
        Object value = toolContext.getContext().get(LeaderToolContext.RECORDER);
        return value instanceof LeaderToolCallRecorder recorder ? recorder : null;
    }

    /**
     * 记录工具调用摘要，不记录返回数据。
     */
    private void record(LeaderToolCallRecorder recorder, String name, String label, boolean ok) {
        if (recorder != null) {
            recorder.record(name, label, ok);
        }
    }

    /**
     * 将任务进度压缩为一行文本，避免把完整 DTO 发送给模型。
     */
    private List<String> missionLines(List<MissionProgressResponse> missions) {
        if (missions == null || missions.isEmpty()) {
            return List.of();
        }
        return missions.stream()
                .filter(Objects::nonNull)
                .map(mission -> mission.name() + " " + mission.progress() + "/" + mission.objectiveValue()
                        + (mission.completed() ? "（已完成）" : "（进行中）"))
                .toList();
    }

    /**
     * 将可用行动转换为精简工具结果，不暴露内部地点主键。
     */
    private AvailableActionsToolResult.Action action(AvailableActionResponse action) {
        return new AvailableActionsToolResult.Action(
                action.type(),
                action.label(),
                action.targetLocationName(),
                action.durationMin(),
                action.energyCost()
        );
    }

    /**
     * 将地点响应转换为精简工具结果，不包含相册路径。
     */
    private SceneInformationToolResult.Location location(SceneLocationResponse location) {
        return new SceneInformationToolResult.Location(
                location.code(),
                location.name(),
                location.description(),
                location.altitudeM(),
                location.start(),
                location.end()
        );
    }
}
