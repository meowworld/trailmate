package com.trailmate.adventure.rule;

/**
 * 旅程状态机：ACTIVE 可行动；PAUSED 可继续或结束；COMPLETED/ABORTED 为终态。
 */
public enum AdventureStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    ABORTED;

    /**
     * 判断当前状态是否允许执行行动。
     *
     * @return 仅 ACTIVE 返回 {@code true}
     */
    public boolean canAct() {
        return this == ACTIVE;
    }

    /**
     * 判断当前状态是否允许暂停。
     *
     * @return 仅 ACTIVE 返回 {@code true}
     */
    public boolean canPause() {
        return this == ACTIVE;
    }

    /**
     * 判断当前状态是否允许继续。
     *
     * @return 仅 PAUSED 返回 {@code true}
     */
    public boolean canResume() {
        return this == PAUSED;
    }

    /**
     * 判断当前状态是否允许主动安全结束。
     *
     * @return ACTIVE 或 PAUSED 返回 {@code true}
     */
    public boolean canEnd() {
        return this == ACTIVE || this == PAUSED;
    }

    /**
     * 判断当前状态是否为不可再迁移的终态。
     *
     * @return COMPLETED 或 ABORTED 返回 {@code true}
     */
    public boolean isFinished() {
        return this == COMPLETED || this == ABORTED;
    }

    /**
     * 安全解析数据库状态值；无法识别时返回 null，由调用方按非法状态处理。
     *
     * @param code 持久化的状态文本
     * @return 匹配枚举；空值或非法值返回 {@code null}
     */
    public static AdventureStatus fromCode(String code) {
        if (code == null) {
            return null;
        }
        try {
            return valueOf(code);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
