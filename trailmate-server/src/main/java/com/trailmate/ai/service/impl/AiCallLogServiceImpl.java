package com.trailmate.ai.service.impl;

import com.trailmate.ai.entity.AiCallLog;
import com.trailmate.ai.mapper.AiCallLogMapper;
import com.trailmate.ai.rule.AiCallStatus;
import com.trailmate.ai.rule.AiCapability;
import com.trailmate.ai.service.AiCallLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * AI 调用日志实现：只落脱敏元数据，写入失败仅告警。
 */
@Service
public class AiCallLogServiceImpl implements AiCallLogService {

    private static final Logger log = LoggerFactory.getLogger(AiCallLogServiceImpl.class);
    private static final int ERROR_SUMMARY_MAX = 255;

    private final AiCallLogMapper aiCallLogMapper;

    public AiCallLogServiceImpl(AiCallLogMapper aiCallLogMapper) {
        this.aiCallLogMapper = aiCallLogMapper;
    }

    @Override
    public void record(Long userId,
                       Long instanceId,
                       AiCapability capability,
                       String model,
                       int durationMs,
                       Integer promptChars,
                       Integer replyChars,
                       Integer promptTokens,
                       Integer completionTokens,
                       AiCallStatus status,
                       String errorSummary) {
        try {
            AiCallLog entity = new AiCallLog();
            entity.setUserId(userId);
            entity.setInstanceId(instanceId);
            entity.setCapability(capability == null ? null : capability.name());
            entity.setModel(model);
            entity.setDurationMs(Math.max(0, durationMs));
            entity.setPromptChars(promptChars);
            entity.setReplyChars(replyChars);
            entity.setPromptTokens(promptTokens);
            entity.setCompletionTokens(completionTokens);
            entity.setStatus(status == null ? null : status.name());
            entity.setErrorSummary(truncate(errorSummary));
            aiCallLogMapper.insert(entity);
        } catch (Exception e) {
            log.warn("Failed to write ai_call_log: {}", e.getClass().getSimpleName());
        }
    }

    private String truncate(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() <= ERROR_SUMMARY_MAX ? trimmed : trimmed.substring(0, ERROR_SUMMARY_MAX);
    }
}
