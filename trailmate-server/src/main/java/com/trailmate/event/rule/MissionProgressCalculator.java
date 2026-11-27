package com.trailmate.event.rule;

/**
 * 主线任务进度计算：纯函数，便于单元测试与复用。
 * 首版支持 REACH_END（抵达终点）与 EXPLORE_COUNT（探索地点数）两种目标。
 */
public final class MissionProgressCalculator {

    public static final String REACH_END = "REACH_END";
    public static final String EXPLORE_COUNT = "EXPLORE_COUNT";

    private MissionProgressCalculator() {
    }

    /**
     * 目标值缺失或非正数时按 1 处理，避免出现必然完成或除零语义。
     */
    public static int targetOf(Integer objectiveValue) {
        return objectiveValue == null || objectiveValue <= 0 ? 1 : objectiveValue;
    }

    /**
     * 计算当前进度，结果不超过目标值；未知目标类型返回 0。
     */
    public static int progress(String objectiveType, int target, int exploredCount, boolean reachedEnd) {
        int safeTarget = target <= 0 ? 1 : target;
        if (REACH_END.equals(objectiveType)) {
            return reachedEnd ? safeTarget : 0;
        }
        if (EXPLORE_COUNT.equals(objectiveType)) {
            return Math.max(0, Math.min(safeTarget, exploredCount));
        }
        return 0;
    }

    /**
     * 进度达到目标即视为完成。
     */
    public static boolean completed(String objectiveType, int target, int exploredCount, boolean reachedEnd) {
        int safeTarget = target <= 0 ? 1 : target;
        return progress(objectiveType, safeTarget, exploredCount, reachedEnd) >= safeTarget;
    }
}
