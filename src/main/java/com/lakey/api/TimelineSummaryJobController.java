package com.lakey.api;

import com.lakey.brain.TimelineSummaryJobService;
import com.lakey.model.analysis.TimelineSummaryJob;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/timeline-summary-jobs")
public class TimelineSummaryJobController {

    private final TimelineSummaryJobService timelineSummaryJobService;

    public TimelineSummaryJobController(TimelineSummaryJobService timelineSummaryJobService) {
        this.timelineSummaryJobService = timelineSummaryJobService;
    }

    @PostMapping
    public ResponseEntity<JobResponse> create(@Valid @RequestBody CreateRequest req) {
        try {
            TimelineSummaryJob job = timelineSummaryJobService.create(
                    req.subjectType(),
                    req.subjectId(),
                    req.category(),
                    req.periodType(),
                    req.schedule()
            );
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(JobResponse.from(job));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }

    @GetMapping
    public List<JobResponse> list(@RequestParam(required = false) String status) {
        try {
            return timelineSummaryJobService.list(status).stream().map(JobResponse::from).toList();
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "invalid status. use ACTIVE|PAUSED|DEPRECATED", e);
        }
    }

    @GetMapping("/{jobId}")
    public JobResponse get(@PathVariable String jobId) {
        return JobResponse.from(timelineSummaryJobService.getByJobId(jobId));
    }

    @PostMapping("/{jobId}:pause")
    public JobResponse pause(@PathVariable String jobId) {
        try {
            return JobResponse.from(timelineSummaryJobService.pause(jobId));
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }

    @PostMapping("/{jobId}:resume")
    public JobResponse resume(@PathVariable String jobId) {
        try {
            return JobResponse.from(timelineSummaryJobService.resume(jobId));
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }

    @PostMapping("/{jobId}:run-once")
    public TimelineSummaryJobService.RunOnceResult runOnce(@PathVariable String jobId) {
        try {
            return timelineSummaryJobService.runOnce(jobId);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
    }

    public record CreateRequest(
            @NotBlank String subjectType,
            @NotBlank String subjectId,
            @NotBlank String category,
            @NotBlank String periodType,
            String schedule
    ) {
    }

    public record JobResponse(
            String jobId,
            String subjectType,
            String subjectId,
            String category,
            String periodType,
            String schedule,
            String status,
            String registeredOn,
            String modifiedOn
    ) {
        public static JobResponse from(TimelineSummaryJob job) {
            return new JobResponse(
                    job.getJobId(),
                    job.getSubjectType(),
                    job.getSubjectId(),
                    job.getCategory(),
                    job.getPeriodType(),
                    job.getSchedule(),
                    job.getStatus() == null ? null : job.getStatus().name(),
                    String.valueOf(job.getRegisteredOn()),
                    String.valueOf(job.getModifiedOn())
            );
        }
    }
}
