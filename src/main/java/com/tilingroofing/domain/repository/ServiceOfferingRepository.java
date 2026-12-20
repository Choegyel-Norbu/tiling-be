package com.tilingroofing.domain.repository;

import com.tilingroofing.domain.entity.ServiceOffering;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceOfferingRepository extends JpaRepository<ServiceOffering, Long> {

    List<ServiceOffering> findAllByOrderByDisplayOrderAscIdAsc();

    List<ServiceOffering> findByPublishedTrueOrderByDisplayOrderAscIdAsc();

    boolean existsBySlug(String slug);
}
