package com.lakey.store.repository;

import com.lakey.store.entity.TimelineSummaryJobJpo;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimelineSummaryJobRepository extends JpaRepository<TimelineSummaryJobJpo, Long> {
    Optional<TimelineSummaryJobJpo> findByJobId(String jobId);
}
