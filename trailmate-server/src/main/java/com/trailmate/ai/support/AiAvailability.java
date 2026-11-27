package com.trailmate.ai.support;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * AI 可用性判断：未配置真实 API Key（空或占位值）时视为不可用，全部能力降级。
 */
@Component
public class AiAvailability {

    static final String INACTIVE_KEY = "trailmate-ai-inactive";

    private final String apiKey;
    private final String model;

    /**
     * 从 Spring AI 配置读取密钥可用性与生效模型名。
     *
     * @param apiKey OpenAI-compatible API Key
     * @param model  配置的 Chat 模型名
     */
    public AiAvailability(@Value("${spring.ai.openai.api-key:}") String apiKey,
                          @Value("${spring.ai.openai.chat.options.model:}") String model) {
        this.apiKey = apiKey;
        this.model = model;
    }

    /**
     * 判断是否配置了可用于真实调用的 API Key。
     *
     * <p>空值和占位值均视为不可用，使应用可在无模型环境下完整启动并降级。</p>
     *
     * @return 真实 Key 已配置时返回 {@code true}
     */
    public boolean isAvailable() {
        return apiKey != null && !apiKey.isBlank() && !INACTIVE_KEY.equals(apiKey.trim());
    }

    /**
     * 返回对外展示的模型名；不可用或模型缺失时使用稳定占位值。
     *
     * @return 模型名或 {@code inactive}/{@code unknown}
     */
    public String modelName() {
        if (!isAvailable()) {
            return "inactive";
        }
        return model == null || model.isBlank() ? "unknown" : model;
    }
}
