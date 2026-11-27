package com.trailmate.ai.rule;

/**
 * AI 调用状态：成功、降级（未配置/超时/校验失败）与失败。
 */
public enum AiCallStatus {

    SUCCESS,
    DEGRADED,
    FAILED
}
