package com.blood.bloodlink.config;

import com.blood.bloodlink.enums.Role;
import com.blood.bloodlink.exception.ApiException;
import com.blood.bloodlink.security.*;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.*;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.web.client.RestClientException;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class SecurityConfig {
    private static final String FAILURE = SecurityConfig.class.getName() + ".failure";
    private static final Logger DIAGNOSTIC = LoggerFactory.getLogger("bloodlink.auth.diagnostic");

    @Bean
    JwtDecoder jwtDecoder(@Value("${CLERK_ISSUER_URI}") String issuer,
                          @Value("${CLERK_JWK_SET_URI}") String jwks,
                          @Value("${CLERK_AUDIENCE:bloodlink-api}") String audience,
                          @Value("${CLERK_AUTHORIZED_PARTIES}") String parties) {
        if (audience.isBlank()) throw new IllegalArgumentException("CLERK_AUDIENCE est requis.");
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwks)
                .jwsAlgorithm(SignatureAlgorithm.RS256).build();
        decoder.setJwtValidator(ClerkJwtValidators.forApi(issuer, audience, Set.copyOf(CorsConfig.origins(parties))));
        return token -> {
            try {
                return decoder.decode(token);
            } catch (JwtValidationException error) {
                // The validators already report fixed diagnostic categories.
                throw error;
            } catch (JwtException error) {
                Throwable cause = error;
                while (cause != null && !(cause instanceof RestClientException)) cause = cause.getCause();
                DIAGNOSTIC.debug("Clerk JWT rejected: {}",
                        cause == null ? "DECODER_REJECTED" : "JWKS_REQUEST_FAILED");
                throw error;
            }
        };
    }

    @Bean
    @org.springframework.core.annotation.Order(1)
    SecurityFilterChain securityFilterChain(HttpSecurity http, LocalAccountGuard guard) throws Exception {
        http.securityMatcher("/api/**")
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, error) -> {
                            DIAGNOSTIC.debug("Clerk authentication rejected: BEARER_MISSING");
                            unauthenticated(response);
                        })
                        .accessDeniedHandler((request, response, error) -> {
                            if (request.getAttribute(FAILURE) instanceof ApiException failure) {
                                writeError(response, failure.status(), failure.code());
                            } else {
                                writeError(response, 403, "FORBIDDEN");
                            }
                        }))
                .authorizeHttpRequests(routes -> routes
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/users/me").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/users/onboarding").authenticated()
                        .requestMatchers("/api/admin/**").access(localRole(guard, Role.ADMIN))
                        .anyRequest().access(localRole(guard, Role.USER)))
                .oauth2ResourceServer(resource -> resource.jwt(Customizer.withDefaults())
                        .authenticationEntryPoint((request, response, error) -> {
                            DIAGNOSTIC.debug("Clerk authentication rejected: BEARER_REJECTED");
                            unauthenticated(response);
                        }));
        return http.build();
    }

    @Bean
    @org.springframework.core.annotation.Order(2)
    SecurityFilterChain denyOtherRequests(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(routes -> routes.dispatcherTypeMatchers(DispatcherType.ERROR)
                .permitAll().anyRequest().denyAll()).build();
    }

    private AuthorizationManager<RequestAuthorizationContext> localRole(LocalAccountGuard guard, Role role) {
        return (authentication, context) -> {
            if (!(authentication.get() instanceof JwtAuthenticationToken jwt)) {
                return new AuthorizationDecision(false);
            }
            try {
                guard.requireRole(jwt.getToken(), role);
                return new AuthorizationDecision(true);
            } catch (ApiException failure) {
                context.getRequest().setAttribute(FAILURE, failure);
            } catch (DataAccessResourceFailureException | CannotCreateTransactionException failure) {
                context.getRequest().setAttribute(FAILURE,
                        new ApiException(503, "SERVICE_UNAVAILABLE", "Service temporairement indisponible."));
            }
            return new AuthorizationDecision(false);
        };
    }

    private static void unauthenticated(HttpServletResponse response) throws IOException {
        response.setHeader("WWW-Authenticate", "Bearer");
        writeError(response, 401, "UNAUTHENTICATED");
    }

    private static void writeError(HttpServletResponse response, int status, String code) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"status\":" + status + ",\"code\":\"" + code
                + "\",\"message\":\"La requête a été refusée.\"}");
    }
}
