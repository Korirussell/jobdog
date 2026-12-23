package dev.jobdog.backend.auth.verification;

import dev.jobdog.backend.user.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AccountTokenRepository extends JpaRepository<AccountTokenEntity, UUID> {

    @Query("select u from AccountTokenEntity t join t.user u "
            + "where t.tokenHash = :tokenHash and t.purpose = :purpose and t.expiresAt > :now")
    Optional<UserEntity> findOwner(@Param("tokenHash") String tokenHash,
                                   @Param("purpose") TokenPurpose purpose,
                                   @Param("now") Instant now);

    @Modifying
    @Query("delete from AccountTokenEntity t where t.tokenHash = :tokenHash and t.expiresAt > :now")
    int spend(@Param("tokenHash") String tokenHash, @Param("now") Instant now);

    @Modifying
    @Query("delete from AccountTokenEntity t where t.user.id = :userId and t.purpose = :purpose")
    int deleteForUser(@Param("userId") UUID userId, @Param("purpose") TokenPurpose purpose);

    @Modifying
    @Query("delete from AccountTokenEntity t where t.user.id = :userId")
    int deleteAllForUser(@Param("userId") UUID userId);
}
