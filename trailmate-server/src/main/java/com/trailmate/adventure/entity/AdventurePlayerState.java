package com.trailmate.adventure.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 玩家游戏状态，对应表 adventure_player_state；一个旅程一行。
 */
@TableName("adventure_player_state")
public class AdventurePlayerState {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long instanceId;
    private Integer energy;
    private Integer maxEnergy;
    private Integer timeRemainingMin;
    private Integer waterUnits;
    private Integer foodUnits;
    private Integer version;
    private LocalDateTime updateTime;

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

    public Integer getEnergy() {
        return energy;
    }

    public void setEnergy(Integer energy) {
        this.energy = energy;
    }

    public Integer getMaxEnergy() {
        return maxEnergy;
    }

    public void setMaxEnergy(Integer maxEnergy) {
        this.maxEnergy = maxEnergy;
    }

    public Integer getTimeRemainingMin() {
        return timeRemainingMin;
    }

    public void setTimeRemainingMin(Integer timeRemainingMin) {
        this.timeRemainingMin = timeRemainingMin;
    }

    public Integer getWaterUnits() {
        return waterUnits;
    }

    public void setWaterUnits(Integer waterUnits) {
        this.waterUnits = waterUnits;
    }

    public Integer getFoodUnits() {
        return foodUnits;
    }

    public void setFoodUnits(Integer foodUnits) {
        this.foodUnits = foodUnits;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
