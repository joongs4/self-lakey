package com.lakey.store.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.OffsetDateTime;

@Entity
@Table(
        name = "timeline_summary_jobs",
        uniqueConstraints = @UniqueConstraint(name = "uk_timeline_summary_job_id", columnNames = {"job_id"})
)
public class TimelineSummaryJobJpo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_id", nullable = false, length = 200)
    private String jobId;

    @Column(name = "subject_type", nullable = false, length = 100)
    private String subjectType;

    @Column(name = "subject_id", nullable = false, length = 200)
    private String subjectId;

    @Column(name = "category", nullable = false, length = 100)
    private String category;

    @Column(name = "period_type", nullable = false, length = 32)
    private String periodType;

    @Column(name = "schedule", nullable = false, length = 100)
    private String schedule;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private Status status;

    @Column(name = "registered_on", nullable = false)
    private OffsetDateTime registeredOn;

    @Column(name = "modified_on", nullable = false)
    private OffsetDateTime modifiedOn;

    public enum Status {
        ACTIVE,
        PAUSED,
        DEPRECATED
    }

    public Long getId() { return id; }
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
