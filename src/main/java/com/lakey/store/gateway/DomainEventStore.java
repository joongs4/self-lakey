package com.lakey.store.gateway;

import com.lakey.model.Profile;
import com.lakey.model.RawEvent;
import com.lakey.model.Timeline;
import com.lakey.store.JsonCodec;
import com.lakey.store.entity.ProfileJpo;
import com.lakey.store.entity.RawEventJpo;
import com.lakey.store.entity.TimelineJpo;
import com.lakey.store.repository.ProfileRepository;
import com.lakey.store.repository.RawEventRepository;
import com.lakey.store.repository.TimelineRepository;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DomainEventStore {

    private final RawEventRepository rawEventRepository;
    private final TimelineRepository timelineRepository;
    private final ProfileRepository profileRepository;
    private final JsonCodec jsonCodec;

    public DomainEventStore(
            RawEventRepository rawEventRepository,
            TimelineRepository timelineRepository,
            ProfileRepository profileRepository,
            JsonCodec jsonCodec
    ) {
        this.rawEventRepository = rawEventRepository;
        this.timelineRepository = timelineRepository;
        this.profileRepository = profileRepository;
        this.jsonCodec = jsonCodec;
    }

    @Transactional
    public boolean saveRawEventIfAbsent(RawEvent rawEvent) {
        Optional<RawEventJpo> existing = rawEventRepository.findBySourceSystemAndEventId(
                rawEvent.sourceSystem(), rawEvent.eventId()
        );
        if (existing.isPresent()) {
            return false;
        }

        RawEventJpo entity = new RawEventJpo();
        entity.setSourceSystem(rawEvent.sourceSystem());
        entity.setEventId(rawEvent.eventId());
        entity.setEventType(rawEvent.eventType());
        entity.setOccurredAt(rawEvent.occurredAt());
        entity.setPayloadJson(jsonCodec.toJson(rawEvent.payload()));
        entity.setMetadataJson(jsonCodec.toJson(rawEvent.metadata()));
        entity.setIngestedAt(rawEvent.ingestedAt());
        entity.setStatus(mapStatus(rawEvent.status()));
        rawEventRepository.save(entity);
        return true;
    }

    @Transactional(readOnly = true)
    public List<PendingRawEventData> findPendingRawEvents(int limit) {
        List<RawEventJpo> entities = rawEventRepository.findByStatusOrderByIngestedAtAsc(
                RawEventJpo.RawStatus.NEW,
                PageRequest.of(0, limit)
        );
        List<PendingRawEventData> out = new ArrayList<>();
        for (RawEventJpo e : entities) {
            out.add(new PendingRawEventData(e.getId(), toDomain(e)));
        }
        return out;
    }

    @Transactional
    public void completeRefinementSuccess(Long rawEventId, List<Timeline> timelines, List<Profile> profiles) {
        saveTimelines(timelines);
        upsertProfiles(profiles);
        rawEventRepository.findById(rawEventId).ifPresent(entity -> {
            entity.setStatus(RawEventJpo.RawStatus.PROCESSED);
            rawEventRepository.save(entity);
        });
    }

    @Transactional
    public void completeRefinementFailure(Long rawEventId, String errorMessage) {
        rawEventRepository.findById(rawEventId).ifPresent(entity -> {
            entity.setStatus(RawEventJpo.RawStatus.FAILED);
            entity.setMetadataJson(appendErrorMetadata(entity.getMetadataJson(), errorMessage));
            rawEventRepository.save(entity);
        });
    }

    @Transactional
    public void completeRefinementSkipped(Long rawEventId, String reason) {
        rawEventRepository.findById(rawEventId).ifPresent(entity -> {
            entity.setStatus(RawEventJpo.RawStatus.SKIPPED);
            entity.setMetadataJson(appendSkipMetadata(entity.getMetadataJson(), reason));
            rawEventRepository.save(entity);
        });
    }

    @Transactional
    public boolean requeueRawEvent(String sourceSystem, String eventId) {
        Optional<RawEventJpo> found = rawEventRepository.findBySourceSystemAndEventId(sourceSystem, eventId);
        if (found.isEmpty()) return false;
        RawEventJpo entity = found.get();
        entity.setStatus(RawEventJpo.RawStatus.NEW);
        rawEventRepository.save(entity);
        return true;
    }

    @Transactional
    public void saveTimelines(List<Timeline> timelines) {
        for (Timeline t : timelines) {
            TimelineJpo entity = new TimelineJpo();
            entity.setTimelineId(t.timelineId());
            entity.setSubjectType(t.subjectType());
            entity.setSubjectId(t.subjectId());
            entity.setCategory(t.category());
            entity.setOccurredAt(t.occurredAt());
            entity.setDescription(t.description());
            entity.setRelatedEntityType(t.relatedEntityType());
            entity.setRelatedEntityId(t.relatedEntityId());
            entity.setSourceSystem(t.sourceSystem());
            entity.setSourceEventIdsJson(jsonCodec.toJson(t.sourceEventIds()));
            timelineRepository.save(entity);
        }
    }

    @Transactional
    public void upsertProfiles(List<Profile> profiles) {
        for (Profile p : profiles) {
            ProfileJpo entity = profileRepository.findByProfileId(p.profileId()).orElseGet(ProfileJpo::new);
            entity.setProfileId(p.profileId());
            entity.setSubjectType(p.subjectType());
            entity.setSubjectId(p.subjectId());
            entity.setCategory(p.category());
            entity.setOccurredAt(p.occurredAt());
            entity.setContentJson(jsonCodec.toJson(p.content()));
            entity.setSourceSystem(p.sourceSystem());
            entity.setSourceEventIdsJson(jsonCodec.toJson(p.sourceEventIds()));
            entity.setUpdatedAt(p.updatedAt());
            profileRepository.save(entity);
        }
    }

    @Transactional(readOnly = true)
    public List<Timeline> findTimelinesBySubjectAsc(String subjectType, String subjectId, int limit) {
        List<TimelineJpo> entities = timelineRepository.findBySubjectTypeAndSubjectIdOrderByOccurredAtAsc(
                subjectType, subjectId, PageRequest.of(0, limit)
        );
        List<Timeline> out = new ArrayList<>();
        for (TimelineJpo e : entities) {
            out.add(toDomain(e));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<Timeline> findTimelinesBySubjectIdsAsc(String subjectType, List<String> subjectIds, int limit) {
        List<TimelineJpo> entities = timelineRepository.findBySubjectTypeAndSubjectIdInOrderByOccurredAtAsc(
                subjectType, subjectIds, PageRequest.of(0, limit)
        );
        List<Timeline> out = new ArrayList<>();
        for (TimelineJpo e : entities) {
            out.add(toDomain(e));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public Optional<Profile> findLatestProfileBySubjectAndCategory(String subjectType, String subjectId, String category) {
        return profileRepository.findFirstBySubjectTypeAndSubjectIdAndCategoryOrderByOccurredAtDesc(
                subjectType, subjectId, category
        ).map(this::toDomain);
    }

    public long rawEventCount() {
        return rawEventRepository.count();
    }

    public long rawEventNewCount() {
        return rawEventRepository.countByStatus(RawEventJpo.RawStatus.NEW);
    }

    public long rawEventProcessedCount() {
        return rawEventRepository.countByStatus(RawEventJpo.RawStatus.PROCESSED);
    }

    public long rawEventFailedCount() {
        return rawEventRepository.countByStatus(RawEventJpo.RawStatus.FAILED);
    }

    public long rawEventSkippedCount() {
        return rawEventRepository.countByStatus(RawEventJpo.RawStatus.SKIPPED);
    }

    public long timelineCount() {
        return timelineRepository.count();
    }

    public long profileCount() {
        return profileRepository.count();
    }

    @Transactional(readOnly = true)
    public List<RawEventData> findRawEvents(int limit, String status) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        List<RawEventJpo> entities;
        if (status == null || status.isBlank()) {
            entities = rawEventRepository.findAllByOrderByIdDesc(PageRequest.of(0, safeLimit));
        } else {
            RawEventJpo.RawStatus s = RawEventJpo.RawStatus.valueOf(status.toUpperCase());
            entities = rawEventRepository.findByStatusOrderByIdDesc(s, PageRequest.of(0, safeLimit));
        }
        List<RawEventData> out = new ArrayList<>();
        for (RawEventJpo e : entities) {
            out.add(new RawEventData(
                    e.getId(),
                    e.getSourceSystem(),
                    e.getEventId(),
                    e.getEventType(),
                    e.getOccurredAt(),
                    e.getIngestedAt(),
                    e.getStatus().name(),
                    jsonCodec.toMap(e.getPayloadJson()),
                    jsonCodec.toMap(e.getMetadataJson())
            ));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<TimelineData> findTimelines(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        List<TimelineJpo> entities = timelineRepository.findAllByOrderByIdDesc(PageRequest.of(0, safeLimit));
        List<TimelineData> out = new ArrayList<>();
        for (TimelineJpo e : entities) {
            out.add(new TimelineData(
                    e.getId(),
                    e.getTimelineId(),
                    e.getSubjectType(),
                    e.getSubjectId(),
                    e.getCategory(),
                    e.getOccurredAt(),
                    e.getDescription(),
                    e.getRelatedEntityType(),
                    e.getRelatedEntityId(),
                    e.getSourceSystem(),
                    jsonCodec.toStringList(e.getSourceEventIdsJson())
            ));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<ProfileData> findProfiles(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        List<ProfileJpo> entities = profileRepository.findAllByOrderByIdDesc(PageRequest.of(0, safeLimit));
        List<ProfileData> out = new ArrayList<>();
        for (ProfileJpo e : entities) {
            out.add(new ProfileData(
                    e.getId(),
                    e.getProfileId(),
                    e.getSubjectType(),
                    e.getSubjectId(),
                    e.getCategory(),
                    e.getOccurredAt(),
                    jsonCodec.toMap(e.getContentJson()),
                    e.getSourceSystem(),
                    jsonCodec.toStringList(e.getSourceEventIdsJson()),
                    e.getUpdatedAt()
            ));
        }
        return out;
    }

    private static RawEventJpo.RawStatus mapStatus(RawEvent.Status status) {
        return switch (status) {
            case NEW -> RawEventJpo.RawStatus.NEW;
            case PROCESSED -> RawEventJpo.RawStatus.PROCESSED;
            case FAILED -> RawEventJpo.RawStatus.FAILED;
            case SKIPPED -> RawEventJpo.RawStatus.SKIPPED;
        };
    }

    private RawEvent toDomain(RawEventJpo e) {
        return new RawEvent(
                e.getSourceSystem(),
                e.getEventId(),
                e.getEventType(),
                e.getOccurredAt(),
                jsonCodec.toMap(e.getPayloadJson()),
                jsonCodec.toMap(e.getMetadataJson()),
                e.getIngestedAt(),
                switch (e.getStatus()) {
                    case NEW -> RawEvent.Status.NEW;
                    case PROCESSED -> RawEvent.Status.PROCESSED;
                    case FAILED -> RawEvent.Status.FAILED;
                    case SKIPPED -> RawEvent.Status.SKIPPED;
                }
        );
    }

    private Profile toDomain(ProfileJpo e) {
        return new Profile(
                e.getProfileId(),
                e.getSubjectType(),
                e.getSubjectId(),
                e.getCategory(),
                e.getOccurredAt(),
                jsonCodec.toMap(e.getContentJson()),
                e.getSourceSystem(),
                jsonCodec.toStringList(e.getSourceEventIdsJson()),
                e.getUpdatedAt()
        );
    }

    private Timeline toDomain(TimelineJpo e) {
        return new Timeline(
                e.getTimelineId(),
                e.getSubjectType(),
                e.getSubjectId(),
                e.getCategory(),
                e.getOccurredAt(),
                e.getDescription(),
                e.getRelatedEntityType(),
                e.getRelatedEntityId(),
                e.getSourceSystem(),
                jsonCodec.toStringList(e.getSourceEventIdsJson())
        );
    }

    private String appendErrorMetadata(String metadataJson, String error) {
        Map<String, Object> metadata = jsonCodec.toMap(metadataJson);
        Map<String, Object> writable = new java.util.HashMap<>(metadata);
        writable.put("refinerError", error == null ? "unknown" : error);
        writable.put("refinerErrorAt", OffsetDateTime.now().toString());
        return jsonCodec.toJson(writable);
    }

    private String appendSkipMetadata(String metadataJson, String reason) {
        Map<String, Object> metadata = jsonCodec.toMap(metadataJson);
        Map<String, Object> writable = new java.util.HashMap<>(metadata);
        writable.put("refinerSkippedReason", reason == null ? "not-target-event" : reason);
        writable.put("refinerSkippedAt", OffsetDateTime.now().toString());
        return jsonCodec.toJson(writable);
    }

    public record PendingRawEventData(
            Long rawEventDbId,
            RawEvent rawEvent
    ) {
    }

    public record RawEventData(
            Long id,
            String sourceSystem,
            String eventId,
            String eventType,
            OffsetDateTime occurredAt,
            OffsetDateTime ingestedAt,
            String status,
            Map<String, Object> payload,
            Map<String, Object> metadata
    ) {
    }

    public record TimelineData(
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

    public record ProfileData(
            Long id,
            String profileId,
            String subjectType,
            String subjectId,
            String category,
            OffsetDateTime occurredAt,
            Map<String, Object> content,
            String sourceSystem,
            List<String> sourceEventIds,
            OffsetDateTime updatedAt
    ) {
    }
}
