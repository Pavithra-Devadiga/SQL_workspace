package com.debrixa.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "dataset_grading")
public class DatasetGrading {

    @Id
    @Column(name = "dataset_id")
    private Long datasetId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "dataset_id")
    private Dataset dataset;

    @Column(name = "hidden_sql", columnDefinition = "TEXT")
    private String hiddenSql;

    public Long getDatasetId() { return datasetId; }
    public Dataset getDataset() { return dataset; }
    public void setDataset(Dataset dataset) { this.dataset = dataset; }
    public String getHiddenSql() { return hiddenSql; }
    public void setHiddenSql(String hiddenSql) { this.hiddenSql = hiddenSql; }
}
