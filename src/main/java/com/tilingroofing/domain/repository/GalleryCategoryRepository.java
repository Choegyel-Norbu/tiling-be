package com.tilingroofing.domain.repository;

import com.tilingroofing.domain.entity.GalleryCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GalleryCategoryRepository extends JpaRepository<GalleryCategory, Long> {

    List<GalleryCategory> findAllByOrderByDisplayOrderAscIdAsc();

    Optional<GalleryCategory> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsBySlug(String slug);
}
