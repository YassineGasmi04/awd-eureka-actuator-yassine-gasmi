package com.awd.candidat.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    // Atelier Keycloak : endpoint qui delivre les tokens (realm JobBoardKeycloack)
    private static final String TOKEN_URL =
            "http://localhost:8089/realms/JobBoardKeycloack/protocol/openid-connect/token";

    @Bean
    public OpenAPI candidatOpenApi(@Value("${server.servlet.context-path:}") String contextPath) {
        // URL RELATIVE ("/candidat") : le bouton "Try it out" marche aussi bien en direct
        // (http://localhost:8081/candidat/...) que depuis le Swagger unifie de la Gateway
        // (http://localhost:9000/candidat/...), car la route de la Gateway garde le meme chemin.
        String url = contextPath.isEmpty() ? "/" : contextPath;
        return new OpenAPI()
                .info(new Info()
                        .title("Candidat Microservice API")
                        .version("1.0.0")
                        .description("REST API to manage candidates and their addresses " +
                                "(one-to-one relationship: each candidate has at most one address).")
                        .contact(new Contact().name("Badia Abouhdid")))
                .servers(List.of(new Server().url(url).description("Service Candidat (direct ou via la Gateway)")))
                // Atelier Keycloak : bouton "Authorize" de Swagger -> token Keycloak
                .components(new Components().addSecuritySchemes("keycloak", new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .description("Token Keycloak - client apiGateway")
                        .flows(new OAuthFlows()
                                // Compte technique (sans role) : client_id + client_secret
                                .clientCredentials(new OAuthFlow().tokenUrl(TOKEN_URL).scopes(new Scopes()))
                                // Utilisateur (ahmed / amine) : username + password + client_id + client_secret
                                .password(new OAuthFlow().tokenUrl(TOKEN_URL).scopes(new Scopes())))))
                .addSecurityItem(new SecurityRequirement().addList("keycloak"));
    }
}