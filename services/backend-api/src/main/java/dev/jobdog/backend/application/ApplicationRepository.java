package dev.jobdog.backend.application;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<ApplicationEntity, UUID> {

    Optional<ApplicationEntity> findByIdAndUser_Id(UUID id, UUID userId);

    @Query("select a from ApplicationEntity a join fetch a.job j where a.user.id = :userId and (j.id = :jobId or j.mergedInto = :jobId) "
            + "order by a.appliedAt desc nulls last, a.createdAt")
    List<ApplicationEntity> findForJob(@Param("userId") UUID userId, @Param("jobId") UUID jobId);

    @EntityGraph(attributePaths = {"job", "resume"})
    @Query("select a from ApplicationEntity a where a.user.id = :userId order by coalesce(a.appliedAt, a.openedAt, a.createdAt) desc, a.id")
    List<ApplicationEntity> findByUserNewestFirst(@Param("userId") UUID userId);

    @Modifying
    @Query(value = "insert into applications (id, user_id, job_id, status, opened_at, created_at, updated_at) "
            + "values (:id, :userId, :jobId, 'OPENED', now(), now(), now()) on conflict (user_id, job_id) do nothing", nativeQuery = true)
    void insertOpened(@Param("id") UUID id, @Param("userId") UUID userId, @Param("jobId") UUID jobId);

    @Modifying
    @Query(value = "with scores as (delete from application_scores where application_id = :id) "
            + "delete from applications where id = :id", nativeQuery = true)
    void deleteWithScores(@Param("id") UUID id);

    /** Keeps the application, drops its link to a resume that is about to be deleted. */
    @Modifying
    @Query("update ApplicationEntity a set a.resume = null where a.resume.id = :resumeId")
    int detachResume(@Param("resumeId") UUID resumeId);
}
