package com.tilingroofing.api.dto.response;

import com.tilingroofing.domain.entity.GalleryCategory;

public record GalleryCategoryResponse(Long id, String name, String slug, Integer displayOrder) {

    public static GalleryCategoryResponse from(GalleryCategory category) {
        return new GalleryCategoryResponse(category.getId(), category.getName(), category.getSlug(), category.getDisplayOrder());
    }
}
