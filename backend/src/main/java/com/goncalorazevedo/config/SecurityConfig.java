package com.goncalorazevedo.config;

import com.goncalorazevedo.App;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class SecurityConfig {
    private final List<String> allowedIds;
    private final List<String> allowedOrigins;
    private final String frontendUrl;

    SecurityConfig(
            @Value("${app.allowed-github-ids}") List<String> allowedIds,
            @Value("${app.allowed-origins}") List<String> allowedOrigins,
            @Value("${app.frontend-url}") String frontendUrl
    ) {
        this.allowedIds = allowedIds;
        this.allowedOrigins = allowedOrigins;
        this.frontendUrl = frontendUrl;
    }

    @Bean
    public SecurityFilterChain security(HttpSecurity http) {
        AuthorizationManager<RequestAuthorizationContext> allowlisted = (auth, ctx) -> {
            Authentication a = auth.get();
            return new AuthorizationDecision(a != null && allowedIds.contains(a.getName()));
        };

        return http
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(a -> a
                        // Otherwise a 404 turns into a 401 when Spring forwards it to /error // this is an LLM line
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/csrf").access(allowlisted)
                        .requestMatchers(HttpMethod.GET, App.SLUG_PATH, App.SLUG_PATH + "+").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        .anyRequest().access(allowlisted))
                .oauth2Login(o -> o
                        .userInfoEndpoint(u -> u.userService(allowlistedUserService()))
                        .defaultSuccessUrl(frontendUrl, true)
                        .failureUrl(frontendUrl + "?login=denied"))
                .exceptionHandling(e -> e.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .logout(l -> l.logoutSuccessHandler(
                        new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .build();
    }

    private OAuth2UserService<OAuth2UserRequest, OAuth2User> allowlistedUserService() {
        var delegate = new DefaultOAuth2UserService();
        return request -> {
            OAuth2User user = delegate.loadUser(request);
            var id = user.getAttribute("id");
            if (id == null || !allowedIds.contains(id.toString())) {
                throw new OAuth2AuthenticationException(
                        new OAuth2Error("access_denied"), "GitHub user not allowed");
            }
            return user;
        };
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(this.allowedOrigins);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        cors.setAllowedHeaders(List.of("*"));
        cors.setAllowCredentials(true);
        var src = new UrlBasedCorsConfigurationSource();
        src.registerCorsConfiguration("/**", cors);
        return src;
    }
}
