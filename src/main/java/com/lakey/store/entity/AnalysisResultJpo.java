package com.lakey.store.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.OffsetDateTime;

@Entity
@Table(
        name = "analysis_results",
        uniqueConstraints = @UniqueConstraint(name = "uk_result_history", columnNames = {"history_id"})
)
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class AnalysisResultJpo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "result_type", nullable = false, length = 32)
    private ResultType resultType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "execution_id", nullable = false)
    private AnalysisJobExecutionJpo execution;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "history_id", nullable = false)
    private AnalysisHistoryJpo history;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public enum ResultType {
        REPORT,
        TEXT,
        JSON
    }

    public Long getId() { return id; }
    public ResultType getResultType() { return resultType; }
    public void setResultType(ResultType resultType) { this.resultType = resultType; }
    public AnalysisJobExecutionJpo getExecution() { return execution; }
    public void setExecution(AnalysisJobExecutionJpo execution) { this.execution = execution; }
    public AnalysisHistoryJpo getHistory() { return history; }
    public void setHistory(AnalysisHistoryJpo history) { this.history = history; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
