package com.tilingroofing.api.dto.response;

import com.tilingroofing.domain.entity.ServiceOffering;

import java.util.List;

public record ServiceOfferingResponse(
        Long id,
        String slug,
        String title,
        String summary,
        String description,
        String icon,
        String imageUrl,
        String timeframe,
        List<String> idealFor,
        List<String> materials,
        Integer displayOrder,
        Boolean published
) {

    public static ServiceOfferingResponse from(ServiceOffering service) {
        return new ServiceOfferingResponse(
                service.getId(),
                service.getSlug(),
                service.getTitle(),
                service.getSummary(),
                service.getDescription(),
                service.getIcon(),
                service.getImageUrl(),
                service.getTimeframe(),
                List.copyOf(service.getIdealFor()),
                List.copyOf(service.getMaterials()),
                service.getDisplayOrder(),
                service.getPublished()
        );
    }
}
