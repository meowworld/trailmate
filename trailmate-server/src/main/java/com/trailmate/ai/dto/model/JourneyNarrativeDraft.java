package com.trailmate.ai.dto.model;

import java.util.List;

/**
 * 模型结构化输出草稿：旅程解读。落地前必须经过长度与数量校验。
 */
public class JourneyNarrativeDraft {

    private String summary;
    private List<String> highlights;
    private String safetyTip;

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public List<String> getHighlights() {
        return highlights;
    }

    public void setHighlights(List<String> highlights) {
        this.highlights = highlights;
    }

    public String getSafetyTip() {
        return safetyTip;
    }

    public void setSafetyTip(String safetyTip) {
        this.safetyTip = safetyTip;
    }
}
