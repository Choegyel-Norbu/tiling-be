package com.tilingroofing.domain.repository;

import com.tilingroofing.domain.entity.TeamMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TeamMemberRepository extends JpaRepository<TeamMember, Long> {

    List<TeamMember> findAllByOrderByDisplayOrderAscIdAsc();

    List<TeamMember> findByPublishedTrueOrderByDisplayOrderAscIdAsc();
}
