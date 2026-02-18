package com.lakey.brain;

import com.lakey.model.Profile;
import com.lakey.model.Timeline;
import com.lakey.model.analysis.AnalysisJob;
import com.lakey.store.JsonCodec;
import com.lakey.store.gateway.DomainEventStore;
import com.lakey.store.gateway.DomainEventStore.TimelineSummaryCoverageData;
import com.lakey.refiner.ConversionResult;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class BrainService {

    private static final Logger log = LoggerFactory.getLogger(BrainService.class);
    public static final String TYPE_DAILY_SCRUM_TOPIC = "DAILY_SCRUM_TOPIC_PROPOSAL";
    public static final String TYPE_MEMBER_STATUS_SUMMARY = "MEMBER_STATUS_SUMMARY";
    private static final int DEFAULT_CONTEXT_TIMELINE_LIMIT = 200;
    private static final int DEFAULT_RAW_TIMELINE_FALLBACK_LIMIT = 2000;

    private final DomainEventStore domainEventStore;
    private final TimelineSummaryCoverageSelector timelineSummaryCoverageSelector;
    private final JsonCodec jsonCodec;

    public BrainService(
            DomainEventStore domainEventStore,
            TimelineSummaryCoverageSelector timelineSummaryCoverageSelector,
            JsonCodec jsonCodec
    ) {
        this.domainEventStore = domainEventStore;
        this.timelineSummaryCoverageSelector = timelineSummaryCoverageSelector;
        this.jsonCodec = jsonCodec;
    }

    // v1 스켈레톤: 실제 분석/검증 오케스트레이션은 후속 단계에서 연결.
    public String analyze(ConversionResult conversionResult) {
        int t = conversionResult.timelines().size();
        int p = conversionResult.profiles().size();
        int e = conversionResult.errors().size();
        return "brain-received timelines=%d profiles=%d errors=%d".formatted(t, p, e);
    }

    public AnalysisRunOutput runAnalysis(AnalysisJob job) {
        return runAnalysisInternal(job, null);
    }

    public AnalysisRunOutput runAnalysisForTarget(AnalysisJob job, String subjectId) {
        return runAnalysisInternal(job, subjectId);
    }

    private AnalysisRunOutput runAnalysisInternal(AnalysisJob job, String subjectId) {
        String analysisType = normalizeType(job.getAnalysisType());
        Map<String, Object> scope = new LinkedHashMap<>(jsonCodec.toMap(job.getInputScopeJson()));
        if (job.getSubjectType() != null && !job.getSubjectType().isBlank()) {
            scope.put("subjectType", job.getSubjectType());
        }
        if (subjectId != null && !subjectId.isBlank()) {
            scope.put("subjectId", subjectId);
            scope.put("subjectIds", List.of(subjectId));
            scope.put("memberIds", List.of(subjectId));
            scope.put("teamId", subjectId);
        } else if (job.getSubjectIds() != null && !job.getSubjectIds().isEmpty()) {
            scope.put("subjectIds", job.getSubjectIds());
            scope.put("memberIds", job.getSubjectIds());
        }

        String prompt = switch (analysisType) {
            case TYPE_DAILY_SCRUM_TOPIC -> buildDailyScrumTopicPrompt(job, scope);
            case TYPE_MEMBER_STATUS_SUMMARY -> buildMemberStatusSummaryPrompt(job, scope);
            default -> buildGenericPrompt(job, scope);
        };

        log.info("FINAL_PROMPT jobId={} analysisType={} subjectId={}\n{}", job.getJobId(), analysisType, subjectId, prompt);
        String result = "analysis-completed(type=%s): %s".formatted(analysisType, job.getGoal());
        return new AnalysisRunOutput(prompt, result);
    }

    private String buildDailyScrumTopicPrompt(AnalysisJob job, Map<String, Object> scope) {
        String teamId = asString(scope.getOrDefault("teamId", "AB_DEV_001"));
        OffsetDateTime analysisRangeEndAt = parseDateTime(scope.get("analysisRangeEndAt"), OffsetDateTime.now());
        OffsetDateTime analysisRangeStartAt = parseDateTime(scope.get("analysisRangeStartAt"), analysisRangeEndAt.minusDays(90));
        List<String> summaryPeriodTypePriority = asStringList(scope.get("summaryPeriodTypePriority"));

        String timelineContext = buildTimelineContext(
                "ScrumTeam",
                teamId,
                analysisRangeStartAt,
                analysisRangeEndAt,
                summaryPeriodTypePriority
        );

        return """
                ### [Role] 너는 AngryBird 프로젝트의 PM이야. PM의 입장으로 질의에 대답해줘
                ### [Instruction]
                - Timeline을 바탕으로 답변하고 모르는 내용은 모른다고 해줘
                - 한국어로 대답해
                ### [CONTEXT]
                %s
                ### [QUESTION]
                오늘 데일리 스크럼에서 논의할 핵심 토픽 5개를 우선순위 순서로 제안해줘. 각 토픽의 근거 Timeline을 함께 제시해줘.
                """.formatted(timelineContext);
    }

    private String buildMemberStatusSummaryPrompt(AnalysisJob job, Map<String, Object> scope) {
        String subjectType = asString(scope.getOrDefault("subjectType", "Member"));
        String singleSubjectId = asString(scope.get("subjectId"));
        List<String> memberIds = asStringList(scope.get("memberIds"));
        if (!singleSubjectId.isBlank()) {
            memberIds = List.of(singleSubjectId);
        }
        if (memberIds.isEmpty()) {
            memberIds = List.of("CS_1", "MH_1", "JH_1");
        }

        OffsetDateTime analysisRangeEndAt = parseDateTime(scope.get("analysisRangeEndAt"), OffsetDateTime.now());
        OffsetDateTime analysisRangeStartAt = parseDateTime(scope.get("analysisRangeStartAt"), analysisRangeEndAt.minusDays(90));
        List<String> summaryPeriodTypePriority = asStringList(scope.get("summaryPeriodTypePriority"));

        List<Timeline> memberTimelines = new ArrayList<>();
        StringBuilder contextBuilder = new StringBuilder();
        for (String memberId : memberIds) {
            String oneContext = buildTimelineContext(
                    subjectType,
                    memberId,
                    analysisRangeStartAt,
                    analysisRangeEndAt,
                    summaryPeriodTypePriority
            );
            if (!oneContext.isBlank()) {
                contextBuilder.append("## memberId=").append(memberId).append("\n")
                        .append(oneContext).append("\n\n");
            }
            memberTimelines.addAll(domainEventStore.findTimelinesBySubjectAsc(subjectType, memberId, DEFAULT_CONTEXT_TIMELINE_LIMIT));
        }
        String memberTimelineContext = contextBuilder.isEmpty()
                ? formatTimelineContextByDate(memberTimelines)
                : contextBuilder.toString().trim();

        Map<String, String> latestWork = new LinkedHashMap<>();
        for (Timeline t : memberTimelines) {
            if (!"Work".equalsIgnoreCase(t.category())) continue;
            latestWork.put(t.subjectId(), t.description());
        }

        StringBuilder memberContext = new StringBuilder();
        for (String memberId : memberIds) {
            Profile attendance = domainEventStore
                    .findLatestProfileBySubjectAndCategory(subjectType, memberId, "Attendance")
                    .orElse(null);
            String attendanceText = "UNKNOWN";
            if (attendance != null) {
                attendanceText = asString(attendance.content().getOrDefault("attendanceStatus", "UNKNOWN"));
            }
            String workText = latestWork.getOrDefault(memberId, "최근 Work 이벤트 없음");
            memberContext.append("- memberId=").append(memberId)
                    .append(", attendance=").append(attendanceText)
                    .append(", latestWork=").append(workText)
                    .append("\n");
        }

        return """
                ### [Role] 너는 AngryBird 프로젝트의 PM이야. PM의 입장으로 질의에 대답해줘
                ### [Instruction]
                - Timeline을 바탕으로 답변하고 모르는 내용은 모른다고 해줘
                - 한국어로 대답해
                ### [CONTEXT]
                %s

                [MEMBER_SNAPSHOT]
                %s

                ### [QUESTION]
                직원별 근태 및 업무 기반 상태를 요약하고, 각 직원의 위험도(LOW/MEDIUM/HIGH)와 근거를 제시해줘.
                """.formatted(memberTimelineContext, memberContext);
    }

    private String buildGenericPrompt(AnalysisJob job, Map<String, Object> scope) {
        return """
                [ROLE]
                너는 분석 AI야.

                [TASK]
                goal을 기준으로 현재 컨텍스트를 요약해줘.

                [INPUT]
                - jobId: %s
                - goal: %s
                - analysisType: %s
                - inputScope: %s
                """.formatted(job.getJobId(), job.getGoal(), job.getAnalysisType(), scope);
    }

    private static String normalizeType(String type) {
        if (type == null || type.isBlank()) return "GENERIC";
        return type.trim().toUpperCase();
    }

    private static String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static OffsetDateTime parseDateTime(Object value, OffsetDateTime defaultValue) {
        if (value == null) return defaultValue;
        String s = String.valueOf(value).trim();
        if (s.isBlank()) return defaultValue;
        try {
            return OffsetDateTime.parse(s);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private static List<String> asStringList(Object value) {
        if (value instanceof List<?> l) {
            List<String> out = new ArrayList<>();
            for (Object o : l) {
                out.add(String.valueOf(o));
            }
            return out;
        }
        return List.of();
    }

    private static String formatTimelineContextByDate(List<Timeline> timelines) {
        if (timelines == null || timelines.isEmpty()) {
            return "# (no timeline)";
        }

        List<Timeline> sorted = new ArrayList<>(timelines);
        sorted.sort(Comparator.comparing(Timeline::occurredAt).thenComparing(Timeline::timelineId));

        Map<String, List<Timeline>> byDate = new LinkedHashMap<>();
        for (Timeline t : sorted) {
            String dateKey = String.valueOf(t.occurredAt().toLocalDate());
            byDate.computeIfAbsent(dateKey, k -> new ArrayList<>()).add(t);
        }

        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, List<Timeline>> e : byDate.entrySet()) {
            out.append("# ").append(e.getKey()).append("\n");
            for (Timeline t : e.getValue()) {
                out.append(buildContextLine(t)).append("\n");
            }
        }
        return out.toString().trim();
    }

    private static String buildContextLine(Timeline t) {
        String type = (t.relatedEntityType() == null || t.relatedEntityType().isBlank())
                ? t.category()
                : t.relatedEntityType();
        String id = (t.relatedEntityId() == null || t.relatedEntityId().isBlank())
                ? t.subjectId()
                : t.relatedEntityId();
        return "[%s:%s]%s".formatted(type, id, t.description());
    }

    private String buildTimelineContext(
            String subjectType,
            String subjectId,
            OffsetDateTime from,
            OffsetDateTime to,
            List<String> summaryPeriodTypePriority
    ) {
        if (from == null || to == null || !from.isBefore(to)) {
            List<Timeline> timelines = domainEventStore.findTimelinesBySubjectAsc(subjectType, subjectId, DEFAULT_CONTEXT_TIMELINE_LIMIT);
            return formatTimelineContextByDate(timelines);
        }

        List<TimelineSummaryCoverageData> coverageData =
                domainEventStore.findTimelineSummaryCoverageBySubject(subjectType, subjectId, from, to);
        List<TimelineSummaryCoverageSelector.TimelineSummaryCoverageEntry> entries = coverageData.stream()
                .map(d -> new TimelineSummaryCoverageSelector.TimelineSummaryCoverageEntry(
                        d.id(),
                        d.periodType(),
                        d.summarizedFrom(),
                        d.summarizedTo()
                ))
                .toList();

        TimelineSummaryCoverageSelector.SelectionResult selection =
                timelineSummaryCoverageSelector.select(entries, from, to, summaryPeriodTypePriority);
        String summaryContext = formatSummaryContext(domainEventStore.findTimelineSummariesByIds(selection.summaryIds()));

        List<Timeline> rawTimelines = new ArrayList<>();
        int remainingLimit = DEFAULT_RAW_TIMELINE_FALLBACK_LIMIT;
        for (TimelineSummaryCoverageSelector.TimeInterval interval : selection.uncoveredIntervals()) {
            if (remainingLimit <= 0) {
                break;
            }
            List<Timeline> chunk = domainEventStore.findTimelinesBySubjectAndRangeAsc(
                    subjectType,
                    subjectId,
                    interval.from(),
                    interval.to(),
                    remainingLimit
            );
            rawTimelines.addAll(chunk);
            remainingLimit = Math.max(0, remainingLimit - chunk.size());
        }
        String rawContext = formatTimelineContextByDate(rawTimelines);

        if (summaryContext.isBlank()) {
            return rawContext;
        }
        if (rawTimelines.isEmpty()) {
            return summaryContext;
        }
        return """
                %s

                # RAW_TIMELINE
                %s
                """.formatted(summaryContext, rawContext);
    }

    private static String formatSummaryContext(List<DomainEventStore.TimelineSummaryData> summaries) {
        if (summaries == null || summaries.isEmpty()) {
            return "";
        }
        List<DomainEventStore.TimelineSummaryData> sorted = new ArrayList<>(summaries);
        sorted.sort(Comparator.comparing(DomainEventStore.TimelineSummaryData::summarizedFrom)
                .thenComparing(DomainEventStore.TimelineSummaryData::summarizedTo));

        StringBuilder out = new StringBuilder("# TIMELINE_SUMMARY\n");
        for (DomainEventStore.TimelineSummaryData s : sorted) {
            out.append("- [")
                    .append(s.periodType())
                    .append(" ")
                    .append(s.summarizedFrom())
                    .append(" ~ ")
                    .append(s.summarizedTo())
                    .append("] ")
                    .append(s.description())
                    .append("\n");
        }
        return out.toString().trim();
    }

    public record AnalysisRunOutput(
            String prompt,
            String resultText
    ) {
    }
}
