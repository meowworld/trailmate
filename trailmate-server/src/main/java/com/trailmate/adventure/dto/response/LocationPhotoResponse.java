package com.trailmate.adventure.dto.response;

import com.trailmate.adventure.entity.AdventureLocationPhoto;

/**
 * 地点相册图片；motionUrl 存在时前端可切换为本地动态影像。
 */
public record LocationPhotoResponse(
        Long id,
        String imageUrl,
        String motionUrl,
        String caption,
        String altText,
        int sortOrder
) {

    /**
     * 将图片实体转换为 API DTO。
     *
     * @param photo 地点相册实体
     * @return 地点图片响应
     */
    public static LocationPhotoResponse from(AdventureLocationPhoto photo) {
        return new LocationPhotoResponse(
                photo.getId(),
                photo.getImageUrl(),
                photo.getMotionUrl(),
                photo.getCaption(),
                photo.getAltText(),
                photo.getSortOrder() == null ? 0 : photo.getSortOrder()
        );
    }
}
