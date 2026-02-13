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
        name = "timelines",
        uniqueConstraints = @UniqueConstraint(name = "uk_timeline_id", columnNames = {"timeline_id"})
)
public class TimelineJpo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "timeline_id", nullable = false, length = 200)
    private String timelineId;

    @Column(name = "subject_type", nullable = false, length = 100)
    private String subjectType;

    @Column(name = "subject_id", nullable = false, length = 200)
    private String subjectId;

    @Column(name = "category", nullable = false, length = 100)
    private String category;

    @Column(name = "occurred_at", nullable = false)
    private OffsetDateTime occurredAt;

    @Lob
    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "related_entity_type", length = 100)
    private String relatedEntityType;

    @Column(name = "related_entity_id", length = 200)
    private String relatedEntityId;

    @Column(name = "source_system", nullable = false, length = 100)
    private String sourceSystem;

    @Lob
    @Column(name = "source_event_ids_json", nullable = false)
    private String sourceEventIdsJson;

    public Long getId() { return id; }
    public String getTimelineId() { return timelineId; }
    public void setTimelineId(String timelineId) { this.timelineId = timelineId; }
    public String getSubjectType() { return subjectType; }
    public void setSubjectType(String subjectType) { this.subjectType = subjectType; }
    public String getSubjectId() { return subjectId; }
    public void setSubjectId(String subjectId) { this.subjectId = subjectId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public OffsetDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(OffsetDateTime occurredAt) { this.occurredAt = occurredAt; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getRelatedEntityType() { return relatedEntityType; }
    public void setRelatedEntityType(String relatedEntityType) { this.relatedEntityType = relatedEntityType; }
    public String getRelatedEntityId() { return relatedEntityId; }
    public void setRelatedEntityId(String relatedEntityId) { this.relatedEntityId = relatedEntityId; }
    public String getSourceSystem() { return sourceSystem; }
    public void setSourceSystem(String sourceSystem) { this.sourceSystem = sourceSystem; }
    public String getSourceEventIdsJson() { return sourceEventIdsJson; }
    public void setSourceEventIdsJson(String sourceEventIdsJson) { this.sourceEventIdsJson = sourceEventIdsJson; }
}
