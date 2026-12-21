package tn.esprit.apigateway.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(ex -> ex
                        .pathMatchers("/eureka/**").permitAll()
                        .pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/webjars/**", "/v3/api-docs/**",
                                "/candidat/v3/api-docs/**", "/jobs/v3/api-docs/**").permitAll()
                        // Lecture : user ou admin
                        .pathMatchers(HttpMethod.GET, "/candidat/**").hasAnyRole("user", "admin")
                        // POST, PUT, DELETE : admin seulement (la regle GET est testee avant)
                        .pathMatchers("/candidat/**").hasRole("admin")
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(jwtConverter())))
                .build();
    }

    /** Transforme resource_access.apiGateway.roles du token en autorites ROLE_admin / ROLE_user. */
    @Bean
    @SuppressWarnings("unchecked")
    ReactiveJwtAuthenticationConverter jwtConverter() {
        var conv = new ReactiveJwtAuthenticationConverter();
        conv.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> res = jwt.getClaim("resource_access");
            if (res == null || res.get("apiGateway") == null) {
                return Flux.empty();
            }
            Map<String, List<String>> client = (Map<String, List<String>>) res.get("apiGateway");
            List<String> roles = client.get("roles");
            if (roles == null) {
                return Flux.empty();
            }
            return Flux.fromIterable(roles)
                    .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r));
        });
        return conv;
    }
}