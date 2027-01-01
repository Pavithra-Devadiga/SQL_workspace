package com.debrixa.repository;

import com.debrixa.entity.UserQuestionProgress;
import com.debrixa.entity.UserQuestionProgressId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserQuestionProgressRepository extends JpaRepository<UserQuestionProgress, UserQuestionProgressId> {
    List<UserQuestionProgress> findAllByUserId(Long userId);
    Optional<UserQuestionProgress> findByUserIdAndQuestionCode(Long userId, String questionCode);
}
