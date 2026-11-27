package com.trailmate.adventure.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 行动日志，对应表 adventure_action_log；只追加，(instance_id, request_id) 唯一。
 */
@TableName("adventure_action_log")
public class AdventureActionLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long instanceId;
    private String requestId;
    private String actionType;
    private Long fromLocationId;
    private Long toLocationId;
    private Integer energyDelta;
    private Integer timeDelta;
    private Integer waterDelta;
    private Integer foodDelta;
    private Integer stateVersionBefore;
    private Integer stateVersionAfter;
    private String resultSummary;
    private LocalDateTime createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getInstanceId() {
        return instanceId;
    }

    public void setInstanceId(Long instanceId) {
        this.instanceId = instanceId;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public Long getFromLocationId() {
        return fromLocationId;
    }

    public void setFromLocationId(Long fromLocationId) {
        this.fromLocationId = fromLocationId;
    }

    public Long getToLocationId() {
        return toLocationId;
    }

    public void setToLocationId(Long toLocationId) {
        this.toLocationId = toLocationId;
    }

    public Integer getEnergyDelta() {
        return energyDelta;
    }

    public void setEnergyDelta(Integer energyDelta) {
        this.energyDelta = energyDelta;
    }

    public Integer getTimeDelta() {
        return timeDelta;
    }

    public void setTimeDelta(Integer timeDelta) {
        this.timeDelta = timeDelta;
    }

    public Integer getWaterDelta() {
        return waterDelta;
    }

    public void setWaterDelta(Integer waterDelta) {
        this.waterDelta = waterDelta;
    }

    public Integer getFoodDelta() {
        return foodDelta;
    }

    public void setFoodDelta(Integer foodDelta) {
        this.foodDelta = foodDelta;
    }

    public Integer getStateVersionBefore() {
        return stateVersionBefore;
    }

    public void setStateVersionBefore(Integer stateVersionBefore) {
        this.stateVersionBefore = stateVersionBefore;
    }

    public Integer getStateVersionAfter() {
        return stateVersionAfter;
    }

    public void setStateVersionAfter(Integer stateVersionAfter) {
        this.stateVersionAfter = stateVersionAfter;
    }

    public String getResultSummary() {
        return resultSummary;
    }

    public void setResultSummary(String resultSummary) {
        this.resultSummary = resultSummary;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
