package com.trailmate.gear.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.trailmate.common.api.Result;
import com.trailmate.gear.dto.request.UpdateGearPreparedRequest;
import com.trailmate.gear.dto.response.GearCatalogResponse;
import com.trailmate.gear.dto.response.GearChecklistResponse;
import com.trailmate.gear.service.GearService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 装备与行前准备接口：用户身份一律取自服务端登录态。
 */
@RestController
@RequestMapping("/api/gear")
public class GearController {

    private final GearService gearService;

    /**
     * 创建装备与行前准备接口控制器。
     *
     * @param gearService 装备业务服务
     */
    public GearController(GearService gearService) {
        this.gearService = gearService;
    }

    /**
     * 装备目录（需登录）：返回上架装备及当前用户准备状态。
     *
     * @return 当前用户可见的装备目录
     */
    @GetMapping("/catalog")
    public Result<GearCatalogResponse> getCatalog() {
        return Result.success(gearService.getCatalog(StpUtil.getLoginIdAsLong()));
    }

    /**
     * 准备清单（需登录）：返回全部装备、准备汇总与必需项缺口。
     *
     * @return 装备清单与规则汇总
     */
    @GetMapping("/checklist")
    public Result<GearChecklistResponse> getChecklist() {
        return Result.success(gearService.getChecklist(StpUtil.getLoginIdAsLong()));
    }

    /**
     * 更新单件装备准备状态（需登录）：重复提交幂等，返回更新后的完整清单。
     * 装备不存在或已停用时返回业务码 404。
     *
     * @param gearItemId 装备字典主键
     * @param request    目标准备状态
     * @return 更新后的完整准备清单
     */
    @PutMapping("/checklist/{gearItemId}")
    public Result<GearChecklistResponse> updatePrepared(@PathVariable Long gearItemId,
                                                        @Valid @RequestBody UpdateGearPreparedRequest request) {
        return Result.success(gearService.updatePrepared(
                StpUtil.getLoginIdAsLong(),
                gearItemId,
                Boolean.TRUE.equals(request.prepared())
        ));
    }
}
