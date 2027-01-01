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
@Table(name = "test_attempts")
public class TestAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "attempt_ref", nullable = false, unique = true, length = 60)
    private String attemptRef;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false)
    private int score;

    @Column(name = "total_questions", nullable = false)
    private int totalQuestions;

    @Column(name = "points_earned", nullable = false)
    private int pointsEarned;

    @Column(name = "total_points", nullable = false)
    private int totalPoints;

    @Column(nullable = false)
    private int pct;

    @Column(name = "time_sec", nullable = false)
    private int timeSec;

    @Column(name = "duration_min", nullable = false)
    private int durationMin;

    @Column(name = "auto_submitted", nullable = false)
    private boolean autoSubmitted = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "question_codes_json", nullable = false, columnDefinition = "jsonb")
    private List<String> questionCodes = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "topic_stats_json", nullable = false, columnDefinition = "jsonb")
    private Map<String, Map<String, Integer>> topicStats = new HashMap<>();

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<TestAttemptDetail> details = new ArrayList<>();

    public Long getId() { return id; }
    public String getAttemptRef() { return attemptRef; }
    public void setAttemptRef(String attemptRef) { this.attemptRef = attemptRef; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }
    public int getPointsEarned() { return pointsEarned; }
    public void setPointsEarned(int pointsEarned) { this.pointsEarned = pointsEarned; }
    public int getTotalPoints() { return totalPoints; }
    public void setTotalPoints(int totalPoints) { this.totalPoints = totalPoints; }
    public int getPct() { return pct; }
    public void setPct(int pct) { this.pct = pct; }
    public int getTimeSec() { return timeSec; }
    public void setTimeSec(int timeSec) { this.timeSec = timeSec; }
    public int getDurationMin() { return durationMin; }
    public void setDurationMin(int durationMin) { this.durationMin = durationMin; }
    public boolean isAutoSubmitted() { return autoSubmitted; }
    public void setAutoSubmitted(boolean autoSubmitted) { this.autoSubmitted = autoSubmitted; }
    public List<String> getQuestionCodes() { return questionCodes; }
    public void setQuestionCodes(List<String> questionCodes) { this.questionCodes = questionCodes != null ? questionCodes : new ArrayList<>(); }
    public Map<String, Map<String, Integer>> getTopicStats() { return topicStats; }
    public void setTopicStats(Map<String, Map<String, Integer>> topicStats) { this.topicStats = topicStats != null ? topicStats : new HashMap<>(); }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    public List<TestAttemptDetail> getDetails() { return details; }
}
