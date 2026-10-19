package dev.jobdog.backend.application;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<ApplicationEntity, UUID> {

    Optional<ApplicationEntity> findByUser_IdAndJob_Id(UUID userId, UUID jobId);

    List<ApplicationEntity> findByJob_IdOrderByAppliedAtDesc(UUID jobId);

    @EntityGraph(attributePaths = {"job", "resume"})
    List<ApplicationEntity> findByUser_IdOrderByAppliedAtDesc(UUID userId);

    List<ApplicationEntity> findByResume_Id(UUID resumeId);

    /** Keeps the application, drops its link to a resume that is about to be deleted. */
    @Modifying
    @Query("update ApplicationEntity a set a.resume = null where a.resume.id = :resumeId")
    int detachResume(@Param("resumeId") UUID resumeId);
}
