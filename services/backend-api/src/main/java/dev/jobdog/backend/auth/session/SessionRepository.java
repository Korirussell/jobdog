package dev.jobdog.backend.auth.session;

import dev.jobdog.backend.user.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface SessionRepository extends JpaRepository<SessionEntity, UUID> {

    @Query("select u from SessionEntity s join s.user u where s.tokenHash = :tokenHash and s.expiresAt > :now")
    Optional<UserEntity> findActiveUser(@Param("tokenHash") String tokenHash, @Param("now") Instant now);

    @Modifying
    @Query("delete from SessionEntity s where s.tokenHash = :tokenHash")
    int deleteByTokenHash(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("delete from SessionEntity s where s.user.id = :userId")
    int deleteAllForUser(@Param("userId") UUID userId);

    @Modifying
    @Query("delete from SessionEntity s where s.user.id = :userId and s.expiresAt <= :now")
    int deleteExpiredForUser(@Param("userId") UUID userId, @Param("now") Instant now);
}
