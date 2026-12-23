package dev.jobdog.backend.auth.social;

import dev.jobdog.backend.common.persistence.BaseEntity;
import dev.jobdog.backend.user.UserEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "social_identities")
public class SocialIdentityEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(nullable = false, length = 32)
    private String provider;

    @Column(nullable = false)
    private String subject;

    protected SocialIdentityEntity() {
    }

    public SocialIdentityEntity(UserEntity user, String provider, String subject) {
        this.user = user;
        this.provider = provider;
        this.subject = subject;
    }

    public UserEntity getUser() {
        return user;
    }

    public String getProvider() {
        return provider;
    }

    public String getSubject() {
        return subject;
    }
}
