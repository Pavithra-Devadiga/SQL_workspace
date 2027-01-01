package com.debrixa.repository;

import com.debrixa.entity.TestPreset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestPresetRepository extends JpaRepository<TestPreset, Long> {
    List<TestPreset> findAllByActiveTrueOrderByDisplayOrderAscTitleAsc();
    List<TestPreset> findAllByOrderByDisplayOrderAscTitleAsc();
    Optional<TestPreset> findByCode(String code);
    boolean existsByCode(String code);
}
