package com.trailmate.ai.support;

import com.trailmate.adventure.dto.response.AdventureLogPageResponse;
import com.trailmate.adventure.dto.response.AdventureLogResponse;
import com.trailmate.adventure.dto.response.AdventureViewResponse;
import com.trailmate.adventure.dto.response.AvailableActionResponse;
import com.trailmate.adventure.service.AdventureService;
import com.trailmate.ai.config.AiProperties;
import com.trailmate.event.dto.response.MissionProgressResponse;
import com.trailmate.gear.dto.response.GearChecklistResponse;
import com.trailmate.gear.dto.response.GearChecklistSummary;
import com.trailmate.gear.service.GearService;
import com.trailmate.hiker.dto.response.HikerProfileResponse;
import com.trailmate.hiker.service.HikerProfileService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * AI 上下文加载器：只读调用各业务 Service，不直接访问其他模块 Mapper。
 */
@Component
public class AiContextLoader {

    private final HikerProfileService hikerProfileService;
    private final GearService gearService;
    private final AdventureService adventureService;
    private final AiProperties properties;

    public AiContextLoader(HikerProfileService hikerProfileService,
                           GearService gearService,
                           AdventureService adventureService,
                           AiProperties properties) {
        this.hikerProfileService = hikerProfileService;
        this.gearService = gearService;
        this.adventureService = adventureService;
        this.properties = properties;
    }

    /**
     * 加载上下文：instanceId 为空时取当前活动旅程（可为空）；指定实例时校验归属。
     */
    public AiContext load(Long userId, Long instanceId) {
        HikerProfileResponse profile = hikerProfileService.getByUserId(userId);
        GearChecklistResponse checklist = gearService.getChecklist(userId);
        AdventureViewResponse view = instanceId == null
                ? adventureService.getActive(userId)
                : adventureService.getById(userId, instanceId);

        String profileSummary = profile == null
                ? "档案未完成"
                : "经验 " + profile.experienceLevel()
                        + " / 体能 " + profile.fitnessLevel()
                        + " / 风格 " + profile.adventureStyle();
        String gearSummary = gearSummary(checklist == null ? null : checklist.summary());

        if (view == null) {
            return new AiContext(profileSummary, gearSummary, false, null, null, null, null,
                    null, null, null, null, null, List.of(), List.of(), List.of());
        }

        List<String> missionLines = view.missions() == null ? List.of() : view.missions().stream()
                .map(this::missionLine)
                .toList();
        List<String> actionLines = view.availableActions() == null ? List.of() : view.availableActions().stream()
                .map(AvailableActionResponse::label)
                .filter(Objects::nonNull)
                .toList();
        List<String> logLines = loadRecentLogs(userId, view.instanceId());

        return new AiContext(
                profileSummary,
                gearSummary,
                true,
                view.instanceId(),
                view.scene() == null ? null : view.scene().name(),
                view.currentLocation() == null ? null : view.currentLocation().name(),
                view.status(),
                view.playerState() == null ? null : view.playerState().energy(),
                view.playerState() == null ? null : view.playerState().maxEnergy(),
                view.playerState() == null ? null : view.playerState().timeRemainingMin(),
                view.playerState() == null ? null : view.playerState().waterUnits(),
                view.playerState() == null ? null : view.playerState().foodUnits(),
                missionLines,
                actionLines,
                logLines
        );
    }

    private List<String> loadRecentLogs(Long userId, Long instanceId) {
        int limit = Math.max(1, properties.getMaxContextLogs());
        AdventureLogPageResponse page = adventureService.getLogs(userId, instanceId, 1, limit);
        if (page == null || page.items() == null) {
            return List.of();
        }
        return page.items().stream()
                .map(AdventureLogResponse::summary)
                .filter(Objects::nonNull)
                .filter(summary -> !summary.isBlank())
                .toList();
    }

    private String missionLine(MissionProgressResponse mission) {
        String state = mission.completed() ? "已完成" : "进行中";
        return mission.name() + " " + mission.progress() + "/" + mission.objectiveValue() + "（" + state + "）";
    }

    private String gearSummary(GearChecklistSummary summary) {
        if (summary == null) {
            return "装备清单不可用";
        }
        StringBuilder builder = new StringBuilder();
        builder.append("必需 ").append(summary.requiredPrepared()).append('/').append(summary.requiredTotal())
                .append(" 已准备，ready=").append(summary.ready());
        if (summary.requiredMissing() != null && !summary.requiredMissing().isEmpty()) {
            builder.append("，缺失：").append(String.join("、", summary.requiredMissing()));
        }
        return builder.toString();
    }
}
