package com.trailmate.ai.rule;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * AI 输出校验：文本长度、装备编码白名单与要点数量限制。
 * 模型输出只作为展示内容，校验后才会进入响应。
 */
public final class AiOutputValidator {

    private AiOutputValidator() {
    }

    /**
     * 清理文本：空白返回兜底；超长按上限截断。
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
