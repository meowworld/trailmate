package com.trailmate.ai.dto.model;

/**
 * 模型结构化输出草稿：装备建议条目。
 */
public class GearAdviceItemDraft {

    private String code;
    private String name;
    private String reason;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
