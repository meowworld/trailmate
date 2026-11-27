package com.trailmate.ai.rule;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * AI 输出校验：文本长度、装备编码白名单与要点数量限制。
 * 模型输出只作为展示内容，校验后才会进入响应。
 */
public final class AiOutputValidator {

    /**
     * 校验工具类禁止实例化。
     */
    private AiOutputValidator() {
    }

    /**
     * 清理文本：空白返回兜底；超长按上限截断。
     *
     * @param text      模型文本
     * @param maxLength 最大保留字符数
     * @param fallback  空输出时的兜底值
     * @return 清理后的文本或兜底值
     */
    public static String sanitizeText(String text, int maxLength, String fallback) {
        if (text == null) {
            return fallback;
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return fallback;
        }
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
    }

    /**
     * 仅保留存在于装备字典中的编码，去重并限制数量；模型发明的编码直接剔除。
     *
     * @param codes      模型返回的装备编码
     * @param validCodes 服务端装备字典白名单
     * @param maxCount   最大保留数量
     * @return 按模型顺序去重后的合法编码
     */
    public static List<String> filterGearCodes(List<String> codes, Set<String> validCodes, int maxCount) {
        if (codes == null || codes.isEmpty() || validCodes == null || validCodes.isEmpty() || maxCount <= 0) {
            return List.of();
        }
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String code : codes) {
            if (code == null) {
                continue;
            }
            String trimmed = code.trim();
            if (validCodes.contains(trimmed)) {
                result.add(trimmed);
                if (result.size() >= maxCount) {
                    break;
                }
            }
        }
        return List.copyOf(result);
    }

    /**
     * 清理要点列表：逐条截断、去掉空白项，并限制数量。
     *
     * @param highlights 模型返回的要点
     * @param maxCount   最大条数
     * @param maxLength  单条最大字符数
     * @return 清理后的要点列表
     */
    public static List<String> sanitizeHighlights(List<String> highlights, int maxCount, int maxLength) {
        if (highlights == null || highlights.isEmpty() || maxCount <= 0) {
            return List.of();
        }
        return highlights.stream()
                .filter(item -> item != null && !item.isBlank())
                .map(String::trim)
                .map(item -> item.length() <= maxLength ? item : item.substring(0, maxLength))
                .limit(maxCount)
                .toList();
    }
}
