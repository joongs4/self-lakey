package com.lakey.store.repository;

import com.lakey.store.entity.TimelineSummaryJpo;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TimelineSummaryRepository extends JpaRepository<TimelineSummaryJpo, Long> {

    List<TimelineSummaryJpo> findAllByOrderByIdDesc(Pageable pageable);

    Optional<TimelineSummaryJpo> findBySummaryId(String summaryId);

    Optional<TimelineSummaryJpo> findBySubjectTypeAndSubjectIdAndCategoryAndPeriodTypeAndSummarizedFromAndSummarizedTo(
            String subjectType,
            String subjectId,
            String category,
            String periodType,
            OffsetDateTime summarizedFrom,
            OffsetDateTime summarizedTo
    );

    @Query("""
            select ts
            from TimelineSummaryJpo ts
            where ts.subjectType = :subjectType
              and ts.subjectId = :subjectId
              and ts.category = :category
              and ts.summarizedFrom < :to
              and ts.summarizedTo > :from
            order by ts.summarizedFrom asc, ts.summarizedTo asc
            """)
    List<TimelineSummaryJpo> findOverlapping(
            @Param("subjectType") String subjectType,
            @Param("subjectId") String subjectId,
            @Param("category") String category,
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to
    );

    @Query("""
            select ts
            from TimelineSummaryJpo ts
            where ts.subjectType = :subjectType
              and ts.subjectId = :subjectId
              and ts.summarizedFrom < :to
              and ts.summarizedTo > :from
            order by ts.summarizedFrom asc, ts.summarizedTo asc
            """)
    List<TimelineSummaryJpo> findOverlappingBySubject(
            @Param("subjectType") String subjectType,
            @Param("subjectId") String subjectId,
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to
    );

    List<TimelineSummaryJpo> findByIdIn(List<Long> ids);
}
