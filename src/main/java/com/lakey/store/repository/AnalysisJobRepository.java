package com.lakey.store.repository;

import com.lakey.store.entity.AnalysisJobJpo;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnalysisJobRepository extends JpaRepository<AnalysisJobJpo, Long> {
    Optional<AnalysisJobJpo> findByJobId(String jobId);
    Optional<AnalysisJobJpo> findFirstByStatusAndNextRunAtLessThanEqualOrderByNextRunAtAscCreatedAtAsc(
            AnalysisJobJpo.Status status,
            OffsetDateTime now
    );
}
