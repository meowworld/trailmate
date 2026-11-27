package com.trailmate.adventure.service.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.trailmate.adventure.dto.response.LocationPhotoResponse;
import com.trailmate.adventure.dto.response.SceneLocationResponse;
import com.trailmate.adventure.entity.AdventureLocation;
import com.trailmate.adventure.entity.AdventureLocationPhoto;
import com.trailmate.adventure.mapper.AdventureLocationPhotoMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 地点相册只读装配器：一次加载并按地点分组，避免主流程逐节点查询。
 */
@Component
public class LocationGalleryAssembler {

    private final AdventureLocationPhotoMapper photoMapper;

    /**
     * 创建地点相册装配器。
     *
     * @param photoMapper 地点相册 Mapper
     */
    public LocationGalleryAssembler(AdventureLocationPhotoMapper photoMapper) {
        this.photoMapper = photoMapper;
    }

    /**
     * 加载一组地点的启用相册并按地点分组。
     *
     * @param locations 场景内地点
     * @return 以地点主键分组的相册
     */
    public Map<Long, List<LocationPhotoResponse>> loadByLocation(List<AdventureLocation> locations) {
        if (locations == null || locations.isEmpty()) {
            return Map.of();
        }
        List<Long> locationIds = locations.stream().map(AdventureLocation::getId).toList();
        List<AdventureLocationPhoto> photos = photoMapper.selectList(
                new LambdaQueryWrapper<AdventureLocationPhoto>()
                        .in(AdventureLocationPhoto::getLocationId, locationIds)
                        .eq(AdventureLocationPhoto::getStatus, 1)
                        .orderByAsc(AdventureLocationPhoto::getLocationId)
                        .orderByAsc(AdventureLocationPhoto::getSortOrder));
        Map<Long, List<LocationPhotoResponse>> grouped = new LinkedHashMap<>();
        for (AdventureLocationPhoto photo : photos) {
            grouped.computeIfAbsent(photo.getLocationId(), ignored -> new ArrayList<>())
                    .add(LocationPhotoResponse.from(photo));
        }
        return grouped;
    }

    /**
     * 将地点实体转换为包含相册的 API 响应。
     *
     * @param locations 按路线顺序排列的地点
     * @return 含相册的地点响应
     */
    public List<SceneLocationResponse> toResponses(List<AdventureLocation> locations) {
        Map<Long, List<LocationPhotoResponse>> photosByLocation = loadByLocation(locations);
        return locations.stream()
                .map(location -> SceneLocationResponse.from(
                        location, photosByLocation.getOrDefault(location.getId(), List.of())))
                .toList();
    }
}
