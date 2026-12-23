package dev.jobdog.backend.auth.social;

import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class SocialUserService extends DefaultOAuth2UserService {

    private final GitHubEmails gitHubEmails;

    public SocialUserService(GitHubEmails gitHubEmails) {
        this.gitHubEmails = gitHubEmails;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest request) throws OAuth2AuthenticationException {
        OAuth2User user = super.loadUser(request);
        if (!SocialProfileReader.GITHUB.equals(request.getClientRegistration().getRegistrationId())) {
            return user;
        }
        Map<String, Object> attributes = new LinkedHashMap<>(user.getAttributes());
        try {
            attributes.put(SocialProfileReader.VERIFIED_EMAILS,
                    gitHubEmails.findVerified(request.getAccessToken().getTokenValue()));
        } catch (RestClientException exception) {
            throw new OAuth2AuthenticationException(new OAuth2Error("github_emails_unavailable"), exception);
        }
        String nameAttribute = request.getClientRegistration()
                .getProviderDetails().getUserInfoEndpoint().getUserNameAttributeName();
        return new DefaultOAuth2User(user.getAuthorities(), attributes, nameAttribute);
    }
}
