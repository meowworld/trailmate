package com.trailmate.gear.service;

import com.trailmate.gear.dto.response.GearCatalogResponse;
import com.trailmate.gear.dto.response.GearChecklistResponse;

/**
 * 装备业务服务：整合装备字典与用户准备状态，所有判断由 Java 规则完成。
 */
public interface GearService {

    /**
     * 返回上架装备及指定用户的准备状态。
     *
     * @param userId 当前登录用户主键
     * @return 装备目录
     */
    GearCatalogResponse getCatalog(Long userId);

    /**
     * 返回装备准备清单及必需项汇总。
     *
     * @param userId 当前登录用户主键
     * @return 准备清单
     */
    GearChecklistResponse getChecklist(Long userId);

    /**
     * 幂等更新指定用户的单件装备准备状态。
     *
     * @param userId     当前登录用户主键
     * @param gearItemId 装备字典主键
     * @param prepared   是否已准备
     * @return 更新后的完整准备清单
     */
    GearChecklistResponse updatePrepared(Long userId, Long gearItemId, boolean prepared);
}
