package com.lakey.store.repository;

import com.lakey.store.entity.AnalysisJobExecutionJpo;
import com.lakey.store.entity.AnalysisResultJpo;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnalysisResultRepository extends JpaRepository<AnalysisResultJpo, Long> {
    Optional<AnalysisResultJpo> findFirstByExecutionOrderByCreatedAtDesc(AnalysisJobExecutionJpo execution);
}
