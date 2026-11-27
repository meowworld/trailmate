package com.trailmate.adventure.rule;

/**
 * 旅程状态机：ACTIVE 可行动；PAUSED 可继续或结束；COMPLETED/ABORTED 为终态。
 */
public enum AdventureStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    ABORTED;

    public boolean canAct() {
        return this == ACTIVE;
    }

    public boolean canPause() {
        return this == ACTIVE;
    }

    public boolean canResume() {
        return this == PAUSED;
    }

    public boolean canEnd() {
        return this == ACTIVE || this == PAUSED;
    }

    public boolean isFinished() {
        return this == COMPLETED || this == ABORTED;
    }

    /**
     * 安全解析数据库状态值；无法识别时返回 null，由调用方按非法状态处理。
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
