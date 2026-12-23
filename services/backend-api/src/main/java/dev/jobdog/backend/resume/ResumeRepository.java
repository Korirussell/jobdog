package dev.jobdog.backend.resume;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResumeRepository extends JpaRepository<ResumeEntity, UUID> {

    List<ResumeEntity> findByUser_IdOrderByUploadedAtDesc(UUID userId);

    List<ResumeEntity> findByStatusInAndUploadedAtBefore(Collection<ResumeStatus> statuses, Instant before);

    @Query("select r from ResumeEntity r join fetch r.user where r.id = :id and r.user.id = :userId")
    Optional<ResumeEntity> findOwned(@Param("id") UUID id, @Param("userId") UUID userId);

    @Modifying
    @Query(value = "with roasts as (delete from roast_history where resume_id = :id) delete from resume_profiles where resume_id = :id",
            nativeQuery = true)
    void deleteRetiredRecords(@Param("id") UUID id);

    @Transactional
    @Modifying
    @Query("update ResumeEntity r set r.status = dev.jobdog.backend.resume.ResumeStatus.PARSED where r.id = :id "
            + "and r.status in (dev.jobdog.backend.resume.ResumeStatus.UPLOADED, dev.jobdog.backend.resume.ResumeStatus.PROCESSING)")
    int markRead(@Param("id") UUID id);

    @Transactional
    @Modifying
    @Query("update ResumeEntity r set r.status = dev.jobdog.backend.resume.ResumeStatus.FAILED, r.failureReason = :reason "
            + "where r.id = :id and r.status in (dev.jobdog.backend.resume.ResumeStatus.UPLOADED, dev.jobdog.backend.resume.ResumeStatus.PROCESSING)")
    int markFailed(@Param("id") UUID id, @Param("reason") FailureReason reason);
}
