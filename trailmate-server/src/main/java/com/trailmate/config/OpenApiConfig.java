package com.trailmate.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 文档基础信息。
 */
@Configuration
public class OpenApiConfig {

    /**
     * 构建 Swagger UI 使用的 OpenAPI 元信息。
     *
     * @return TrailMate API 文档定义
     */
    @Bean
    public OpenAPI trailMateOpenApi() {
        return new OpenAPI().info(new Info()
                .title("TrailMate API")
                .version("v0.1.0")
                .description("山野同行 TrailMate 后端 API"));
    }
}
