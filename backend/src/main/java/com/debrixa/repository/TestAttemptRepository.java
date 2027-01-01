package com.debrixa.repository;

import com.debrixa.entity.TestAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestAttemptRepository extends JpaRepository<TestAttempt, Long> {
    List<TestAttempt> findAllByUserIdOrderBySubmittedAtDesc(Long userId);
    Optional<TestAttempt> findByUserIdAndAttemptRef(Long userId, String attemptRef);
    boolean existsByAttemptRef(String attemptRef);
}
