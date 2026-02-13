package com.lakey.store.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "analysis_histories")
public class AnalysisHistoryJpo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "execution_id", nullable = false)
    private AnalysisJobExecutionJpo execution;

    @Column(name = "seq_no", nullable = false)
    private int sequenceNo;

    @Column(name = "stage", nullable = false, length = 64)
    private String stage;

    @Column(name = "message", nullable = false, length = 1000)
    private String message;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @OneToOne(mappedBy = "history", fetch = FetchType.LAZY)
    private AnalysisResultJpo result;

    @OneToOne(mappedBy = "history", fetch = FetchType.LAZY)
    private AnalysisVerificationJpo verification;

    public Long getId() { return id; }
    public AnalysisJobExecutionJpo getExecution() { return execution; }
    public void setExecution(AnalysisJobExecutionJpo execution) { this.execution = execution; }
    public int getSequenceNo() { return sequenceNo; }
    public void setSequenceNo(int sequenceNo) { this.sequenceNo = sequenceNo; }
    public String getStage() { return stage; }
    public void setStage(String stage) { this.stage = stage; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public AnalysisResultJpo getResult() { return result; }
    public AnalysisVerificationJpo getVerification() { return verification; }
}
