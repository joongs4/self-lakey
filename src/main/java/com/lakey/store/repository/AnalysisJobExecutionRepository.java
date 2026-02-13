package com.lakey.store.repository;

import com.lakey.store.entity.AnalysisJobJpo;
import com.lakey.store.entity.AnalysisJobExecutionJpo;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnalysisJobExecutionRepository extends JpaRepository<AnalysisJobExecutionJpo, Long> {
    Optional<AnalysisJobExecutionJpo> findByExecutionId(String executionId);
    Optional<AnalysisJobExecutionJpo> findFirstByAnalysisJobOrderByCreatedAtDesc(AnalysisJobJpo analysisJob);
}
