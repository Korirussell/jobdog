package dev.jobdog.backend.auth.social;

import dev.jobdog.backend.user.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SocialIdentityRepository extends JpaRepository<SocialIdentityEntity, UUID> {

    @Query("select u from SocialIdentityEntity i join i.user u where i.provider = :provider and i.subject = :subject")
    Optional<UserEntity> findUser(@Param("provider") String provider, @Param("subject") String subject);
}
