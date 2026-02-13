package com.lakey.store.gateway;

import com.lakey.model.analysis.AnalysisJob;
import com.lakey.model.analysis.AnalysisJobExecution;
import com.lakey.store.JsonCodec;
import com.lakey.store.entity.AnalysisHistoryJpo;
import com.lakey.store.entity.AnalysisJobExecutionJpo;
import com.lakey.store.entity.AnalysisJobJpo;
import com.lakey.store.entity.AnalysisResultJpo;
import com.lakey.store.entity.AnalysisResultTextJpo;
import com.lakey.store.repository.AnalysisHistoryRepository;
import com.lakey.store.repository.AnalysisJobExecutionRepository;
import com.lakey.store.repository.AnalysisJobRepository;
import com.lakey.store.repository.AnalysisResultRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class AnalysisJobStore {

    private final AnalysisJobRepository analysisJobRepository;
    private final AnalysisJobExecutionRepository analysisJobExecutionRepository;
    private final AnalysisHistoryRepository analysisHistoryRepository;
    private final AnalysisResultRepository analysisResultRepository;
    private final JsonCodec jsonCodec;

    public AnalysisJobStore(
            AnalysisJobRepository analysisJobRepository,
            AnalysisJobExecutionRepository analysisJobExecutionRepository,
            AnalysisHistoryRepository analysisHistoryRepository,
            AnalysisResultRepository analysisResultRepository,
            JsonCodec jsonCodec
    ) {
        this.analysisJobRepository = analysisJobRepository;
        this.analysisJobExecutionRepository = analysisJobExecutionRepository;
        this.analysisHistoryRepository = analysisHistoryRepository;
        this.analysisResultRepository = analysisResultRepository;
        this.jsonCodec = jsonCodec;
    }

    public AnalysisJob saveJob(AnalysisJob job) {
        AnalysisJobJpo jpo = analysisJobRepository.findByJobId(job.getJobId()).orElseGet(AnalysisJobJpo::new);
        apply(job, jpo, jsonCodec);
        return toDomain(analysisJobRepository.save(jpo));
    }

    public AnalysisJob getJobByJobId(String jobId) {
        return toDomain(getJobJpoByJobId(jobId));
    }

    public Optional<AnalysisJob> findNextPendingDue(OffsetDateTime now) {
        return analysisJobRepository
                .findFirstByStatusAndNextRunAtLessThanEqualOrderByNextRunAtAscCreatedAtAsc(AnalysisJobJpo.Status.PENDING, now)
                .map(this::toDomain);
    }

    public AnalysisJobExecution saveExecution(AnalysisJobExecution execution) {
        AnalysisJobExecutionJpo jpo = analysisJobExecutionRepository
                .findByExecutionId(execution.getExecutionId())
                .orElseGet(AnalysisJobExecutionJpo::new);

        AnalysisJobJpo job = getJobJpoByJobId(execution.getAnalysisJobId());
        jpo.setExecutionId(execution.getExecutionId());
        jpo.setAnalysisJob(job);
        jpo.setAttemptNo(execution.getAttemptNo());
        jpo.setStatus(AnalysisJobExecutionJpo.Status.valueOf(execution.getStatus().name()));
        jpo.setStartedAt(execution.getStartedAt());
        jpo.setFinishedAt(execution.getFinishedAt());
        jpo.setCreatedAt(execution.getCreatedAt());
        jpo.setUpdatedAt(execution.getUpdatedAt());
        return toDomain(analysisJobExecutionRepository.save(jpo));
    }

    public void writeHistoryAndTextResult(
            String executionId,
            int seqNo,
            String stage,
            String historyMessage,
            String textResult,
            OffsetDateTime now
    ) {
        AnalysisJobExecutionJpo execution = analysisJobExecutionRepository.findByExecutionId(executionId)
                .orElseThrow(() -> new EntityNotFoundException("analysis execution not found: " + executionId));

        AnalysisHistoryJpo history = new AnalysisHistoryJpo();
        history.setExecution(execution);
        history.setSequenceNo(seqNo);
        history.setStage(stage);
        history.setMessage(historyMessage);
        history.setCreatedAt(now);
        analysisHistoryRepository.save(history);

        AnalysisResultTextJpo result = new AnalysisResultTextJpo();
        result.setResultType(AnalysisResultJpo.ResultType.TEXT);
        result.setExecution(execution);
        result.setHistory(history);
        result.setCreatedAt(now);
        result.setTextValue(textResult);
        analysisResultRepository.save(result);
    }

    public JobViewData loadJobViewByJobId(String jobId) {
        AnalysisJobJpo job = getJobJpoByJobId(jobId);
        Optional<AnalysisJobExecutionJpo> latestExecution =
                analysisJobExecutionRepository.findFirstByAnalysisJobOrderByCreatedAtDesc(job);

        String latestExecutionId = latestExecution.map(AnalysisJobExecutionJpo::getExecutionId).orElse(null);
        String latestExecutionStatus = latestExecution.map(e -> e.getStatus().name()).orElse(null);
        String latestResultType = latestExecution
                .flatMap(analysisResultRepository::findFirstByExecutionOrderByCreatedAtDesc)
                .map(r -> r.getResultType().name())
                .orElse(null);
        String latestResultPreview = latestExecution
                .flatMap(analysisResultRepository::findFirstByExecutionOrderByCreatedAtDesc)
                .map(r -> {
                    if (r instanceof AnalysisResultTextJpo text) {
                        return text.getTextValue();
                    }
                    return r.getResultType().name();
                })
                .orElse(null);
        return new JobViewData(toDomain(job), latestExecutionId, latestExecutionStatus, latestResultType, latestResultPreview);
    }

    public long countJobs() {
        return analysisJobRepository.count();
    }

    private AnalysisJobJpo getJobJpoByJobId(String jobId) {
        return analysisJobRepository.findByJobId(jobId)
                .orElseThrow(() -> new EntityNotFoundException("analysis job not found: " + jobId));
    }

    private static void apply(AnalysisJob domain, AnalysisJobJpo jpo, JsonCodec jsonCodec) {
        jpo.setJobId(domain.getJobId());
        jpo.setRequestedBy(domain.getRequestedBy());
        jpo.setGoal(domain.getGoal());
        jpo.setAnalysisType(domain.getAnalysisType());
        jpo.setSubjectType(domain.getSubjectType());
        jpo.setSubjectIdsJson(jsonCodec.toJson(domain.getSubjectIds() == null ? java.util.List.of() : domain.getSubjectIds()));
        jpo.setInputScopeJson(domain.getInputScopeJson());
        jpo.setExecutionMode(domain.getExecutionMode() == null ? null : AnalysisJobJpo.ExecutionMode.valueOf(domain.getExecutionMode().name()));
        jpo.setIntervalSeconds(domain.getIntervalSeconds());
        jpo.setNextRunAt(domain.getNextRunAt());
        jpo.setStatus(domain.getStatus() == null ? null : AnalysisJobJpo.Status.valueOf(domain.getStatus().name()));
        jpo.setRetryCount(domain.getRetryCount());
        jpo.setMaxRetries(domain.getMaxRetries());
        jpo.setCreatedAt(domain.getCreatedAt());
        jpo.setUpdatedAt(domain.getUpdatedAt());
        jpo.setStartedAt(domain.getStartedAt());
        jpo.setFinishedAt(domain.getFinishedAt());
        jpo.setResultText(domain.getResultText());
        jpo.setErrorMessage(domain.getErrorMessage());
    }

    private AnalysisJob toDomain(AnalysisJobJpo jpo) {
        AnalysisJob domain = new AnalysisJob();
        domain.setJobId(jpo.getJobId());
        domain.setRequestedBy(jpo.getRequestedBy());
        domain.setGoal(jpo.getGoal());
        domain.setAnalysisType(jpo.getAnalysisType());
        domain.setSubjectType(jpo.getSubjectType());
        domain.setSubjectIds(jsonCodec.toStringList(jpo.getSubjectIdsJson()));
        domain.setInputScopeJson(jpo.getInputScopeJson());
        domain.setExecutionMode(jpo.getExecutionMode() == null ? null : AnalysisJob.ExecutionMode.valueOf(jpo.getExecutionMode().name()));
        domain.setIntervalSeconds(jpo.getIntervalSeconds());
        domain.setNextRunAt(jpo.getNextRunAt());
        domain.setStatus(jpo.getStatus() == null ? null : AnalysisJob.Status.valueOf(jpo.getStatus().name()));
        domain.setRetryCount(jpo.getRetryCount());
        domain.setMaxRetries(jpo.getMaxRetries());
        domain.setCreatedAt(jpo.getCreatedAt());
        domain.setUpdatedAt(jpo.getUpdatedAt());
        domain.setStartedAt(jpo.getStartedAt());
        domain.setFinishedAt(jpo.getFinishedAt());
        domain.setResultText(jpo.getResultText());
        domain.setErrorMessage(jpo.getErrorMessage());
        return domain;
    }

    private static AnalysisJobExecution toDomain(AnalysisJobExecutionJpo jpo) {
        AnalysisJobExecution domain = new AnalysisJobExecution();
        domain.setExecutionId(jpo.getExecutionId());
        domain.setAnalysisJobId(jpo.getAnalysisJob().getJobId());
        domain.setAttemptNo(jpo.getAttemptNo());
        domain.setStatus(AnalysisJobExecution.Status.valueOf(jpo.getStatus().name()));
        domain.setStartedAt(jpo.getStartedAt());
        domain.setFinishedAt(jpo.getFinishedAt());
        domain.setCreatedAt(jpo.getCreatedAt());
        domain.setUpdatedAt(jpo.getUpdatedAt());
        return domain;
    }

    public record JobViewData(
            AnalysisJob job,
            String latestExecutionId,
            String latestExecutionStatus,
            String latestResultType,
            String latestResultPreview
    ) {
    }
}
