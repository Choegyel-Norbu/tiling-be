package com.tilingroofing.domain.repository;

import com.tilingroofing.domain.entity.GalleryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GalleryItemRepository extends JpaRepository<GalleryItem, Long> {

    List<GalleryItem> findAllByOrderByDisplayOrderAscIdAsc();

    List<GalleryItem> findByPublishedTrueOrderByDisplayOrderAscIdAsc();

    boolean existsByCategory(String category);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE GalleryItem g SET g.category = :newName WHERE g.category = :oldName")
    int renameCategory(@Param("oldName") String oldName, @Param("newName") String newName);
}
