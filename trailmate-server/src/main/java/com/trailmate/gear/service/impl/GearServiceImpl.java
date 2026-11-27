package com.trailmate.gear.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.trailmate.common.api.ErrorCodes;
import com.trailmate.common.exception.BizException;
import com.trailmate.gear.dto.response.GearCatalogResponse;
import com.trailmate.gear.dto.response.GearChecklistResponse;
import com.trailmate.gear.dto.response.GearItemResponse;
import com.trailmate.gear.entity.GearItem;
import com.trailmate.gear.entity.HikerGear;
import com.trailmate.gear.mapper.GearItemMapper;
import com.trailmate.gear.mapper.HikerGearMapper;
import com.trailmate.gear.rule.GearChecklistCalculator;
import com.trailmate.gear.service.GearService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class GearServiceImpl implements GearService {

    private final GearItemMapper gearItemMapper;
    private final HikerGearMapper hikerGearMapper;

    /**
     * 创建装备业务实现。
     *
     * @param gearItemMapper  装备字典 Mapper
     * @param hikerGearMapper 用户装备准备状态 Mapper
     */
    public GearServiceImpl(GearItemMapper gearItemMapper, HikerGearMapper hikerGearMapper) {
        this.gearItemMapper = gearItemMapper;
        this.hikerGearMapper = hikerGearMapper;
    }

    /**
     * 只返回上架装备，并合并当前用户已有的准备状态。
     */
    @Override
    public GearCatalogResponse getCatalog(Long userId) {
        return new GearCatalogResponse(buildItems(userId));
    }

    /**
     * 在装备目录基础上执行纯 Java 必需项汇总。
     */
    @Override
    public GearChecklistResponse getChecklist(Long userId) {
        List<GearItemResponse> items = buildItems(userId);
        return new GearChecklistResponse(items, GearChecklistCalculator.summarize(items));
    }

    /**
     * 校验装备存在且启用后幂等写入准备状态，并返回最新清单。
     */
    @Override
    public GearChecklistResponse updatePrepared(Long userId, Long gearItemId, boolean prepared) {
        GearItem item = gearItemMapper.selectById(gearItemId);
        if (item == null || !Integer.valueOf(1).equals(item.getStatus())) {
            throw new BizException(ErrorCodes.NOT_FOUND, "装备不存在或已停用");
        }
        hikerGearMapper.upsertPrepared(userId, gearItemId, prepared);
        return getChecklist(userId);
    }

    /**
     * 一次性加载装备字典和用户状态并在内存合并，避免逐项查询。
     *
     * <p>未在 {@code hiker_gear} 中出现的装备按“未准备”处理。</p>
     */
    private List<GearItemResponse> buildItems(Long userId) {
        List<GearItem> gearItems = gearItemMapper.selectList(new LambdaQueryWrapper<GearItem>()
                .eq(GearItem::getStatus, 1)
                .orderByAsc(GearItem::getSortOrder)
                .orderByAsc(GearItem::getId));
        Map<Long, Boolean> preparedByItemId = hikerGearMapper.selectList(new LambdaQueryWrapper<HikerGear>()
                        .eq(HikerGear::getUserId, userId))
                .stream()
                .collect(Collectors.toMap(HikerGear::getGearItemId, HikerGear::getPrepared, (first, second) -> first));
        return gearItems.stream()
                .map(item -> GearItemResponse.from(item, Boolean.TRUE.equals(preparedByItemId.get(item.getId()))))
                .toList();
    }
}
