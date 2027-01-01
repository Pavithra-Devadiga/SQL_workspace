package com.debrixa.repository;

import com.debrixa.entity.Guide;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GuideRepository extends JpaRepository<Guide, Long> {
    List<Guide> findAllByPublishedTrueOrderByDisplayOrderAscTitleAsc();
    List<Guide> findAllByOrderByDisplayOrderAscTitleAsc();
    Optional<Guide> findBySlugAndPublishedTrue(String slug);
    boolean existsBySlug(String slug);
}
