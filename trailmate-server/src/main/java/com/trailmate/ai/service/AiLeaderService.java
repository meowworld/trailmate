package com.trailmate.ai.service;

import com.trailmate.ai.dto.request.LeaderChatRequest;
import com.trailmate.ai.dto.response.GearAdviceResponse;
import com.trailmate.ai.dto.response.JourneyNarrativeResponse;
import com.trailmate.ai.dto.response.LeaderChatResponse;

/**
 * AI 领队能力：单轮问答、装备建议与旅程解读；未配置模型时全部降级。
 */
public interface AiLeaderService {

    /**
     * 基于当前活动旅程和用户档案完成一轮领队问答。
     *
     * @param userId  当前登录用户主键
     * @param request 用户问题
     * @return 经过长度校验的回复或固定安全降级文案
     */
    LeaderChatResponse leaderChat(Long userId, LeaderChatRequest request);

    /**
     * 根据用户档案和装备清单生成装备建议。
     *
     * @param userId 当前登录用户主键
     * @return 模型建议或规则生成的降级建议
     */
    GearAdviceResponse gearAdvice(Long userId);

    /**
     * 根据指定旅程的只读存档生成旅程解读。
     *
     * @param userId     当前登录用户主键
     * @param instanceId 旅程实例主键
     * @return 模型解读或规则摘要降级文案
     */
    JourneyNarrativeResponse journeyNarrative(Long userId, Long instanceId);
}
