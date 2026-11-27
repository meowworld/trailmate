package com.trailmate.ai.support;

import java.util.List;

/**
 * AI 只读上下文快照：由服务端从档案、装备与旅程视图加载，禁止包含令牌与其他用户数据。
 */
public record AiContext(
        String profileSummary,
        String gearSummary,
        boolean hasAdventure,
        Long instanceId,
        String sceneName,
        String locationName,
        String status,
        Integer energy,
        Integer maxEnergy,
        Integer timeRemainingMin,
        Integer waterUnits,
        Integer foodUnits,
        List<String> missionLines,
        List<String> actionLines,
        List<String> logLines
) {

    /**
     * 拼接为提示词文本；只包含最小必要信息。
     *
     * @return 可直接追加到 User Prompt 的脱敏上下文文本
     */
    public String toPromptText() {
        StringBuilder builder = new StringBuilder();
        builder.append("【档案】").append(profileSummary).append('\n');
        builder.append("【装备】").append(gearSummary).append('\n');
        if (!hasAdventure) {
            builder.append("【旅程】尚未开始旅程。");
            return builder.toString();
        }
        builder.append("【旅程】场景 ").append(sceneName)
                .append(" · 当前 ").append(locationName)
                .append(" · 状态 ").append(status)
                .append(" · 体力 ").append(energy).append('/').append(maxEnergy)
                .append(" · 剩余时间 ").append(timeRemainingMin).append(" 分钟")
                .append(" · 饮水 ").append(waterUnits)
                .append(" · 食物 ").append(foodUnits)
                .append('\n');
        appendLines(builder, "【任务】", missionLines);
        appendLines(builder, "【可行动】", actionLines);
        appendLines(builder, "【最近行动】", logLines);
        return builder.toString().trim();
    }

    /**
     * 仅在有内容时追加分组文本，减少空标题和无意义 Token。
     *
     * @param builder Prompt 文本构建器
     * @param title   分组标题
     * @param lines   分组内容
     */
    private void appendLines(StringBuilder builder, String title, List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        builder.append(title).append(String.join("；", lines)).append('\n');
    }
}
