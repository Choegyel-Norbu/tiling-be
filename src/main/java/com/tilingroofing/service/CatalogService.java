package com.tilingroofing.service;

import com.tilingroofing.api.dto.request.GalleryCategoryRequest;
import com.tilingroofing.api.dto.request.ServiceOfferingRequest;
import com.tilingroofing.api.dto.response.GalleryCategoryResponse;
import com.tilingroofing.api.dto.response.ServiceOfferingResponse;

import java.util.List;

public interface CatalogService {

    List<ServiceOfferingResponse> listServices(boolean publishedOnly);

    ServiceOfferingResponse createService(ServiceOfferingRequest request);

    ServiceOfferingResponse updateService(Long id, ServiceOfferingRequest request);

    void deleteService(Long id);

    List<GalleryCategoryResponse> listGalleryCategories();

    GalleryCategoryResponse createGalleryCategory(GalleryCategoryRequest request);

    GalleryCategoryResponse updateGalleryCategory(Long id, GalleryCategoryRequest request);

    void deleteGalleryCategory(Long id);

    String resolveGalleryCategory(String name);
}
