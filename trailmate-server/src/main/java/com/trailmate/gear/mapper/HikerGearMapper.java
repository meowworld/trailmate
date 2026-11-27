package com.trailmate.gear.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.trailmate.gear.entity.HikerGear;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

public interface HikerGearMapper extends BaseMapper<HikerGear> {

    /**
     * 幂等写入准备状态：首次创建行，之后仅更新 prepared；唯一索引兜底并发。
     */
    @Insert("""
            INSERT INTO hiker_gear (user_id, gear_item_id, prepared)
            VALUES (#{userId}, #{gearItemId}, #{prepared}) AS new
            ON DUPLICATE KEY UPDATE prepared = new.prepared
            """)
    int upsertPrepared(@Param("userId") Long userId,
                       @Param("gearItemId") Long gearItemId,
                       @Param("prepared") boolean prepared);
}
