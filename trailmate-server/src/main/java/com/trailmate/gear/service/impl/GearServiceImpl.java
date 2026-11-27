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

    public GearServiceImpl(GearItemMapper gearItemMapper, HikerGearMapper hikerGearMapper) {
        this.gearItemMapper = gearItemMapper;
        this.hikerGearMapper = hikerGearMapper;
    }

    @Override
    public GearCatalogResponse getCatalog(Long userId) {
        return new GearCatalogResponse(buildItems(userId));
    }

    @Override
    public GearChecklistResponse getChecklist(Long userId) {
        List<GearItemResponse> items = buildItems(userId);
        return new GearChecklistResponse(items, GearChecklistCalculator.summarize(items));
    }

    @Override
    public GearChecklistResponse updatePrepared(Long userId, Long gearItemId, boolean prepared) {
        GearItem item = gearItemMapper.selectById(gearItemId);
        if (item == null || !Integer.valueOf(1).equals(item.getStatus())) {
            throw new BizException(ErrorCodes.NOT_FOUND, "装备不存在或已停用");
        }
        hikerGearMapper.upsertPrepared(userId, gearItemId, prepared);
        return getChecklist(userId);
    }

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
