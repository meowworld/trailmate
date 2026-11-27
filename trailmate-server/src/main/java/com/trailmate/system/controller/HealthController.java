package com.trailmate.system.controller;

import com.trailmate.common.api.Result;
import com.trailmate.system.dto.HealthStatusResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.OffsetDateTime;

/**
 * 健康检查接口：验证应用与数据库连通性。
 */
@RestController
@RequestMapping("/api/system")
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    private final DataSource dataSource;

    /**
     * 创建健康检查控制器。
     *
     * @param dataSource 应用数据源，用于执行轻量连接有效性检查
     */
    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * 健康检查（公开）：返回应用状态与数据库连通性。
     * 数据库不可用时 database 为 DOWN，接口本身仍返回 code=0。
     *
     * @return 应用、数据库状态及服务器当前时间
     */
    @GetMapping("/health")
    public Result<HealthStatusResponse> health() {
        boolean databaseUp = false;
        try (Connection connection = dataSource.getConnection()) {
            databaseUp = connection.isValid(2);
        } catch (Exception ex) {
            log.warn("健康检查：数据库连接不可用，原因：{}", ex.getMessage());
        }
        return Result.success(new HealthStatusResponse(
                "UP",
                "trailmate",
                databaseUp ? "UP" : "DOWN",
                OffsetDateTime.now().toString()
        ));
    }
}
