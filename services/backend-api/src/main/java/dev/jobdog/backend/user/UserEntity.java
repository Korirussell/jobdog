package dev.jobdog.backend.user;

import dev.jobdog.backend.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;

import java.time.Instant;

@Entity
@DynamicUpdate
@Table(name = "users")
public class UserEntity extends BaseEntity {

    public static final String SOCIAL_LOGIN_ONLY = "OAUTH2_LOGIN";

    @Column(nullable = false, unique = true, length = 320)
    private String email;

    @Column(nullable = false, length = 255)
    private String passwordHash;

    @Column(nullable = false, length = 120)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private UserRole role = UserRole.USER;

    @Column(nullable = false, length = 16)
    private String profileVisibility = "PRIVATE";

    /** Name shown on the public share link; falls back to displayName when blank. */
    @Column(length = 40)
    private String shareName;

    /** Opt-in: expose the resume PDF and ATS view on the public share link. */
    @Column(nullable = false)
    private boolean shareResume = false;

    /** Resume uploads left. Metered because parsing and analysis call an LLM; earned back by confirming job links. */
    @Column(nullable = false)
    private int resumeCredits = 3;

    /** Job-link confirmations counted toward the next credit. */
    @Column(nullable = false)
    private int reportCreditProgress = 0;

    @Column
    private Instant lastSeenAt;

    @Column
    private Instant emailVerifiedAt;

    @Column
    private Instant sessionsValidFrom;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public boolean isShareResume() {
        return shareResume;
    }

    public void setShareResume(boolean shareResume) {
        this.shareResume = shareResume;
    }

    public String getShareName() {
        return shareName;
    }

    public void setShareName(String shareName) {
        this.shareName = shareName;
    }

    public String getProfileVisibility() {
        return profileVisibility;
    }

    public void setProfileVisibility(String profileVisibility) {
        this.profileVisibility = profileVisibility;
    }

    public boolean isScoreShared() {
        return "PUBLIC".equals(profileVisibility);
    }

    public int getResumeCredits() {
        return resumeCredits;
    }

    public int getReportCreditProgress() {
        return reportCreditProgress;
    }

    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    public void setEmailVerifiedAt(Instant emailVerifiedAt) {
        this.emailVerifiedAt = emailVerifiedAt;
    }

    public Instant getSessionsValidFrom() {
        return sessionsValidFrom;
    }

    public void setSessionsValidFrom(Instant sessionsValidFrom) {
        this.sessionsValidFrom = sessionsValidFrom;
    }

    public boolean hasPassword() {
        return !SOCIAL_LOGIN_ONLY.equals(passwordHash);
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }
}
