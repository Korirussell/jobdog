package dev.jobdog.backend.config;

import dev.jobdog.backend.auth.session.CrossSiteRequestFilter;
import dev.jobdog.backend.auth.session.SessionAuthenticationFilter;
import dev.jobdog.backend.auth.social.SocialLoginFailureHandler;
import dev.jobdog.backend.auth.social.SocialLoginSuccessHandler;
import dev.jobdog.backend.auth.social.SocialUserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   SessionAuthenticationFilter sessionAuthenticationFilter,
                                                   CrossSiteRequestFilter crossSiteRequestFilter,
                                                   SocialUserService socialUserService,
                                                   JsonAuthenticationEntryPoint authenticationEntryPoint,
                                                   JsonAccessDeniedHandler accessDeniedHandler,
                                                   SocialLoginSuccessHandler socialLoginSuccessHandler,
                                                   SocialLoginFailureHandler socialLoginFailureHandler) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                // OAuth2 needs a session to store the PKCE/state between the authorization
                // request and the callback. IF_REQUIRED creates one only when needed.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .oauth2Login(oauth2 -> oauth2
                        // Spring Security listens on this URI for the provider callback
                        .redirectionEndpoint(redirection ->
                                redirection.baseUri("/api/v1/auth/oauth2/callback/*"))
                        .userInfoEndpoint(userInfo -> userInfo.userService(socialUserService))
                        .successHandler(socialLoginSuccessHandler)
                        // On failure, send the browser to the frontend login page
                        .failureHandler(socialLoginFailureHandler)
                )
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/actuator/health",
                                "/api/v1/system/health",
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/logout",
                                "/api/v1/auth/me",
                                "/api/v1/auth/email/verify",
                                "/api/v1/auth/password/**",
                                "/api/v1/auth/oauth2/**",
                                "/api/v1/jobs",
                                "/api/v1/jobs/**",
                                "/api/v1/public/**",
                                "/ws/**",
                                "/oauth2/**",
                                "/login/oauth2/**"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(crossSiteRequestFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(sessionAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .headers(headers -> headers.frameOptions(Customizer.withDefaults()));

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
