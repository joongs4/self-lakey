package com.lakey.store.repository;

import com.lakey.store.entity.ProfileJpo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfileRepository extends JpaRepository<ProfileJpo, Long> {
    Optional<ProfileJpo> findByProfileId(String profileId);
    List<ProfileJpo> findAllByOrderByIdDesc(Pageable pageable);
    List<ProfileJpo> findBySubjectTypeAndSubjectIdInOrderByOccurredAtDesc(String subjectType, List<String> subjectIds, Pageable pageable);
    Optional<ProfileJpo> findFirstBySubjectTypeAndSubjectIdAndCategoryOrderByOccurredAtDesc(
            String subjectType,
            String subjectId,
            String category
    );
}
