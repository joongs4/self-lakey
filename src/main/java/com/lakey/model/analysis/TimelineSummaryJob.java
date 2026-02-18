package com.lakey.model.analysis;

import java.time.OffsetDateTime;

public class TimelineSummaryJob {

    private String jobId;
    private String subjectType;
    private String subjectId;
    private String category;
    private String periodType;
    private String schedule;
    private Status status;
    private OffsetDateTime registeredOn;
    private OffsetDateTime modifiedOn;

    public enum Status {
        ACTIVE,
        PAUSED,
        DEPRECATED
    }

    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }
    public String getSubjectType() { return subjectType; }
    public void setSubjectType(String subjectType) { this.subjectType = subjectType; }
    public String getSubjectId() { return subjectId; }
    public void setSubjectId(String subjectId) { this.subjectId = subjectId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getPeriodType() { return periodType; }
    public void setPeriodType(String periodType) { this.periodType = periodType; }
    public String getSchedule() { return schedule; }
    public void setSchedule(String schedule) { this.schedule = schedule; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public OffsetDateTime getRegisteredOn() { return registeredOn; }
    public void setRegisteredOn(OffsetDateTime registeredOn) { this.registeredOn = registeredOn; }
    public OffsetDateTime getModifiedOn() { return modifiedOn; }
    public void setModifiedOn(OffsetDateTime modifiedOn) { this.modifiedOn = modifiedOn; }
}
