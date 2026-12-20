package com.tilingroofing.api.dto.response;

import com.tilingroofing.domain.entity.GalleryItem;

public record GalleryItemResponse(
        Long id,
        String title,
        String category,
        String description,
        String imageUrl,
        String videoUrl,
        String videoLength,
        Integer width,
        Integer height,
        Integer displayOrder,
        Boolean published
) {
    public static GalleryItemResponse from(GalleryItem item) {
        return new GalleryItemResponse(item.getId(), item.getTitle(), item.getCategory(), item.getDescription(),
                item.getImageUrl(), item.getVideoUrl(), item.getVideoLength(), item.getWidth(), item.getHeight(),
                item.getDisplayOrder(), item.getPublished());
    }
}
