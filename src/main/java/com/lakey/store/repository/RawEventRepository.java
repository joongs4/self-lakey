package com.lakey.store.repository;

import com.lakey.store.entity.RawEventJpo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RawEventRepository extends JpaRepository<RawEventJpo, Long> {
    Optional<RawEventJpo> findBySourceSystemAndEventId(String sourceSystem, String eventId);
    List<RawEventJpo> findByStatusOrderByIngestedAtAsc(RawEventJpo.RawStatus status, Pageable pageable);
    List<RawEventJpo> findAllByOrderByIdDesc(Pageable pageable);
    List<RawEventJpo> findByStatusOrderByIdDesc(RawEventJpo.RawStatus status, Pageable pageable);
    long countByStatus(RawEventJpo.RawStatus status);
}
