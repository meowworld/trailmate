package com.trailmate.ai.service;

import com.trailmate.ai.rule.AiCallStatus;
import com.trailmate.ai.rule.AiCapability;

/**
 * AI 调用日志服务：记录脱敏元数据，失败不影响主流程。
 */
public interface AiCallLogService {

    /**
     * 追加一次 AI 调用元数据，不保存 Prompt 或 Completion 原文。
     *
     * @param userId           当前登录用户主键
     * @param instanceId       关联旅程主键，可为 {@code null}
     * @param capability       调用的 AI 能力
     * @param model            实际配置的模型名
     * @param durationMs       调用耗时
     * @param promptChars      Prompt 字符数
     * @param replyChars       回复字符数
     * @param promptTokens     Prompt Token 数
     * @param completionTokens Completion Token 数
     * @param status           调用状态
     * @param errorSummary     脱敏错误摘要
     */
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
