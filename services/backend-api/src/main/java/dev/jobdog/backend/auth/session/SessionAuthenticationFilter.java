package dev.jobdog.backend.auth.session;

import dev.jobdog.backend.auth.AuthenticatedUser;
import dev.jobdog.backend.auth.JwtService;
import dev.jobdog.backend.user.UserEntity;
import dev.jobdog.backend.user.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class SessionAuthenticationFilter extends OncePerRequestFilter {

    private static final Duration LAST_SEEN_THROTTLE = Duration.ofMinutes(10);

    private final SessionService sessions;
    private final SessionCookie cookie;
    private final SessionProperties properties;
    private final JwtService jwtService;
    private final UserRepository users;

    public SessionAuthenticationFilter(SessionService sessions,
                                       SessionCookie cookie,
                                       SessionProperties properties,
                                       JwtService jwtService,
                                       UserRepository users) {
        this.sessions = sessions;
        this.cookie = cookie;
        this.properties = properties;
        this.jwtService = jwtService;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        cookie.read(request)
                .flatMap(sessions::findUser)
                .or(() -> findLegacyUser(request))
                .ifPresent(user -> authenticate(user, request));
        filterChain.doFilter(request, response);
    }

    private Optional<UserEntity> findLegacyUser(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (!properties.legacyTokens() || header == null || !header.startsWith("Bearer ")) {
            return Optional.empty();
        }
        String token = header.substring(7);
        try {
            UUID userId = jwtService.extractUserId(token);
            return users.findById(userId).filter(user -> jwtService.isTokenValid(token, user));
        } catch (RuntimeException invalidToken) {
            return Optional.empty();
        }
    }

    private void authenticate(UserEntity user, HttpServletRequest request) {
        recordActivity(user.getId());
        var authentication = new UsernamePasswordAuthenticationToken(
                new AuthenticatedUser(user.getId(), user.getEmail(), user.getRole()),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        );
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
    }

    private void recordActivity(UUID userId) {
        try {
            Instant now = Instant.now();
            users.touchLastSeen(userId, now, now.minus(LAST_SEEN_THROTTLE));
        } catch (RuntimeException exception) {
            logger.debug("Could not record activity", exception);
        }
    }
}
