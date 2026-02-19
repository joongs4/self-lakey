package com.lakey.store.gateway;

import com.lakey.model.analysis.TimelineSummaryJob;
import com.lakey.store.entity.TimelineSummaryJobJpo;
import com.lakey.store.repository.TimelineSummaryJobRepository;
import java.util.List;
import jakarta.persistence.EntityNotFoundException;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class TimelineSummaryJobStore {

    private final TimelineSummaryJobRepository timelineSummaryJobRepository;

    public TimelineSummaryJobStore(TimelineSummaryJobRepository timelineSummaryJobRepository) {
        this.timelineSummaryJobRepository = timelineSummaryJobRepository;
    }

    public TimelineSummaryJob save(TimelineSummaryJob job) {
        TimelineSummaryJobJpo jpo = timelineSummaryJobRepository.findByJobId(job.getJobId()).orElseGet(TimelineSummaryJobJpo::new);
        jpo.setJobId(job.getJobId());
        jpo.setSubjectType(job.getSubjectType());
        jpo.setSubjectId(job.getSubjectId());
        jpo.setCategory(job.getCategory());
        jpo.setPeriodType(job.getPeriodType());
        jpo.setSchedule(job.getSchedule());
        jpo.setStatus(job.getStatus() == null ? null : TimelineSummaryJobJpo.Status.valueOf(job.getStatus().name()));
        jpo.setRegisteredOn(job.getRegisteredOn());
        jpo.setModifiedOn(job.getModifiedOn());
        return toDomain(timelineSummaryJobRepository.save(jpo));
    }

    public TimelineSummaryJob getByJobId(String jobId) {
        return timelineSummaryJobRepository.findByJobId(jobId)
                .map(this::toDomain)
                .orElseThrow(() -> new EntityNotFoundException("timeline summary job not found: " + jobId));
    }

    public Optional<TimelineSummaryJob> findByJobId(String jobId) {
        return timelineSummaryJobRepository.findByJobId(jobId).map(this::toDomain);
    }

    public List<TimelineSummaryJob> findActiveJobs() {
        return timelineSummaryJobRepository.findByStatusOrderByRegisteredOnAsc(TimelineSummaryJobJpo.Status.ACTIVE)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    public List<TimelineSummaryJob> findByStatus(TimelineSummaryJob.Status status) {
        if (status == null) {
            return timelineSummaryJobRepository.findAll().stream().map(this::toDomain).toList();
        }
        return timelineSummaryJobRepository.findByStatusOrderByRegisteredOnAsc(TimelineSummaryJobJpo.Status.valueOf(status.name()))
                .stream()
                .map(this::toDomain)
                .toList();
    }

    public boolean existsActiveJobByScope(
            String subjectType,
            String subjectId,
            String category,
            String periodType
    ) {
        return timelineSummaryJobRepository.existsBySubjectTypeAndSubjectIdAndCategoryAndPeriodTypeAndStatus(
                subjectType,
                subjectId,
                category,
                periodType,
                TimelineSummaryJobJpo.Status.ACTIVE
        );
    }

    private TimelineSummaryJob toDomain(TimelineSummaryJobJpo jpo) {
        TimelineSummaryJob domain = new TimelineSummaryJob();
        domain.setJobId(jpo.getJobId());
        domain.setSubjectType(jpo.getSubjectType());
        domain.setSubjectId(jpo.getSubjectId());
        domain.setCategory(jpo.getCategory());
        domain.setPeriodType(jpo.getPeriodType());
        domain.setSchedule(jpo.getSchedule());
        domain.setStatus(jpo.getStatus() == null ? null : TimelineSummaryJob.Status.valueOf(jpo.getStatus().name()));
        domain.setRegisteredOn(jpo.getRegisteredOn());
        domain.setModifiedOn(jpo.getModifiedOn());
        return domain;
    }
}
