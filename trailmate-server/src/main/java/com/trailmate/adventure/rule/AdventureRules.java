package com.trailmate.adventure.rule;

import com.trailmate.hiker.enums.AdventureStyle;
import com.trailmate.hiker.enums.FitnessLevel;

/**
 * 冒险规则基线：所有数值集中在此，服务端结算，前端只负责展示。
 */
public final class AdventureRules {

    public static final int MAX_ENERGY = 100;
    public static final int INITIAL_WATER_UNITS = 2;
    public static final int INITIAL_FOOD_UNITS = 2;
    public static final int BASE_TIME_BUDGET_MIN = 480;
    public static final int RELAXED_TIME_BONUS_MIN = 60;
    public static final int CHALLENGING_TIME_PENALTY_MIN = 60;

    public static final int REST_TIME_COST_MIN = 20;
    public static final int REST_ENERGY_GAIN = 15;
    public static final int DRINK_TIME_COST_MIN = 2;
    public static final int DRINK_ENERGY_GAIN = 8;
    public static final int EAT_TIME_COST_MIN = 15;
    public static final int EAT_ENERGY_GAIN = 15;
    public static final int EXPLORE_TIME_COST_MIN = 15;
    public static final int EXPLORE_ENERGY_COST = 10;
    public static final int OBSERVE_TIME_COST_MIN = 5;
    public static final int OBSERVE_ENERGY_COST = 2;

    public static final String SAFETY_TIP =
            "本体验为游戏化模拟，体力、时间、海拔与路况均为虚拟设定，不代表实时信息；"
                    + "真实户外请遵循景区管理要求、关注天气并量力而行。";

    /**
     * 规则常量类禁止实例化。
     */
    private AdventureRules() {
    }

    /**
     * 按冒险风格计算初始时间预算：轻松 +60，挑战 -60，均衡不变。
     *
     * @param style 用户选择的冒险风格；未知值由调用方回退为均衡
     * @return 初始剩余时间（分钟）
     */
    public static int initialTimeRemaining(AdventureStyle style) {
        if (style == AdventureStyle.RELAXED) {
            return BASE_TIME_BUDGET_MIN + RELAXED_TIME_BONUS_MIN;
        }
        if (style == AdventureStyle.CHALLENGING) {
            return BASE_TIME_BUDGET_MIN - CHALLENGING_TIME_PENALTY_MIN;
        }
        return BASE_TIME_BUDGET_MIN;
    }

    /**
     * 按体能修正移动体力消耗：LOW ×1.2，HIGH ×0.85，四舍五入且至少消耗 1 点。
     *
     * @param baseEnergyCost 路线配置的基础体力消耗
     * @param fitness        用户体能；{@code null} 按中等处理
     * @return 修正后的整数体力消耗
     */
    public static int moveEnergyCost(int baseEnergyCost, FitnessLevel fitness) {
        FitnessLevel effective = fitness == null ? FitnessLevel.MEDIUM : fitness;
        double factor = switch (effective) {
            case LOW -> 1.2;
            case MEDIUM -> 1.0;
            case HIGH -> 0.85;
        };
        return Math.max(1, (int) Math.round(baseEnergyCost * factor));
    }

    /**
     * 将体力限制在 0 到最大体力之间。
     *
     * @param energy 结算后的体力
     * @return 合法体力值
     */
    public static int clampEnergy(int energy) {
        return Math.max(0, Math.min(MAX_ENERGY, energy));
    }

    /**
     * 将剩余时间限制为非负数。
     *
     * @param time 结算后的剩余分钟
     * @return 合法剩余时间
     */
    public static int clampTime(int time) {
        return Math.max(0, time);
    }
}
