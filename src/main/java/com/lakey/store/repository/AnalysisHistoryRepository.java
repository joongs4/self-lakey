package com.lakey.store.repository;

import com.lakey.store.entity.AnalysisHistoryJpo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnalysisHistoryRepository extends JpaRepository<AnalysisHistoryJpo, Long> {
}
