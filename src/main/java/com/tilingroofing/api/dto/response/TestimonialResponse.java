package com.tilingroofing.api.dto.response;

import com.tilingroofing.domain.entity.Testimonial;

public record TestimonialResponse(
        Long id,
        String authorName,
        String location,
        String quote,
        Integer rating,
        String photoUrl,
        Integer displayOrder,
        Boolean published
) {
    public static TestimonialResponse from(Testimonial testimonial) {
        return new TestimonialResponse(testimonial.getId(), testimonial.getAuthorName(), testimonial.getLocation(),
                testimonial.getQuote(), testimonial.getRating(), testimonial.getPhotoUrl(),
                testimonial.getDisplayOrder(), testimonial.getPublished());
    }
}
