package com.debrixa.repository;

import com.debrixa.entity.ActiveTest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ActiveTestRepository extends JpaRepository<ActiveTest, Long> {
    Optional<ActiveTest> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
