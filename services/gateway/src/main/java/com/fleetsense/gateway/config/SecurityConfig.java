package com.fleetsense.gateway.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                // Redirection d'erreur interne (service aval absent, etc.) : sans cela, 403 trompeur
                .requestMatchers("/error").permitAll()
                .requestMatchers("/api/vehicles/**", "/api/work-orders/**", "/api/costs/**",
                                 "/api/alerts/**", "/api/positions", "/api/cold-chain/**",
                                 "/api/assistant/**")
                    .hasAnyRole("MANAGER", "ADMIN")
                .requestMatchers("/api/missions/**")
                    .hasAnyRole("DRIVER", "MANAGER", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/orders/**", "/api/shipments/**")
                    .hasAnyRole("MANAGER", "SALES", "ADMIN")
                .requestMatchers("/api/orders/**", "/api/shipments/**")
                    .hasAnyRole("MANAGER", "ADMIN", "DRIVER")
                .anyRequest().denyAll())
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(keycloakConverter())));
        return http.build();
    }

    /** realm_access.roles (Keycloak) -> ROLE_xxx */
    private JwtAuthenticationConverter keycloakConverter() {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Object realmAccess = jwt.getClaim("realm_access");
            if (realmAccess instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> roles) {
                return roles.stream()
                    .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                    .toList();
            }
            return List.<GrantedAuthority>of();
        });
        return converter;
    }
}