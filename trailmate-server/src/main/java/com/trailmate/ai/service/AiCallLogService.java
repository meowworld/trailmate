package com.trailmate.ai.service;

import com.trailmate.ai.rule.AiCallStatus;
import com.trailmate.ai.rule.AiCapability;

/**
 * AI 调用日志服务：记录脱敏元数据，失败不影响主流程。
 */
public interface AiCallLogService {

    void record(Long userId,
                Long instanceId,
                AiCapability capability,
                String model,
                int durationMs,
                Integer promptChars,
                Integer replyChars,
                Integer promptTokens,
                Integer completionTokens,
                AiCallStatus status,
                String errorSummary);
}
