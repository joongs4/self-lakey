package com.lakey.brain;

import com.lakey.model.Timeline;
import com.lakey.model.TimelineSummary;
import com.lakey.model.analysis.TimelineSummaryJob;
import com.lakey.store.gateway.DomainEventStore;
import com.lakey.store.gateway.TimelineSummaryJobStore;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TimelineSummaryJobService {

    private static final int SUMMARY_TIMELINE_LIMIT = 2000;

    private final TimelineSummaryJobStore timelineSummaryJobStore;
    private final DomainEventStore domainEventStore;
    private final AtomicBoolean workerLock = new AtomicBoolean(false);

    public TimelineSummaryJobService(
            TimelineSummaryJobStore timelineSummaryJobStore,
            DomainEventStore domainEventStore
    ) {
        this.timelineSummaryJobStore = timelineSummaryJobStore;
        this.domainEventStore = domainEventStore;
    }

    @Transactional
    public TimelineSummaryJob create(
            String subjectType,
            String subjectId,
            String category,
            String periodType,
            String schedule
    ) {
        String normalizedSubjectType = normalizeRequired(subjectType, "subjectType");
        String normalizedSubjectId = normalizeRequired(subjectId, "subjectId");
        String normalizedCategory = normalizeRequired(category, "category");
        String normalizedPeriodType = normalizePeriodType(periodType);
        String normalizedSchedule = normalizeSchedule(schedule);

        if (timelineSummaryJobStore.existsActiveJobByScope(
                normalizedSubjectType,
                normalizedSubjectId,
                normalizedCategory,
                normalizedPeriodType
        )) {
            throw new IllegalStateException("an ACTIVE timeline summary job already exists for the same scope");
        }

        OffsetDateTime now = OffsetDateTime.now();
        TimelineSummaryJob job = new TimelineSummaryJob();
        job.setJobId("tsj_" + UUID.randomUUID());
        job.setSubjectType(normalizedSubjectType);
        job.setSubjectId(normalizedSubjectId);
        job.setCategory(normalizedCategory);
        job.setPeriodType(normalizedPeriodType);
        job.setSchedule(normalizedSchedule);
        job.setStatus(TimelineSummaryJob.Status.ACTIVE);
        job.setRegisteredOn(now);
        job.setModifiedOn(now);
        return timelineSummaryJobStore.save(job);
    }

    @Transactional(readOnly = true)
    public TimelineSummaryJob getByJobId(String jobId) {
        return timelineSummaryJobStore.getByJobId(jobId);
    }

    @Transactional(readOnly = true)
    public List<TimelineSummaryJob> list(String status) {
        if (status == null || status.isBlank()) {
            return timelineSummaryJobStore.findByStatus(null);
        }
        TimelineSummaryJob.Status s = TimelineSummaryJob.Status.valueOf(status.trim().toUpperCase());
        return timelineSummaryJobStore.findByStatus(s);
    }

    @Transactional
    public TimelineSummaryJob pause(String jobId) {
        TimelineSummaryJob job = timelineSummaryJobStore.getByJobId(jobId);
        if (job.getStatus() != TimelineSummaryJob.Status.ACTIVE) {
            throw new IllegalStateException("only ACTIVE job can be paused");
        }
        job.setStatus(TimelineSummaryJob.Status.PAUSED);
        job.setModifiedOn(OffsetDateTime.now());
        return timelineSummaryJobStore.save(job);
    }

    @Transactional
    public TimelineSummaryJob resume(String jobId) {
        TimelineSummaryJob job = timelineSummaryJobStore.getByJobId(jobId);
        if (job.getStatus() != TimelineSummaryJob.Status.PAUSED) {
            throw new IllegalStateException("only PAUSED job can be resumed");
        }

        if (timelineSummaryJobStore.existsActiveJobByScope(
                job.getSubjectType(),
                job.getSubjectId(),
                job.getCategory(),
                job.getPeriodType()
        )) {
            throw new IllegalStateException("another ACTIVE timeline summary job already exists for the same scope");
        }

        job.setStatus(TimelineSummaryJob.Status.ACTIVE);
        job.setModifiedOn(OffsetDateTime.now());
        return timelineSummaryJobStore.save(job);
    }

    @Scheduled(fixedDelayString = "${lakey.timeline-summary.worker.fixed-delay-ms:60000}")
    public void processActiveJobs() {
        if (!workerLock.compareAndSet(false, true)) {
            return;
        }
        try {
            OffsetDateTime now = OffsetDateTime.now();
            List<TimelineSummaryJob> activeJobs = timelineSummaryJobStore.findActiveJobs();
            for (TimelineSummaryJob job : activeJobs) {
                runOne(job, now);
            }
        } finally {
            workerLock.set(false);
        }
    }

    @Transactional
    public RunOnceResult runOnce(String jobId) {
        TimelineSummaryJob job = timelineSummaryJobStore.getByJobId(jobId);
        OffsetDateTime now = OffsetDateTime.now();
        return runOne(job, now);
    }

    private RunOnceResult runOne(TimelineSummaryJob job, OffsetDateTime now) {
        Window window = resolvePreviousClosedWindow(job.getPeriodType(), now);

        List<Timeline> timelines = domainEventStore.findTimelinesBySubjectAndCategoryAndRangeAsc(
                job.getSubjectType(),
                job.getSubjectId(),
                job.getCategory(),
                window.from(),
                window.to(),
                SUMMARY_TIMELINE_LIMIT
        );

        var existing = domainEventStore.findTimelineSummaryByScope(
                job.getSubjectType(),
                job.getSubjectId(),
                job.getCategory(),
                job.getPeriodType(),
                window.from(),
                window.to()
        );

        if (timelines.isEmpty() && existing.isEmpty()) {
            return new RunOnceResult(
                    job.getJobId(),
                    false,
                    "no timeline in target window",
                    window.from(),
                    window.to(),
                    null
            );
        }

        String description = buildSummaryDescription(job, timelines, window);
        int nextVersion = existing.map(e -> e.description().equals(description) ? e.version() : e.version() + 1)
                .orElse(1);

        if (existing.isPresent() && existing.get().description().equals(description)) {
            return new RunOnceResult(
                    job.getJobId(),
                    false,
                    "already up-to-date",
                    window.from(),
                    window.to(),
                    existing.get().summaryId()
            );
        }

        OffsetDateTime timestamp = OffsetDateTime.now();
        TimelineSummary summary = new TimelineSummary(
                existing.map(DomainEventStore.TimelineSummaryData::summaryId).orElse("ts_" + UUID.randomUUID()),
                job.getSubjectType(),
                job.getSubjectId(),
                job.getCategory(),
                job.getPeriodType(),
                window.from(),
                window.to(),
                description,
                nextVersion,
                existing.map(DomainEventStore.TimelineSummaryData::registeredOn).orElse(timestamp),
                timestamp
        );

        domainEventStore.upsertTimelineSummaries(List.of(summary));
        return new RunOnceResult(
                job.getJobId(),
                true,
                "summary upserted",
                window.from(),
                window.to(),
                summary.summaryId()
        );
    }

    private static String buildSummaryDescription(TimelineSummaryJob job, List<Timeline> timelines, Window window) {
        if (timelines.isEmpty()) {
            return "기간 내 이벤트 없음";
        }

        List<Timeline> sorted = new ArrayList<>(timelines);
        sorted.sort(Comparator.comparing(Timeline::occurredAt).thenComparing(Timeline::timelineId));

        Map<LocalDate, List<Timeline>> byDate = new LinkedHashMap<>();
        for (Timeline t : sorted) {
            byDate.computeIfAbsent(t.occurredAt().toLocalDate(), ignored -> new ArrayList<>()).add(t);
        }

        StringBuilder out = new StringBuilder();
        out.append("[SUMMARY] ")
                .append(job.getSubjectType()).append(":").append(job.getSubjectId())
                .append(" category=").append(job.getCategory())
                .append(" periodType=").append(job.getPeriodType())
                .append(" range=").append(window.from()).append("~").append(window.to())
                .append(" events=").append(sorted.size())
                .append("\n");

        int lineCount = 0;
        for (Map.Entry<LocalDate, List<Timeline>> entry : byDate.entrySet()) {
            out.append("# ").append(entry.getKey()).append("\n");
            for (Timeline t : entry.getValue()) {
                out.append("- [")
                        .append(resolveType(t)).append(":")
                        .append(resolveId(t)).append("]")
                        .append(t.description())
                        .append("\n");
                lineCount++;
                if (lineCount >= 120) {
                    out.append("- ... (truncated)");
                    return out.toString().trim();
                }
            }
        }
        return out.toString().trim();
    }

    private static String resolveType(Timeline t) {
        if (t.relatedEntityType() == null || t.relatedEntityType().isBlank()) {
            return t.category();
        }
        return t.relatedEntityType();
    }

    private static String resolveId(Timeline t) {
        if (t.relatedEntityId() == null || t.relatedEntityId().isBlank()) {
            return t.subjectId();
        }
        return t.relatedEntityId();
    }

    private static Window resolvePreviousClosedWindow(String periodType, OffsetDateTime now) {
        return switch (normalizePeriodType(periodType)) {
            case "WEEKLY" -> {
                OffsetDateTime thisWeekStart = startOfWeek(now);
                yield new Window(thisWeekStart.minusWeeks(1), thisWeekStart);
            }
            case "MONTHLY" -> {
                OffsetDateTime thisMonthStart = startOfMonth(now);
                yield new Window(thisMonthStart.minusMonths(1), thisMonthStart);
            }
            default -> throw new IllegalArgumentException("unsupported periodType. use WEEKLY|MONTHLY");
        };
    }

    private static OffsetDateTime startOfWeek(OffsetDateTime now) {
        LocalDate monday = now.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return OffsetDateTime.of(monday, LocalTime.MIDNIGHT, now.getOffset());
    }

    private static OffsetDateTime startOfMonth(OffsetDateTime now) {
        LocalDate firstDay = now.toLocalDate().withDayOfMonth(1);
        return OffsetDateTime.of(firstDay, LocalTime.MIDNIGHT, now.getOffset());
    }

    private static String normalizeRequired(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        return value.trim();
    }

    private static String normalizeSchedule(String schedule) {
        if (schedule == null || schedule.isBlank()) {
            return "DEFAULT";
        }
        return schedule.trim();
    }

    private static String normalizePeriodType(String periodType) {
        if (periodType == null || periodType.isBlank()) {
            throw new IllegalArgumentException("periodType is required");
        }
        String normalized = periodType.trim().toUpperCase();
        if (!"WEEKLY".equals(normalized) && !"MONTHLY".equals(normalized)) {
            throw new IllegalArgumentException("unsupported periodType. use WEEKLY|MONTHLY");
        }
        return normalized;
    }

    private record Window(
            OffsetDateTime from,
            OffsetDateTime to
    ) {
    }

    public record RunOnceResult(
            String jobId,
            boolean updated,
            String message,
            OffsetDateTime summarizedFrom,
            OffsetDateTime summarizedTo,
            String summaryId
    ) {
    }
}
