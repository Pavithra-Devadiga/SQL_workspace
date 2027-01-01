package com.debrixa.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 200)
    private String title;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "topic_id", nullable = false)
    private Topic topic;

    @Column(nullable = false, length = 20)
    private String difficulty;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "dataset_id")
    private Dataset dataset;

    @Column(name = "custom_setup_sql", columnDefinition = "TEXT")
    private String customSetupSql;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String statement;

    @Column(columnDefinition = "TEXT")
    private String understand;

    @Column(name = "order_matters", nullable = false)
    private boolean orderMatters = false;

    @Column(name = "check_column_names", nullable = false)
    private boolean checkColumnNames = false;

    @Column(name = "numeric_tolerance", nullable = false)
    private double numericTolerance = 0.0;

    @Column(name = "is_published", nullable = false)
    private boolean published = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public int getPoints() {
        return switch (difficulty) {
            case "Hard" -> 30;
            case "Medium" -> 20;
            default -> 10;
        };
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Topic getTopic() { return topic; }
    public void setTopic(Topic topic) { this.topic = topic; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public Dataset getDataset() { return dataset; }
    public void setDataset(Dataset dataset) { this.dataset = dataset; }
    public String getCustomSetupSql() { return customSetupSql; }
    public void setCustomSetupSql(String customSetupSql) { this.customSetupSql = customSetupSql; }
    public String getStatement() { return statement; }
    public void setStatement(String statement) { this.statement = statement; }
    public String getUnderstand() { return understand; }
    public void setUnderstand(String understand) { this.understand = understand; }
    public boolean isOrderMatters() { return orderMatters; }
    public void setOrderMatters(boolean orderMatters) { this.orderMatters = orderMatters; }
    public boolean isCheckColumnNames() { return checkColumnNames; }
    public void setCheckColumnNames(boolean checkColumnNames) { this.checkColumnNames = checkColumnNames; }
    public double getNumericTolerance() { return numericTolerance; }
    public void setNumericTolerance(double numericTolerance) { this.numericTolerance = numericTolerance; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
