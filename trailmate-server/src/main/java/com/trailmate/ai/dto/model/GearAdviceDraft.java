package com.trailmate.ai.dto.model;

import java.util.List;

/**
 * 模型结构化输出草稿：装备建议。落地前必须经过白名单校验。
 */
public class GearAdviceDraft {

    private String summary;
    private List<GearAdviceItemDraft> items;
    private String safetyTip;

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public List<GearAdviceItemDraft> getItems() {
        return items;
    }

    public void setItems(List<GearAdviceItemDraft> items) {
        this.items = items;
    }

    public String getSafetyTip() {
        return safetyTip;
    }

    public void setSafetyTip(String safetyTip) {
        this.safetyTip = safetyTip;
    }
}
