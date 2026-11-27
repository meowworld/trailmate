package com.trailmate.event.service;

import com.trailmate.event.dto.response.MissionProgressResponse;
import com.trailmate.event.dto.response.NpcResponse;
import com.trailmate.event.dto.response.TriggeredEventResponse;

import java.util.List;

/**
 * 任务、事件与 NPC 只读/触发服务；事件记录只追加，同实例同事件最多一次。
 * 仅向 adventure 包提供能力，event 包不反向依赖 adventure。
 */
public interface AdventureEventService {

    /**
     * 触发指定地点的事件：只返回本次新触发的记录，已触发过的直接跳过。
     *
     * @param triggerType ARRIVE 或 EXPLORE
     */
    List<TriggeredEventResponse> trigger(Long instanceId, Long sceneId, Long locationId, String triggerType);

    /**
     * 最近触发的事件（按记录倒序），limit 会被限制在 1-20。
     */
    List<TriggeredEventResponse> latestEvents(Long instanceId, int limit);

    /**
     * 全部触发记录（按记录正序），用于旅程总结。
     */
    List<TriggeredEventResponse> recordedEvents(Long instanceId);

    /**
     * 计算场景内启用任务的进度。
     *
     * @param exploredCount 已探索的不同地点数量
     * @param reachedEnd    是否已抵达终点
     */
    List<MissionProgressResponse> missionProgress(Long sceneId, int exploredCount, boolean reachedEnd);

    /**
     * 指定地点当前展示的 NPC 静态资料。
     */
    List<NpcResponse> npcsAt(Long sceneId, Long locationId);
}
