package dev.jobdog.backend.auth;

import dev.jobdog.backend.auth.session.SessionProperties;
import dev.jobdog.backend.auth.verification.AccountEmails;
import dev.jobdog.backend.jobreport.JobReportService;
import dev.jobdog.backend.user.UserEntity;
import dev.jobdog.backend.user.UserRepository;
import dev.jobdog.backend.user.UserRole;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SessionProperties sessionProperties;
    private final AccountEmails accountEmails;
    private final String unmatchablePasswordHash;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       SessionProperties sessionProperties,
                       AccountEmails accountEmails) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.sessionProperties = sessionProperties;
        this.accountEmails = accountEmails;
        this.unmatchablePasswordHash = passwordEncoder.encode(SecretTokens.generate());
    }

    public AuthResponse register(RegisterRequest request) {
        String email = EmailAddresses.normalize(request.email());
        String passwordHash = passwordEncoder.encode(request.password());
        Optional<UserEntity> existing = findByEmail(email);

        if (existing.isPresent()) {
            if (!accountEmails.areEnabled()) {
                throw new IllegalArgumentException("Email is already registered");
            }
            accountEmails.sendAlreadyRegistered(email);
            return AuthResponse.checkEmail();
        }

        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setDisplayName(request.displayName().trim());
        user.setRole(UserRole.USER);
        UserEntity savedUser = userRepository.save(user);

        if (accountEmails.areEnabled()) {
            accountEmails.sendVerification(savedUser.getId());
            return AuthResponse.checkEmail();
        }
        return signedIn(savedUser);
    }

    public AuthResponse login(LoginRequest request) {
        Optional<UserEntity> user = findByEmail(EmailAddresses.normalize(request.email()))
                .filter(UserEntity::hasPassword);
        String expectedHash = user.map(UserEntity::getPasswordHash).orElse(unmatchablePasswordHash);
        if (!passwordEncoder.matches(request.password(), expectedHash) || user.isEmpty()) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        return signedIn(user.get());
    }

    public Map<String, Object> getUserProfile(UUID userId) {
        return toProfileMap(requireUser(userId));
    }

    @Transactional
    public Map<String, Object> updateProfile(UUID userId, UpdateProfileRequest changes) {
        UserEntity user = requireUser(userId);
        if (changes.shareName() != null) {
            user.setShareName(cleanShareName(changes.shareName()));
        }
        if (changes.shareResume() != null) {
            user.setShareResume(changes.shareResume());
            if (changes.shareResume()) {
                user.setProfileVisibility("PUBLIC");
            }
        }
        if (changes.profileVisibility() != null) {
            user.setProfileVisibility(changes.profileVisibility());
            if (!user.isScoreShared()) {
                user.setShareResume(false);
            }
        }
        return toProfileMap(userRepository.save(user));
    }

    private Optional<UserEntity> findByEmail(String email) {
        return userRepository.findFirstByEmailIgnoreCaseOrderByEmailVerifiedAtAscCreatedAtAsc(email);
    }

    private UserEntity requireUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    private AuthResponse signedIn(UserEntity user) {
        boolean legacy = sessionProperties.legacyTokens();
        return new AuthResponse(
                AuthResponse.Status.SIGNED_IN,
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                legacy ? jwtService.generateToken(user) : null,
                legacy ? jwtService.expirationInstant() : null
        );
    }

    private static String cleanShareName(String raw) {
        String cleaned = raw.replaceAll("[\\p{Cntrl}\\s]+", " ").trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    private Map<String, Object> toProfileMap(UserEntity user) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("userId", user.getId());
        profile.put("email", user.getEmail());
        profile.put("emailVerified", user.isEmailVerified());
        profile.put("emailEnabled", accountEmails.areEnabled());
        profile.put("hasPassword", user.hasPassword());
        profile.put("displayName", user.getDisplayName());
        profile.put("profileVisibility", user.getProfileVisibility());
        profile.put("shareName", user.getShareName());
        profile.put("shareResume", user.isShareResume());
        profile.put("role", user.getRole().name());
        profile.put("resumeCredits", user.getResumeCredits());
        profile.put("reportsToNextCredit", JobReportService.REPORTS_PER_CREDIT - user.getReportCreditProgress());
        return profile;
    }
}
