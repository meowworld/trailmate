package com.trailmate.ai.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.trailmate.ai.dto.request.JourneyNarrativeRequest;
import com.trailmate.ai.dto.request.LeaderChatRequest;
import com.trailmate.ai.dto.response.AiStatusResponse;
import com.trailmate.ai.dto.response.GearAdviceResponse;
import com.trailmate.ai.dto.response.JourneyNarrativeResponse;
import com.trailmate.ai.dto.response.LeaderChatResponse;
import com.trailmate.ai.rule.AiCapability;
import com.trailmate.ai.rule.AiFallbacks;
import com.trailmate.ai.service.AiLeaderService;
import com.trailmate.ai.support.AiAvailability;
import com.trailmate.common.api.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

/**
 * AI 接口（需登录）：状态查询、领队问答、装备建议与旅程解读。
 * AI 只读旅程上下文且不改变状态；未配置模型时返回降级结果而非报错。
 */
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiLeaderService aiLeaderService;
    private final AiAvailability aiAvailability;

    public AiController(AiLeaderService aiLeaderService, AiAvailability aiAvailability) {
        this.aiLeaderService = aiLeaderService;
        this.aiAvailability = aiAvailability;
    }

    /**
     * AI 状态（需登录）：available=false 时前端展示降级提示，三个能力仍可安全调用。
     */
    @GetMapping("/status")
    public Result<AiStatusResponse> status() {
        boolean available = aiAvailability.isAvailable();
        return Result.success(new AiStatusResponse(
                available,
                aiAvailability.modelName(),
                Arrays.stream(AiCapability.values()).map(Enum::name).toList(),
                available ? null : AiFallbacks.SERVICE_UNAVAILABLE
        ));
    }

    /**
     * AI 领队单轮问答（需登录）：基于只读上下文回答，越权或真实风险请求会被拒绝。
     */
    @PostMapping("/leader/chat")
    public Result<LeaderChatResponse> leaderChat(@Valid @RequestBody LeaderChatRequest request) {
        return Result.success(aiLeaderService.leaderChat(StpUtil.getLoginIdAsLong(), request));
    }

    /**
     * 装备建议（需登录）：结合档案与清单生成建议，装备编码经字典白名单校验。
     */
    @PostMapping("/gear/advice")
    public Result<GearAdviceResponse> gearAdvice() {
        return Result.success(aiLeaderService.gearAdvice(StpUtil.getLoginIdAsLong()));
    }

    /**
     * 旅程解读（需登录）：仅限本人旅程实例，依据已发生的行动生成解读。
     */
    @PostMapping("/journey/summary")
    public Result<JourneyNarrativeResponse> journeySummary(@Valid @RequestBody JourneyNarrativeRequest request) {
        return Result.success(aiLeaderService.journeyNarrative(StpUtil.getLoginIdAsLong(), request.instanceId()));
    }
}
