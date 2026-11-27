-- =============================================================
-- TrailMate V5：AI 调用日志（Sprint 5）
-- 执行方式（手动，PowerShell）：
--   mysql -uroot -p --default-character-set=utf8mb4 -e "source database/V5__ai_call_log.sql"
-- 注意：已执行脚本不可直接修改，结构或字段变更请新增 V6+ 脚本。
-- 说明：只记录调用元数据与错误摘要，不保存完整对话内容与密钥。
-- =============================================================

USE trailmate;

CREATE TABLE IF NOT EXISTS ai_call_log (
    id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id           BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    instance_id       BIGINT UNSIGNED          DEFAULT NULL COMMENT '关联旅程实例（可空）',
    capability        VARCHAR(30)     NOT NULL COMMENT 'LEADER_CHAT/GEAR_ADVICE/JOURNEY_SUMMARY',
    model             VARCHAR(100)    NOT NULL COMMENT '模型名称（未配置时为 inactive）',
    duration_ms       INT             NOT NULL COMMENT '调用耗时（毫秒）',
    prompt_chars      INT                      DEFAULT NULL COMMENT '输入字符数（不存原文）',
    reply_chars       INT                      DEFAULT NULL COMMENT '输出字符数',
    prompt_tokens     INT                      DEFAULT NULL COMMENT '输入 Token（供应商返回时记录）',
    completion_tokens INT                      DEFAULT NULL COMMENT '输出 Token（供应商返回时记录）',
    status            VARCHAR(20)     NOT NULL COMMENT 'SUCCESS/DEGRADED/FAILED',
    error_summary     VARCHAR(255)             DEFAULT NULL COMMENT '错误摘要（脱敏）',
    create_time       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
    PRIMARY KEY (id),
    KEY idx_ai_call_log_user (user_id, id),
    KEY idx_ai_call_log_capability (capability, create_time),
    CONSTRAINT fk_ai_call_log_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI 调用日志（脱敏元数据）';
