package dev.jobdog.backend.application;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ApplicationEventRepository extends JpaRepository<ApplicationEventEntity, UUID> {

    List<ApplicationEventEntity> findByApplication_IdInOrderByChangedAtAscCreatedAtAsc(Collection<UUID> applicationIds);

    List<ApplicationEventEntity> findByApplication_IdOrderByChangedAtDescCreatedAtDesc(UUID applicationId);
}
