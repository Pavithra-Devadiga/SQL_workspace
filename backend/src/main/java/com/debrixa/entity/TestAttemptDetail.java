package com.debrixa.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "test_attempt_details")
public class TestAttemptDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_id", nullable = false)
    private TestAttempt attempt;

    @Column(name = "question_code", nullable = false, length = 40)
    private String questionCode;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 80)
    private String topic;

    @Column(nullable = false, length = 20)
    private String difficulty;

    @Column(nullable = false)
    private int points;

    @Column(nullable = false)
    private int earned;

    @Column(name = "user_sql", columnDefinition = "TEXT")
    private String userSql;

    @Column(name = "solution_sql", nullable = false, columnDefinition = "TEXT")
    private String solutionSql;

    @Column(nullable = false)
    private boolean passed;

    @Column(name = "result_code", length = 40)
    private String resultCode;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    public Long getId() { return id; }
    public TestAttempt getAttempt() { return attempt; }
    public void setAttempt(TestAttempt attempt) { this.attempt = attempt; }
    public String getQuestionCode() { return questionCode; }
    public void setQuestionCode(String questionCode) { this.questionCode = questionCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }
    public int getEarned() { return earned; }
    public void setEarned(int earned) { this.earned = earned; }
    public String getUserSql() { return userSql; }
    public void setUserSql(String userSql) { this.userSql = userSql; }
    public String getSolutionSql() { return solutionSql; }
    public void setSolutionSql(String solutionSql) { this.solutionSql = solutionSql; }
    public boolean isPassed() { return passed; }
    public void setPassed(boolean passed) { this.passed = passed; }
    public String getResultCode() { return resultCode; }
    public void setResultCode(String resultCode) { this.resultCode = resultCode; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
}
