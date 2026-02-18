package com.lakey.store;

import com.lakey.model.Profile;
import com.lakey.model.RawEvent;
import com.lakey.model.Timeline;
import com.lakey.model.TimelineSummary;
import com.lakey.store.gateway.DomainEventStore;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DomainEventService {

    private final DomainEventStore domainEventStore;

    public DomainEventService(DomainEventStore domainEventStore) {
        this.domainEventStore = domainEventStore;
    }

    public boolean saveRawEventIfAbsent(RawEvent rawEvent) {
        return domainEventStore.saveRawEventIfAbsent(rawEvent);
    }

    public List<PendingRawEvent> findPendingRawEvents(int limit) {
        return domainEventStore.findPendingRawEvents(limit).stream()
                .map(d -> new PendingRawEvent(d.rawEventDbId(), d.rawEvent()))
                .toList();
    }

    public void completeRefinementSuccess(Long rawEventId, List<Timeline> timelines, List<Profile> profiles) {
        domainEventStore.completeRefinementSuccess(rawEventId, timelines, profiles);
    }

    public void completeRefinementFailure(Long rawEventId, String errorMessage) {
        domainEventStore.completeRefinementFailure(rawEventId, errorMessage);
    }

    public void completeRefinementSkipped(Long rawEventId, String reason) {
        domainEventStore.completeRefinementSkipped(rawEventId, reason);
    }

    public boolean requeueRawEvent(String sourceSystem, String eventId) {
        return domainEventStore.requeueRawEvent(sourceSystem, eventId);
    }

    public void saveTimelines(List<Timeline> timelines) {
        domainEventStore.saveTimelines(timelines);
    }

    public void upsertProfiles(List<Profile> profiles) {
        domainEventStore.upsertProfiles(profiles);
    }

    public void upsertTimelineSummaries(List<TimelineSummary> summaries) {
        domainEventStore.upsertTimelineSummaries(summaries);
    }

    public long rawEventCount() {
        return domainEventStore.rawEventCount();
    }

    public long rawEventNewCount() {
        return domainEventStore.rawEventNewCount();
    }

    public long rawEventProcessedCount() {
        return domainEventStore.rawEventProcessedCount();
    }

    public long rawEventFailedCount() {
        return domainEventStore.rawEventFailedCount();
    }

    public long rawEventSkippedCount() {
        return domainEventStore.rawEventSkippedCount();
    }

    public long timelineCount() {
        return domainEventStore.timelineCount();
    }

    public long profileCount() {
        return domainEventStore.profileCount();
    }

    public long timelineSummaryCount() {
        return domainEventStore.timelineSummaryCount();
    }

    public List<RawEventView> getRawEvents(int limit, String status) {
        return domainEventStore.findRawEvents(limit, status).stream()
                .map(d -> new RawEventView(
                        d.id(),
                        d.sourceSystem(),
                        d.eventId(),
                        d.eventType(),
                        d.occurredAt(),
                        d.ingestedAt(),
                        d.status(),
                        d.payload(),
                        d.metadata()
                ))
                .toList();
    }

    public List<TimelineView> getTimelines(int limit) {
        return domainEventStore.findTimelines(limit).stream()
                .map(d -> new TimelineView(
                        d.id(),
                        d.timelineId(),
                        d.subjectType(),
                        d.subjectId(),
                        d.category(),
                        d.occurredAt(),
                        d.description(),
                        d.relatedEntityType(),
                        d.relatedEntityId(),
                        d.sourceSystem(),
                        d.sourceEventIds()
                ))
                .toList();
    }

    public List<ProfileView> getProfiles(int limit) {
        return domainEventStore.findProfiles(limit).stream()
                .map(d -> new ProfileView(
                        d.id(),
                        d.profileId(),
                        d.subjectType(),
                        d.subjectId(),
                        d.category(),
                        d.occurredAt(),
                        d.content(),
                        d.sourceSystem(),
                        d.sourceEventIds(),
                        d.updatedAt()
                ))
                .toList();
    }

    public List<TimelineSummaryView> getTimelineSummaries(int limit) {
        return domainEventStore.findTimelineSummaries(limit).stream()
                .map(d -> new TimelineSummaryView(
                        d.id(),
                        d.summaryId(),
                        d.subjectType(),
                        d.subjectId(),
                        d.category(),
                        d.periodType(),
                        d.summarizedFrom(),
                        d.summarizedTo(),
                        d.description(),
                        d.version(),
                        d.registeredOn(),
                        d.modifiedOn()
                ))
                .toList();
    }

    public List<TimelineSummaryView> getTimelineSummariesByIds(List<Long> ids) {
        return domainEventStore.findTimelineSummariesByIds(ids).stream()
                .map(d -> new TimelineSummaryView(
                        d.id(),
                        d.summaryId(),
                        d.subjectType(),
                        d.subjectId(),
                        d.category(),
                        d.periodType(),
                        d.summarizedFrom(),
                        d.summarizedTo(),
                        d.description(),
                        d.version(),
                        d.registeredOn(),
                        d.modifiedOn()
                ))
                .toList();
    }

    public record PendingRawEvent(
            Long rawEventDbId,
            RawEvent rawEvent
    ) {
    }

    public record RawEventView(
            Long id,
            String sourceSystem,
            String eventId,
            String eventType,
            OffsetDateTime occurredAt,
            OffsetDateTime ingestedAt,
            String status,
            java.util.Map<String, Object> payload,
            java.util.Map<String, Object> metadata
    ) {
    }

    public record TimelineView(
            Long id,
            String timelineId,
            String subjectType,
            String subjectId,
            String category,
            OffsetDateTime occurredAt,
            String description,
            String relatedEntityType,
            String relatedEntityId,
            String sourceSystem,
            List<String> sourceEventIds
    ) {
    }

    public record ProfileView(
            Long id,
            String profileId,
            String subjectType,
            String subjectId,
            String category,
            OffsetDateTime occurredAt,
            java.util.Map<String, Object> content,
            String sourceSystem,
            List<String> sourceEventIds,
            OffsetDateTime updatedAt
    ) {
    }

    public record TimelineSummaryView(
            Long id,
            String summaryId,
            String subjectType,
            String subjectId,
            String category,
            String periodType,
            OffsetDateTime summarizedFrom,
            OffsetDateTime summarizedTo,
            String description,
            int version,
            OffsetDateTime registeredOn,
            OffsetDateTime modifiedOn
    ) {
    }

}
