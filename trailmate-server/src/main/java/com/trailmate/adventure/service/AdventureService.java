package com.trailmate.adventure.service;

import com.trailmate.adventure.dto.request.AdventureActionRequest;
import com.trailmate.adventure.dto.request.CreateAdventureRequest;
import com.trailmate.adventure.dto.request.EndAdventureRequest;
import com.trailmate.adventure.dto.response.ActionExecutionResponse;
import com.trailmate.adventure.dto.response.AdventureLogPageResponse;
import com.trailmate.adventure.dto.response.AdventureViewResponse;
import com.trailmate.adventure.dto.response.JourneySummaryResponse;

/**
 * 旅程生命周期与行动结算服务；所有状态变更校验归属与状态机。
 */
public interface AdventureService {

    /**
     * 校验建档状态和必需装备，创建或返回同场景活动旅程。
     *
     * @param userId  当前登录用户主键
     * @param request 场景编码与幂等标识
     * @return 活动旅程视图
     */
    AdventureViewResponse create(Long userId, CreateAdventureRequest request);

    /**
     * 查询用户最近一个 ACTIVE 或 PAUSED 旅程。
     *
     * @param userId 当前登录用户主键
     * @return 活动旅程；不存在时返回 {@code null}
     */
    AdventureViewResponse getActive(Long userId);

    /**
     * 查询归属于当前用户的指定旅程。
     *
     * @param userId     当前登录用户主键
     * @param instanceId 旅程实例主键
     * @return 旅程视图
     */
    AdventureViewResponse getById(Long userId, Long instanceId);

    /**
     * 在事务中校验状态、版本与行动规则，结算状态并写行动日志。
     *
     * @param userId     当前登录用户主键
     * @param instanceId 旅程实例主键
     * @param request    行动请求
     * @return 结算摘要与更新后的旅程
     */
    ActionExecutionResponse act(Long userId, Long instanceId, AdventureActionRequest request);

    /**
     * 分页查询旅程行动日志。
     *
     * @param userId     当前登录用户主键
     * @param instanceId 旅程实例主键
     * @param page       页码
     * @param pageSize   页大小
     * @return 日志分页结果
     */
    AdventureLogPageResponse getLogs(Long userId, Long instanceId, int page, int pageSize);

    /**
     * 将 ACTIVE 旅程切换为 PAUSED。
     *
     * @param userId     当前登录用户主键
     * @param instanceId 旅程实例主键
     * @return 暂停后的旅程
     */
    AdventureViewResponse pause(Long userId, Long instanceId);

    /**
     * 将 PAUSED 旅程切换回 ACTIVE。
     *
     * @param userId     当前登录用户主键
     * @param instanceId 旅程实例主键
     * @return 继续后的旅程
     */
    AdventureViewResponse resume(Long userId, Long instanceId);

    /**
     * 主动安全结束未终结的旅程并释放活动占位。
     *
     * @param userId     当前登录用户主键
     * @param instanceId 旅程实例主键
     * @param request    可选结束原因
     * @return 结束后的旅程
     */
    AdventureViewResponse end(Long userId, Long instanceId, EndAdventureRequest request);

    /**
     * 从持久化实例、玩家状态、日志和事件生成旅程总结。
     *
     * @param userId     当前登录用户主键
     * @param instanceId 旅程实例主键
     * @return 旅程总结
     */
    JourneySummaryResponse getSummary(Long userId, Long instanceId);
}
