package com.debrixa.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "user_question_progress")
public class UserQuestionProgress {

    @EmbeddedId
    private UserQuestionProgressId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("userId")
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.EAGER)
    @MapsId("questionId")
    @JoinColumn(name = "question_id")
    private Question question;

    @Column(nullable = false)
    private boolean solved = false;

    @Column(nullable = false)
    private boolean bookmarked = false;

    @Column(name = "in_revision", nullable = false)
    private boolean inRevision = false;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount = 0;

    @Column(name = "draft_sql", columnDefinition = "TEXT")
    private String draftSql;

    @Column(name = "personal_note", columnDefinition = "TEXT")
    private String personalNote;

    @Column(name = "solved_at")
    private Instant solvedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = Instant.now();
    }

    public UserQuestionProgressId getId() { return id; }
    public void setId(UserQuestionProgressId id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }
    public boolean isSolved() { return solved; }
    public void setSolved(boolean solved) { this.solved = solved; }
    public boolean isBookmarked() { return bookmarked; }
    public void setBookmarked(boolean bookmarked) { this.bookmarked = bookmarked; }
    public boolean isInRevision() { return inRevision; }
    public void setInRevision(boolean inRevision) { this.inRevision = inRevision; }
    public int getAttemptCount() { return attemptCount; }
    public void setAttemptCount(int attemptCount) { this.attemptCount = attemptCount; }
    public String getDraftSql() { return draftSql; }
    public void setDraftSql(String draftSql) { this.draftSql = draftSql; }
    public String getPersonalNote() { return personalNote; }
    public void setPersonalNote(String personalNote) { this.personalNote = personalNote; }
    public Instant getSolvedAt() { return solvedAt; }
    public void setSolvedAt(Instant solvedAt) { this.solvedAt = solvedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
