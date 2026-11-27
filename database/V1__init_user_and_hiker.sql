-- =============================================================
-- TrailMate V1：用户与徒步者档案
-- 执行方式（手动）：
--   mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V1__init_user_and_hiker.sql"
-- 注意：已执行脚本不可直接修改，结构变更请新增 V2、V3 脚本。
-- =============================================================

CREATE DATABASE IF NOT EXISTS trailmate
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE trailmate;

CREATE TABLE IF NOT EXISTS sys_user (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    username        VARCHAR(50)     NOT NULL COMMENT '用户名',
    password_hash   VARCHAR(100)    NOT NULL COMMENT 'BCrypt 密码哈希',
    nickname        VARCHAR(50)              DEFAULT NULL COMMENT '昵称',
    avatar          VARCHAR(255)             DEFAULT NULL COMMENT '头像地址',
    email           VARCHAR(100)             DEFAULT NULL COMMENT '邮箱',
    phone           VARCHAR(20)              DEFAULT NULL COMMENT '手机号',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1 正常，0 禁用',
    last_login_time DATETIME                 DEFAULT NULL COMMENT '最后登录时间',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_username (username),
    KEY idx_sys_user_email (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户账户';

CREATE TABLE IF NOT EXISTS hiker_profile (
    id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id           BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    experience_level  VARCHAR(20)     NOT NULL DEFAULT 'BEGINNER' COMMENT '户外经验等级',
    fitness_level     VARCHAR(20)     NOT NULL DEFAULT 'MEDIUM' COMMENT '体能自评',
    adventure_style   VARCHAR(20)              DEFAULT NULL COMMENT '冒险风格',
    personality       VARCHAR(50)              DEFAULT NULL COMMENT '性格标签',
    preferences       JSON                     DEFAULT NULL COMMENT '偏好配置',
    profile_completed TINYINT(1)     NOT NULL DEFAULT 0 COMMENT '档案是否完成',
    create_time       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_hiker_profile_user_id (user_id),
    CONSTRAINT fk_hiker_profile_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '徒步者档案';

CREATE TABLE IF NOT EXISTS sys_login_log (
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id        BIGINT UNSIGNED          DEFAULT NULL COMMENT '用户 ID，登录失败且用户不存在时为空',
    username       VARCHAR(50)     NOT NULL COMMENT '登录用户名',
    login_ip       VARCHAR(64)              DEFAULT NULL COMMENT '登录 IP',
    login_status   TINYINT         NOT NULL COMMENT '登录结果：1 成功，0 失败',
    failure_reason VARCHAR(255)             DEFAULT NULL COMMENT '失败原因',
    create_time    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_sys_login_log_user_id (user_id),
    KEY idx_sys_login_log_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '登录日志';
