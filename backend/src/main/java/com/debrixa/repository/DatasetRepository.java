package com.debrixa.repository;

import com.debrixa.entity.Dataset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DatasetRepository extends JpaRepository<Dataset, Long> {
    List<Dataset> findAllByOrderByCodeAsc();
    Optional<Dataset> findByCode(String code);
    boolean existsByCode(String code);
}
