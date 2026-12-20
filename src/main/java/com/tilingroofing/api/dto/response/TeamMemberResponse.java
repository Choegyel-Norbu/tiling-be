package com.tilingroofing.api.dto.response;

import com.tilingroofing.domain.entity.TeamMember;

public record TeamMemberResponse(
        Long id,
        String name,
        String role,
        String bio,
        String photoUrl,
        Integer displayOrder,
        Boolean published
) {
    public static TeamMemberResponse from(TeamMember member) {
        return new TeamMemberResponse(member.getId(), member.getName(), member.getRole(), member.getBio(),
                member.getPhotoUrl(), member.getDisplayOrder(), member.getPublished());
    }
}
