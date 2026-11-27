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

    AdventureViewResponse create(Long userId, CreateAdventureRequest request);

    AdventureViewResponse getActive(Long userId);

    AdventureViewResponse getById(Long userId, Long instanceId);

    ActionExecutionResponse act(Long userId, Long instanceId, AdventureActionRequest request);

    AdventureLogPageResponse getLogs(Long userId, Long instanceId, int page, int pageSize);

    AdventureViewResponse pause(Long userId, Long instanceId);

    AdventureViewResponse resume(Long userId, Long instanceId);

    AdventureViewResponse end(Long userId, Long instanceId, EndAdventureRequest request);

    JourneySummaryResponse getSummary(Long userId, Long instanceId);
}
