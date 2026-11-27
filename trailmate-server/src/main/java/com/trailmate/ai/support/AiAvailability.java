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

    public AiAvailability(@Value("${spring.ai.openai.api-key:}") String apiKey,
                          @Value("${spring.ai.openai.chat.options.model:}") String model) {
        this.apiKey = apiKey;
        this.model = model;
    }

    public boolean isAvailable() {
        return apiKey != null && !apiKey.isBlank() && !INACTIVE_KEY.equals(apiKey.trim());
    }

    public String modelName() {
        if (!isAvailable()) {
            return "inactive";
        }
        return model == null || model.isBlank() ? "unknown" : model;
    }
}
