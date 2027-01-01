package com.debrixa.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "active_tests")
public class ActiveTest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "attempt_ref", nullable = false, length = 60)
    private String attemptRef;

    @Column(nullable = false, length = 150)
    private String title;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "question_codes_json", nullable = false, columnDefinition = "jsonb")
    private List<String> questionCodes = new ArrayList<>();

    @Column(name = "duration_sec", nullable = false)
    private int durationSec;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Column(name = "current_index", nullable = false)
    private int currentIndex = 0;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "answers_json", nullable = false, columnDefinition = "jsonb")
    private Map<String, String> answers = new HashMap<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "flags_json", nullable = false, columnDefinition = "jsonb")
    private List<String> flags = new ArrayList<>();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getAttemptRef() { return attemptRef; }
    public void setAttemptRef(String attemptRef) { this.attemptRef = attemptRef; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public List<String> getQuestionCodes() { return questionCodes; }
    public void setQuestionCodes(List<String> questionCodes) { this.questionCodes = questionCodes != null ? questionCodes : new ArrayList<>(); }
    public int getDurationSec() { return durationSec; }
    public void setDurationSec(int durationSec) { this.durationSec = durationSec; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getEndAt() { return endAt; }
    public void setEndAt(Instant endAt) { this.endAt = endAt; }
    public int getCurrentIndex() { return currentIndex; }
    public void setCurrentIndex(int currentIndex) { this.currentIndex = currentIndex; }
    public Map<String, String> getAnswers() { return answers; }
    public void setAnswers(Map<String, String> answers) { this.answers = answers != null ? answers : new HashMap<>(); }
    public List<String> getFlags() { return flags; }
    public void setFlags(List<String> flags) { this.flags = flags != null ? flags : new ArrayList<>(); }
    public Instant getUpdatedAt() { return updatedAt; }
}
