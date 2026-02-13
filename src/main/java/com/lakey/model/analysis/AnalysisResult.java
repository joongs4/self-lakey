package com.lakey.model.analysis;

import java.time.OffsetDateTime;

public class AnalysisResult {

    private Long id;
    private String executionId;
    private Long historyId;
    private ResultType resultType;
    private String textValue;
    private String jsonValue;
    private String reportTitle;
    private String reportBody;
    private OffsetDateTime createdAt;

    public enum ResultType {
        REPORT,
        TEXT,
        JSON
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getExecutionId() { return executionId; }
    public void setExecutionId(String executionId) { this.executionId = executionId; }
    public Long getHistoryId() { return historyId; }
    public void setHistoryId(Long historyId) { this.historyId = historyId; }
    public ResultType getResultType() { return resultType; }
    public void setResultType(ResultType resultType) { this.resultType = resultType; }
    public String getTextValue() { return textValue; }
    public void setTextValue(String textValue) { this.textValue = textValue; }
    public String getJsonValue() { return jsonValue; }
    public void setJsonValue(String jsonValue) { this.jsonValue = jsonValue; }
    public String getReportTitle() { return reportTitle; }
    public void setReportTitle(String reportTitle) { this.reportTitle = reportTitle; }
    public String getReportBody() { return reportBody; }
    public void setReportBody(String reportBody) { this.reportBody = reportBody; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
