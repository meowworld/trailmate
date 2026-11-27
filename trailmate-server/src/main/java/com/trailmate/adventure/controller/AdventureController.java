package com.trailmate.adventure.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.trailmate.adventure.dto.request.AdventureActionRequest;
import com.trailmate.adventure.dto.request.CreateAdventureRequest;
import com.trailmate.adventure.dto.request.EndAdventureRequest;
import com.trailmate.adventure.dto.response.ActionExecutionResponse;
import com.trailmate.adventure.dto.response.AdventureLogPageResponse;
import com.trailmate.adventure.dto.response.AdventureViewResponse;
import com.trailmate.adventure.dto.response.JourneySummaryResponse;
import com.trailmate.adventure.service.AdventureService;
import com.trailmate.common.api.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 旅程接口（需登录）：开始、查询、行动结算、日志与暂停/继续/结束。
 * 所有接口都校验旅程归属，非法状态迁移返回业务码 409。
 */
@RestController
@RequestMapping("/api/adventures")
public class AdventureController {

    private final AdventureService adventureService;

    public AdventureController(AdventureService adventureService) {
        this.adventureService = adventureService;
    }

    /**
     * 开始旅程（需登录）：校验档案与必需装备后创建实例。
     * 同一用户同一场景已有 ACTIVE/PAUSED 实例时直接返回该实例（幂等）。
     */
    @PostMapping
    public Result<AdventureViewResponse> create(@Valid @RequestBody CreateAdventureRequest request) {
        return Result.success(adventureService.create(StpUtil.getLoginIdAsLong(), request));
    }

    /**
     * 当前活动旅程（需登录）：无进行中或暂停中的旅程时 data 为 null。
     */
    @GetMapping("/active")
    public Result<AdventureViewResponse> active() {
        return Result.success(adventureService.getActive(StpUtil.getLoginIdAsLong()));
    }

    /**
     * 指定旅程视图（需登录）：仅允许查看自己的旅程，否则返回业务码 404。
     */
    @GetMapping("/{id}")
    public Result<AdventureViewResponse> detail(@PathVariable Long id) {
        return Result.success(adventureService.getById(StpUtil.getLoginIdAsLong(), id));
    }

    /**
     * 执行行动（需登录）：校验 expectedVersion 与状态机，同一事务内写日志并更新状态。
     * 重复 requestId 返回首次结果不重复结算；版本冲突返回业务码 409。
     */
    @PostMapping("/{id}/actions")
    public Result<ActionExecutionResponse> act(@PathVariable Long id,
                                               @Valid @RequestBody AdventureActionRequest request) {
        return Result.success(adventureService.act(StpUtil.getLoginIdAsLong(), id, request));
    }

    /**
     * 行动日志（需登录）：按时间倒序分页，pageSize 上限 50。
     */
    @GetMapping("/{id}/logs")
    public Result<AdventureLogPageResponse> logs(@PathVariable Long id,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(adventureService.getLogs(StpUtil.getLoginIdAsLong(), id, page, pageSize));
    }

    /**
     * 暂停旅程（需登录）：ACTIVE → PAUSED，非法迁移返回业务码 409。
     */
    @PostMapping("/{id}/pause")
    public Result<AdventureViewResponse> pause(@PathVariable Long id) {
        return Result.success(adventureService.pause(StpUtil.getLoginIdAsLong(), id));
    }

    /**
     * 继续旅程（需登录）：PAUSED → ACTIVE，非法迁移返回业务码 409。
     */
    @PostMapping("/{id}/resume")
    public Result<AdventureViewResponse> resume(@PathVariable Long id) {
        return Result.success(adventureService.resume(StpUtil.getLoginIdAsLong(), id));
    }

    /**
     * 安全结束旅程（需登录）：ACTIVE/PAUSED → ABORTED，释放活动令牌。
     * 不渲染失败羞辱，记录结束原因；请求体可省略。
     */
    @PostMapping("/{id}/end")
    public Result<AdventureViewResponse> end(@PathVariable Long id,
                                             @RequestBody(required = false) EndAdventureRequest request) {
        return Result.success(adventureService.end(StpUtil.getLoginIdAsLong(), id, request));
    }

    /**
     * 旅程总结（需登录）：足迹、任务进度、事件与行动统计均来自实例、玩家状态与行动日志。
     * 进行中的旅程也可查看；仅本人可访问，否则返回业务码 404。
     */
    @GetMapping("/{id}/summary")
    public Result<JourneySummaryResponse> summary(@PathVariable Long id) {
        return Result.success(adventureService.getSummary(StpUtil.getLoginIdAsLong(), id));
    }
}
