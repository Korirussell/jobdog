package dev.jobdog.backend.auth.social;

import dev.jobdog.backend.auth.session.SessionCookie;
import dev.jobdog.backend.auth.session.SessionService;
import dev.jobdog.backend.config.AppOAuthProperties;
import dev.jobdog.backend.user.UserEntity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class SocialLoginSuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(SocialLoginSuccessHandler.class);

    private final SocialLoginService socialLogin;
    private final SessionService sessions;
    private final SessionCookie cookie;
    private final AppOAuthProperties site;

    public SocialLoginSuccessHandler(SocialLoginService socialLogin,
                                     SessionService sessions,
                                     SessionCookie cookie,
                                     AppOAuthProperties site) {
        this.socialLogin = socialLogin;
        this.sessions = sessions;
        this.cookie = cookie;
        this.site = site;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        endHandshakeSession(request);
        response.sendRedirect(site.frontendBaseUrl() + completeSignIn(response, authentication));
    }

    private String completeSignIn(HttpServletResponse response, Authentication authentication) {
        if (!(authentication instanceof OAuth2AuthenticationToken token)) {
            return "/login?error=oauth_failed";
        }
        try {
            UserEntity user = socialLogin.signIn(
                    SocialProfileReader.read(token.getAuthorizedClientRegistrationId(), token.getPrincipal()));
            cookie.write(response, sessions.issue(user.getId()));
            return "/auth/callback";
        } catch (UnverifiedSocialEmailException exception) {
            return "/login?error=email_unverified";
        } catch (RuntimeException exception) {
            LOGGER.error("Social sign-in failed", exception);
            return "/login?error=oauth_failed";
        }
    }

    private static void endHandshakeSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }
}
