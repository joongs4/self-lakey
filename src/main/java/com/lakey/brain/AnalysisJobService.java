package com.lakey.brain;

import com.lakey.model.analysis.AnalysisJob;
import com.lakey.model.analysis.AnalysisJobExecution;
import com.lakey.store.JsonCodec;
import com.lakey.store.gateway.AnalysisJobStore;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalysisJobService {

    private final AnalysisJobStore analysisJobStore;
    private final JsonCodec jsonCodec;
    private final BrainService brainService;
    private final AtomicBoolean workerLock = new AtomicBoolean(false);

    public AnalysisJobService(
            AnalysisJobStore analysisJobStore,
            JsonCodec jsonCodec,
            BrainService brainService
    ) {
        this.analysisJobStore = analysisJobStore;
        this.jsonCodec = jsonCodec;
        this.brainService = brainService;
    }

    @Transactional
    public AnalysisJob enqueue(
            String requestedBy,
            String goal,
            String analysisType,
            String subjectType,
            List<String> subjectIds,
            Map<String, Object> inputScope,
            Integer maxRetries,
            String executionMode,
            Integer intervalSeconds
    ) {
        OffsetDateTime now = OffsetDateTime.now();
        AnalysisJob.ExecutionMode mode = normalizeExecutionMode(executionMode);
        Integer normalizedIntervalSeconds = normalizeIntervalSeconds(mode, intervalSeconds);

        AnalysisJob job = new AnalysisJob();
        job.setJobId("job_" + UUID.randomUUID());
        job.setRequestedBy(requestedBy);
        job.setGoal(goal);
        job.setAnalysisType(normalizeAnalysisType(analysisType));
        job.setSubjectType(subjectType);
        job.setSubjectIds(normalizeSubjectIds(subjectIds));
        job.setInputScopeJson(jsonCodec.toJson(inputScope == null ? Map.of() : inputScope));
        job.setExecutionMode(mode);
        job.setIntervalSeconds(normalizedIntervalSeconds);
        job.setNextRunAt(now);
        job.setStatus(AnalysisJob.Status.PENDING);
        job.setRetryCount(0);
        job.setMaxRetries(maxRetries == null ? 2 : maxRetries);
        job.setCreatedAt(now);
        job.setUpdatedAt(now);
        return analysisJobStore.saveJob(job);
    }

    @Transactional(readOnly = true)
    public AnalysisJob getByJobId(String jobId) {
        return analysisJobStore.getJobByJobId(jobId);
    }

    @Transactional(readOnly = true)
    public JobView getViewByJobId(String jobId) {
        AnalysisJobStore.JobViewData view = analysisJobStore.loadJobViewByJobId(jobId);
        return new JobView(
                view.job(),
                view.latestExecutionId(),
                view.latestExecutionStatus(),
                view.latestResultType(),
                view.latestResultPreview()
        );
    }

    @Transactional
    public AnalysisJob pause(String jobId) {
        AnalysisJob job = analysisJobStore.getJobByJobId(jobId);
        if (executionModeOf(job) != AnalysisJob.ExecutionMode.PERIODIC) {
            throw new IllegalArgumentException("pause is only supported for PERIODIC jobs");
        }
        if (job.getStatus() == AnalysisJob.Status.RUNNING) {
            throw new IllegalStateException("cannot pause a RUNNING job");
        }
        if (job.getStatus() == AnalysisJob.Status.PAUSED) {
            return job;
        }
        if (job.getStatus() != AnalysisJob.Status.PENDING) {
            throw new IllegalStateException("only PENDING periodic job can be paused");
        }
        job.setStatus(AnalysisJob.Status.PAUSED);
        job.setUpdatedAt(OffsetDateTime.now());
        return analysisJobStore.saveJob(job);
    }

    @Transactional
    public AnalysisJob resume(String jobId) {
        AnalysisJob job = analysisJobStore.getJobByJobId(jobId);
        if (executionModeOf(job) != AnalysisJob.ExecutionMode.PERIODIC) {
            throw new IllegalArgumentException("resume is only supported for PERIODIC jobs");
        }
        if (job.getStatus() != AnalysisJob.Status.PAUSED) {
            throw new IllegalStateException("only PAUSED periodic job can be resumed");
        }
        OffsetDateTime now = OffsetDateTime.now();
        job.setStatus(AnalysisJob.Status.PENDING);
        job.setNextRunAt(now);
        job.setUpdatedAt(now);
        return analysisJobStore.saveJob(job);
    }

    @Transactional(readOnly = true)
    public long count() {
        return analysisJobStore.countJobs();
    }

    @Scheduled(fixedDelayString = "${lakey.analysis.worker.fixed-delay-ms:1000}")
    public void processPendingJobs() {
        if (!workerLock.compareAndSet(false, true)) {
            return;
        }
        try {
            Optional<AnalysisJob> next = analysisJobStore.findNextPendingDue(OffsetDateTime.now());
            next.ifPresent(this::executeOne);
        } finally {
            workerLock.set(false);
        }
    }

    @Transactional
    protected void executeOne(AnalysisJob job) {
        OffsetDateTime now = OffsetDateTime.now();
        job.setStatus(AnalysisJob.Status.RUNNING);
        job.setStartedAt(now);
        job.setUpdatedAt(now);
        job = analysisJobStore.saveJob(job);

        AnalysisJobExecution execution = new AnalysisJobExecution();
        execution.setExecutionId("exe_" + UUID.randomUUID());
        execution.setAnalysisJobId(job.getJobId());
        execution.setAttemptNo(job.getRetryCount() + 1);
        execution.setStatus(AnalysisJobExecution.Status.RUNNING);
        execution.setStartedAt(now);
        execution.setCreatedAt(now);
        execution.setUpdatedAt(now);
        execution = analysisJobStore.saveExecution(execution);

        try {
            List<BrainService.AnalysisRunOutput> runs = buildRunsByTarget(job);
            String promptText = mergePrompts(runs);
            String resultText = mergeResults(job, runs);

            writeHistoryAndTextResult(execution, 1, "PROMPT_BUILT", "최종 프롬프트 생성", promptText);
            writeHistoryAndTextResult(execution, 2, "GENERATED", "분석이 완료되었습니다.", resultText);

            job.setResultText(resultText);
            job.setErrorMessage(null);
            job.setRetryCount(0);
            job.setFinishedAt(OffsetDateTime.now());
            job.setUpdatedAt(OffsetDateTime.now());
            if (executionModeOf(job) == AnalysisJob.ExecutionMode.PERIODIC) {
                job.setStatus(AnalysisJob.Status.PENDING);
                job.setNextRunAt(nextRunAt(job, OffsetDateTime.now()));
            } else {
                job.setStatus(AnalysisJob.Status.SUCCEEDED);
            }
            analysisJobStore.saveJob(job);

            execution.setStatus(AnalysisJobExecution.Status.SUCCEEDED);
            execution.setFinishedAt(OffsetDateTime.now());
            execution.setUpdatedAt(OffsetDateTime.now());
            analysisJobStore.saveExecution(execution);
        } catch (Exception e) {
            int retried = job.getRetryCount() + 1;
            job.setRetryCount(retried);
            job.setErrorMessage(e.getMessage());
            job.setUpdatedAt(OffsetDateTime.now());
            writeHistoryAndTextResult(execution, 1, "ERROR", "분석 처리 실패", "ERROR: " + e.getMessage());

            if (retried <= job.getMaxRetries()) {
                job.setStatus(AnalysisJob.Status.PENDING);
                job.setNextRunAt(OffsetDateTime.now());
            } else {
                job.setStatus(AnalysisJob.Status.FAILED);
                job.setFinishedAt(OffsetDateTime.now());
            }
            analysisJobStore.saveJob(job);

            execution.setStatus(AnalysisJobExecution.Status.FAILED);
            execution.setFinishedAt(OffsetDateTime.now());
            execution.setUpdatedAt(OffsetDateTime.now());
            analysisJobStore.saveExecution(execution);
        }
    }

    private static String normalizeAnalysisType(String analysisType) {
        if (analysisType == null || analysisType.isBlank()) {
            return "GENERIC";
        }
        return analysisType.trim().toUpperCase();
    }

    private List<BrainService.AnalysisRunOutput> buildRunsByTarget(AnalysisJob job) {
        if (job.getSubjectIds() == null || job.getSubjectIds().isEmpty()) {
            return List.of(brainService.runAnalysis(job));
        }
        List<BrainService.AnalysisRunOutput> out = new ArrayList<>();
        for (String subjectId : job.getSubjectIds()) {
            if (subjectId == null || subjectId.isBlank()) continue;
            out.add(brainService.runAnalysisForTarget(job, subjectId.trim()));
        }
        if (out.isEmpty()) {
            return List.of(brainService.runAnalysis(job));
        }
        return out;
    }

    private static List<String> normalizeSubjectIds(List<String> subjectIds) {
        if (subjectIds == null || subjectIds.isEmpty()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String id : subjectIds) {
            if (id == null) continue;
            String trimmed = id.trim();
            if (!trimmed.isEmpty()) {
                out.add(trimmed);
            }
        }
        return out;
    }

    private static String mergePrompts(List<BrainService.AnalysisRunOutput> runs) {
        if (runs.size() == 1) return runs.get(0).prompt();
        StringBuilder out = new StringBuilder();
        int idx = 1;
        for (BrainService.AnalysisRunOutput run : runs) {
            out.append("## TARGET ").append(idx++).append("\n");
            out.append(run.prompt()).append("\n\n");
        }
        return out.toString().trim();
    }

    private static String mergeResults(AnalysisJob job, List<BrainService.AnalysisRunOutput> runs) {
        if (runs.size() == 1) return runs.get(0).resultText();
        String subjectType = job.getSubjectType() == null ? "Subject" : job.getSubjectType();
        List<String> subjectIds = job.getSubjectIds() == null ? List.of() : job.getSubjectIds();
        StringBuilder out = new StringBuilder();
        int idx = 0;
        for (BrainService.AnalysisRunOutput run : runs) {
            String subjectId = idx < subjectIds.size() ? subjectIds.get(idx) : String.valueOf(idx + 1);
            out.append("[").append(subjectType).append(":").append(subjectId).append("]").append("\n");
            out.append(run.resultText()).append("\n\n");
            idx++;
        }
        return out.toString().trim();
    }

    private static AnalysisJob.ExecutionMode normalizeExecutionMode(String executionMode) {
        if (executionMode == null || executionMode.isBlank()) {
            return AnalysisJob.ExecutionMode.ONCE;
        }
        return AnalysisJob.ExecutionMode.valueOf(executionMode.trim().toUpperCase());
    }

    private static Integer normalizeIntervalSeconds(
            AnalysisJob.ExecutionMode mode,
            Integer intervalSeconds
    ) {
        if (mode == AnalysisJob.ExecutionMode.ONCE) {
            return null;
        }
        if (intervalSeconds == null || intervalSeconds < 1) {
            return 60;
        }
        return intervalSeconds;
    }

    private static OffsetDateTime nextRunAt(AnalysisJob job, OffsetDateTime from) {
        int intervalSeconds = job.getIntervalSeconds() == null ? 60 : job.getIntervalSeconds();
        return from.plus(Duration.ofSeconds(intervalSeconds));
    }

    private static AnalysisJob.ExecutionMode executionModeOf(AnalysisJob job) {
        if (job.getExecutionMode() == null) {
            return AnalysisJob.ExecutionMode.ONCE;
        }
        return job.getExecutionMode();
    }

    private void writeHistoryAndTextResult(
            AnalysisJobExecution execution,
            int seqNo,
            String stage,
            String historyMessage,
            String textResult
    ) {
        analysisJobStore.writeHistoryAndTextResult(
                execution.getExecutionId(),
                seqNo,
                stage,
                historyMessage,
                textResult,
                OffsetDateTime.now()
        );
    }

    public record JobView(
            AnalysisJob job,
            String latestExecutionId,
            String latestExecutionStatus,
            String latestResultType,
            String latestResultPreview
    ) {
    }
}
