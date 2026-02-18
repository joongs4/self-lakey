package com.lakey.store.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.OffsetDateTime;

@Entity
@Table(
        name = "timeline_summaries",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_timeline_summary_id", columnNames = {"summary_id"}),
                @UniqueConstraint(
                        name = "uk_timeline_summary_scope",
                        columnNames = {
                                "subject_type",
                                "subject_id",
                                "category",
                                "period_type",
                                "summarized_from",
                                "summarized_to"
                        }
                )
        }
)
public class TimelineSummaryJpo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "summary_id", nullable = false, length = 200)
    private String summaryId;

    @Column(name = "subject_type", nullable = false, length = 100)
    private String subjectType;

    @Column(name = "subject_id", nullable = false, length = 200)
    private String subjectId;

    @Column(name = "category", nullable = false, length = 100)
    private String category;

    @Column(name = "period_type", nullable = false, length = 32)
    private String periodType;

    @Column(name = "summarized_from", nullable = false)
    private OffsetDateTime summarizedFrom;

    @Column(name = "summarized_to", nullable = false)
    private OffsetDateTime summarizedTo;

    @Lob
    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "version_no", nullable = false)
    private int version;

    @Column(name = "registered_on", nullable = false)
    private OffsetDateTime registeredOn;

    @Column(name = "modified_on", nullable = false)
    private OffsetDateTime modifiedOn;

    public Long getId() { return id; }
    public String getSummaryId() { return summaryId; }
    public void setSummaryId(String summaryId) { this.summaryId = summaryId; }
    public String getSubjectType() { return subjectType; }
    public void setSubjectType(String subjectType) { this.subjectType = subjectType; }
    public String getSubjectId() { return subjectId; }
    public void setSubjectId(String subjectId) { this.subjectId = subjectId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getPeriodType() { return periodType; }
    public void setPeriodType(String periodType) { this.periodType = periodType; }
    public OffsetDateTime getSummarizedFrom() { return summarizedFrom; }
    public void setSummarizedFrom(OffsetDateTime summarizedFrom) { this.summarizedFrom = summarizedFrom; }
    public OffsetDateTime getSummarizedTo() { return summarizedTo; }
    public void setSummarizedTo(OffsetDateTime summarizedTo) { this.summarizedTo = summarizedTo; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public OffsetDateTime getRegisteredOn() { return registeredOn; }
    public void setRegisteredOn(OffsetDateTime registeredOn) { this.registeredOn = registeredOn; }
    public OffsetDateTime getModifiedOn() { return modifiedOn; }
    public void setModifiedOn(OffsetDateTime modifiedOn) { this.modifiedOn = modifiedOn; }
}
