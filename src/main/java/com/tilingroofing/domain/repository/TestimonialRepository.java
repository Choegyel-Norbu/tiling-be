package com.tilingroofing.domain.repository;

import com.tilingroofing.domain.entity.Testimonial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TestimonialRepository extends JpaRepository<Testimonial, Long> {

    List<Testimonial> findAllByOrderByDisplayOrderAscIdAsc();

    List<Testimonial> findByPublishedTrueOrderByDisplayOrderAscIdAsc();
}
