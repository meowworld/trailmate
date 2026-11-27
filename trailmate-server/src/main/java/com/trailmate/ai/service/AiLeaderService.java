package com.trailmate.ai.service;

import com.trailmate.ai.dto.request.LeaderChatRequest;
import com.trailmate.ai.dto.response.GearAdviceResponse;
import com.trailmate.ai.dto.response.JourneyNarrativeResponse;
import com.trailmate.ai.dto.response.LeaderChatResponse;

/**
 * AI 领队能力：单轮问答、装备建议与旅程解读；未配置模型时全部降级。
 */
public interface AiLeaderService {

    LeaderChatResponse leaderChat(Long userId, LeaderChatRequest request);

    GearAdviceResponse gearAdvice(Long userId);

    JourneyNarrativeResponse journeyNarrative(Long userId, Long instanceId);
}
