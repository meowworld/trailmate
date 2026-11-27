package com.trailmate;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * TrailMate 应用启动类。
 */
@SpringBootApplication
@MapperScan({
        "com.trailmate.system.mapper",
        "com.trailmate.hiker.mapper",
        "com.trailmate.gear.mapper",
        "com.trailmate.adventure.mapper",
        "com.trailmate.event.mapper",
        "com.trailmate.ai.mapper"
})
public class TrailMateApplication {

    /**
     * 启动 TrailMate 单服务 Spring Boot 应用。
     *
     * @param args Spring Boot 命令行参数
     */
    public static void main(String[] args) {
        SpringApplication.run(TrailMateApplication.class, args);
    }
}
