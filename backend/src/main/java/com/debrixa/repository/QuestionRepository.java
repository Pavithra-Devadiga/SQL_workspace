package com.debrixa.repository;

import com.debrixa.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findAllByPublishedTrueOrderByCodeAsc();
    List<Question> findAllByOrderByCodeAsc();
    Optional<Question> findByCode(String code);
    Optional<Question> findByCodeAndPublishedTrue(String code);
    boolean existsByCode(String code);
    long countByTopicId(Long topicId);
    long countByDatasetId(Long datasetId);

    @Query("""
        SELECT q FROM Question q
        WHERE q.published = true
          AND (:topic = '' OR q.topic.name = :topic)
          AND (:difficulty = '' OR q.difficulty = :difficulty)
          AND (:search = '' OR LOWER(q.title) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY q.code ASC
    """)
    List<Question> searchPublished(
            @Param("topic") String topic,
            @Param("difficulty") String difficulty,
            @Param("search") String search
    );
}
