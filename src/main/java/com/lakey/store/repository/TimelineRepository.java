package com.lakey.store.repository;

import java.util.List;
import org.springframework.data.domain.Pageable;
import com.lakey.store.entity.TimelineJpo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimelineRepository extends JpaRepository<TimelineJpo, Long> {
    List<TimelineJpo> findAllByOrderByIdDesc(Pageable pageable);
    List<TimelineJpo> findBySubjectTypeAndSubjectIdOrderByOccurredAtAsc(String subjectType, String subjectId, Pageable pageable);
    List<TimelineJpo> findBySubjectTypeAndSubjectIdOrderByOccurredAtDesc(String subjectType, String subjectId, Pageable pageable);
    List<TimelineJpo> findBySubjectTypeAndSubjectIdInOrderByOccurredAtAsc(String subjectType, List<String> subjectIds, Pageable pageable);
    List<TimelineJpo> findBySubjectTypeAndSubjectIdInOrderByOccurredAtDesc(String subjectType, List<String> subjectIds, Pageable pageable);
}
