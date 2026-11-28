package com.trailmate.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * TrailMate AI 运行参数：超时与上下文日志条数，均由服务端配置。
 */
@Component
@ConfigurationProperties(prefix = "trailmate.ai")
public class AiProperties {

    private int timeoutSeconds = 15;
    private int streamTimeoutSeconds = 60;
    private int maxContextLogs = 5;

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    /**
     * 流式对话的总时长上限，防止客户端长时间占用连接。
     *
     * @return 总超时秒数
     */
    public int getStreamTimeoutSeconds() {
        return streamTimeoutSeconds;
    }

    public void setStreamTimeoutSeconds(int streamTimeoutSeconds) {
        this.streamTimeoutSeconds = streamTimeoutSeconds;
    }

    public int getMaxContextLogs() {
        return maxContextLogs;
    }

    public void setMaxContextLogs(int maxContextLogs) {
        this.maxContextLogs = maxContextLogs;
    }
}
