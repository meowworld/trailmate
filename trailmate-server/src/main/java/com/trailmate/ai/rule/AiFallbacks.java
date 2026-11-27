package com.trailmate.ai.rule;

/**
 * AI 降级与安全兜底文案：固定、保守，不依赖模型输出。
 */
public final class AiFallbacks {

    public static final String SAFETY_TIP =
            "本体验为游戏化模拟，AI 内容不构成真实户外建议；真实出行请核验官方信息并量力而行。";

    public static final String SERVICE_UNAVAILABLE =
            "AI 能力暂未开放（未配置模型），核心旅程功能不受影响。";

    public static final String LEADER_UNAVAILABLE =
            "AI 领队当前不可用（未配置模型或服务异常）。你仍可查看旅程状态并正常行动。"
                    + "涉及真实户外风险，请以景区公告、现场管理和专业判断为准。";

    public static final String GEAR_UNAVAILABLE =
            "AI 装备建议当前不可用，以下为规则生成的检查结果。";

    public static final String JOURNEY_UNAVAILABLE =
            "AI 旅程解读当前不可用，以下为规则生成的旅程摘要。";

    public static final String VALIDATION_FALLBACK =
            "AI 输出未通过校验，已切换为安全提示。请以页面中的规则结算与安全说明为准。";

    /**
     * 固定文案常量类禁止实例化。
     */
    private AiFallbacks() {
    }
}
