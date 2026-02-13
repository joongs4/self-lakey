package com.lakey.store.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.OffsetDateTime;

@Entity
@Table(
        name = "analysis_verifications",
        uniqueConstraints = @UniqueConstraint(name = "uk_verification_history", columnNames = {"history_id"})
)
public class AnalysisVerificationJpo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "history_id", nullable = false)
    private AnalysisHistoryJpo history;

    @Column(name = "decision", nullable = false, length = 32)
    private String decision;

    @Column(name = "reason", length = 2000)
    private String reason;

    @Column(name = "verified_at", nullable = false)
    private OffsetDateTime verifiedAt;

    public Long getId() { return id; }
    public AnalysisHistoryJpo getHistory() { return history; }
    public void setHistory(AnalysisHistoryJpo history) { this.history = history; }
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public OffsetDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(OffsetDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
}
