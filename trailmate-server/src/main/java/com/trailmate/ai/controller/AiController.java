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
import com.trailmate.ai.service.AiLeaderStreamService;
import com.trailmate.ai.support.AiAvailability;
import com.trailmate.common.api.Result;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Arrays;

/**
 * AI 接口（需登录）：状态查询、领队问答、装备建议与旅程解读。
 * AI 只读旅程上下文且不改变状态；未配置模型时返回降级结果而非报错。
 */
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiLeaderService aiLeaderService;
    private final AiLeaderStreamService aiLeaderStreamService;
    private final AiAvailability aiAvailability;

    /**
     * 创建 AI 接口控制器。
     *
     * @param aiLeaderService       AI 能力编排服务
     * @param aiLeaderStreamService AI 领队 SSE 流式服务
     * @param aiAvailability        模型可用性判断
     */
    public AiController(AiLeaderService aiLeaderService,
                        AiLeaderStreamService aiLeaderStreamService,
                        AiAvailability aiAvailability) {
        this.aiLeaderService = aiLeaderService;
        this.aiLeaderStreamService = aiLeaderStreamService;
        this.aiAvailability = aiAvailability;
    }

    /**
     * AI 状态（需登录）：available=false 时前端展示降级提示，三个能力仍可安全调用。
     *
     * @return 当前模型可用性、生效模型名和受支持能力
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
     *
     * @param request 用户单轮问题
     * @return 领队回复、安全提示及是否降级
     */
    @PostMapping("/leader/chat")
    public Result<LeaderChatResponse> leaderChat(@Valid @RequestBody LeaderChatRequest request) {
        return Result.success(aiLeaderService.leaderChat(StpUtil.getLoginIdAsLong(), request));
    }

    /**
     * AI 领队流式问答（需登录）：以 SSE 输出 meta/tool/delta/done 事件。
     *
     * <p>身份由 SaToken 获取后传给服务端工具上下文；问题为空或超长时由服务在
     * 已建立的流内返回固定降级说明，不调用模型，也不修改任何游戏状态。</p>
     *
     * @param request 用户单轮问题（可为空，由服务统一拒绝）
     * @return SSE 发射器
     */
    @PostMapping(value = "/leader/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter leaderStream(@RequestBody(required = false) LeaderChatRequest request) {
        return aiLeaderStreamService.streamLeaderChat(StpUtil.getLoginIdAsLong(), request);
    }

    /**
     * 装备建议（需登录）：结合档案与清单生成建议，装备编码经字典白名单校验。
     *
     * @return 装备建议；模型不可用时返回规则建议
     */
    @PostMapping("/gear/advice")
    public Result<GearAdviceResponse> gearAdvice() {
        return Result.success(aiLeaderService.gearAdvice(StpUtil.getLoginIdAsLong()));
    }

    /**
     * 旅程解读（需登录）：仅限本人旅程实例，依据已发生的行动生成解读。
     *
     * @param request 目标旅程实例主键
     * @return 旅程叙事摘要、要点及是否降级
     */
    @PostMapping("/journey/summary")
    public Result<JourneyNarrativeResponse> journeySummary(@Valid @RequestBody JourneyNarrativeRequest request) {
        return Result.success(aiLeaderService.journeyNarrative(StpUtil.getLoginIdAsLong(), request.instanceId()));
    }
}
