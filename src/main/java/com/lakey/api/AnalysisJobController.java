package com.lakey.api;

import com.lakey.brain.AnalysisJobService;
import com.lakey.model.analysis.AnalysisJob;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/analysis-jobs")
public class AnalysisJobController {

    private final AnalysisJobService analysisJobService;

    public AnalysisJobController(AnalysisJobService analysisJobService) {
        this.analysisJobService = analysisJobService;
    }

    @PostMapping
    public ResponseEntity<JobResponse> enqueue(@Valid @RequestBody EnqueueRequest req) {
        AnalysisJob job = analysisJobService.enqueue(
                req.requestedBy(),
                req.goal(),
                req.analysisType(),
                req.subjectType(),
                req.subjectIds(),
                req.inputScope(),
                req.maxRetries(),
                req.executionMode(),
                req.intervalSeconds()
        );
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(JobResponse.from(job));
    }

    @GetMapping("/{jobId}")
    public JobResponse get(@PathVariable String jobId) {
        AnalysisJobService.JobView view = analysisJobService.getViewByJobId(jobId);
        return JobResponse.from(view);
    }

    @PostMapping("/{jobId}:pause")
    public JobResponse pause(@PathVariable String jobId) {
        try {
            AnalysisJob job = analysisJobService.pause(jobId);
            return JobResponse.from(job);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }

    @PostMapping("/{jobId}:resume")
    public JobResponse resume(@PathVariable String jobId) {
        try {
            AnalysisJob job = analysisJobService.resume(jobId);
            return JobResponse.from(job);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }

    public record EnqueueRequest(
            String requestedBy,
            @NotBlank String goal,
            String analysisType,
            String subjectType,
            List<String> subjectIds,
            Map<String, Object> inputScope,
            Integer maxRetries,
            String executionMode,
            Integer intervalSeconds
    ) {
    }

    public record JobResponse(
            String jobId,
            String status,
            String analysisType,
            String subjectType,
            List<String> subjectIds,
            String executionMode,
            Integer intervalSeconds,
            String nextRunAt,
            int retryCount,
            int maxRetries,
            String resultText,
            String errorMessage,
            String latestExecutionId,
            String latestExecutionStatus,
            String latestResultType,
            String latestResultPreview,
            String createdAt,
            String updatedAt
    ) {
        public static JobResponse from(AnalysisJob job) {
            return new JobResponse(
                    job.getJobId(),
                    job.getStatus().name(),
                    job.getAnalysisType(),
                    job.getSubjectType(),
                    job.getSubjectIds(),
                    job.getExecutionMode() == null ? "ONCE" : job.getExecutionMode().name(),
                    job.getIntervalSeconds(),
                    String.valueOf(job.getNextRunAt()),
                    job.getRetryCount(),
                    job.getMaxRetries(),
                    job.getResultText(),
                    job.getErrorMessage(),
                    null,
                    null,
                    null,
                    null,
                    String.valueOf(job.getCreatedAt()),
                    String.valueOf(job.getUpdatedAt())
            );
        }

        public static JobResponse from(AnalysisJobService.JobView view) {
            AnalysisJob job = view.job();
            return new JobResponse(
                    job.getJobId(),
                    job.getStatus().name(),
                    job.getAnalysisType(),
                    job.getSubjectType(),
                    job.getSubjectIds(),
                    job.getExecutionMode() == null ? "ONCE" : job.getExecutionMode().name(),
                    job.getIntervalSeconds(),
                    String.valueOf(job.getNextRunAt()),
                    job.getRetryCount(),
                    job.getMaxRetries(),
                    job.getResultText(),
                    job.getErrorMessage(),
                    view.latestExecutionId(),
                    view.latestExecutionStatus(),
                    view.latestResultType(),
                    view.latestResultPreview(),
                    String.valueOf(job.getCreatedAt()),
                    String.valueOf(job.getUpdatedAt())
            );
        }
    }
}
