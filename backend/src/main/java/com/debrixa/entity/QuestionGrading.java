package com.debrixa.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "question_grading")
public class QuestionGrading {

    @Id
    @Column(name = "question_id")
    private Long questionId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "question_id")
    private Question question;

    @Column(name = "custom_hidden_sql", columnDefinition = "TEXT")
    private String customHiddenSql;

    @Column(name = "solution_sql", nullable = false, columnDefinition = "TEXT")
    private String solutionSql;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "hints_json", nullable = false, columnDefinition = "jsonb")
    private List<String> hints = new ArrayList<>();

    @Column(columnDefinition = "TEXT")
    private String explanation;

    public Long getQuestionId() { return questionId; }
    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }
    public String getCustomHiddenSql() { return customHiddenSql; }
    public void setCustomHiddenSql(String customHiddenSql) { this.customHiddenSql = customHiddenSql; }
    public String getSolutionSql() { return solutionSql; }
    public void setSolutionSql(String solutionSql) { this.solutionSql = solutionSql; }
    public List<String> getHints() { return hints; }
    public void setHints(List<String> hints) { this.hints = hints != null ? hints : new ArrayList<>(); }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
}
