package com.lakey.model.analysis;

import java.time.OffsetDateTime;

public class AnalysisVerification {

    private Long id;
    private Long historyId;
    private String decision;
    private String reason;
    private OffsetDateTime verifiedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getHistoryId() { return historyId; }
    public void setHistoryId(Long historyId) { this.historyId = historyId; }
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public OffsetDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(OffsetDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
}
