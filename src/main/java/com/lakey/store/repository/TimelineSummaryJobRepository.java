package com.lakey.store.repository;

import com.lakey.store.entity.TimelineSummaryJobJpo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimelineSummaryJobRepository extends JpaRepository<TimelineSummaryJobJpo, Long> {
    Optional<TimelineSummaryJobJpo> findByJobId(String jobId);
    List<TimelineSummaryJobJpo> findByStatusOrderByRegisteredOnAsc(TimelineSummaryJobJpo.Status status);
    boolean existsBySubjectTypeAndSubjectIdAndCategoryAndPeriodTypeAndStatus(
            String subjectType,
            String subjectId,
            String category,
            String periodType,
            TimelineSummaryJobJpo.Status status
    );
}
