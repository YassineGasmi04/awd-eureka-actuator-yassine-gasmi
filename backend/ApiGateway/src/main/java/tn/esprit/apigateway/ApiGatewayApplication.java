package tn.esprit.apigateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }

    /*
     * Partie 2 - configuration STATIQUE (methode 1) : la Gateway pointe directement vers l'adresse
     * du microservice, sans passer par Eureka. Simple, mais si le port change, la route ne marche plus.
     *
     *   .route("Candidat", r -> r.path("/candidat/**").uri("http://localhost:8081"))
     *   .route("Job", r -> r.path("/jobs/**").filters(f -> f.stripPrefix(1)).uri("http://localhost:8082"))
     *
     * Partie 3 - configuration DYNAMIQUE (methode 1, ci-dessous) : "lb://nom" demande a Eureka la liste
     * des instances du service, puis le load balancer en choisit une a chaque requete.
     */
    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                // Candidat a un context-path "/candidat" : le chemin est transmis tel quel.
                // http://localhost:9000/candidat/api/candidates -> http://<instance>/candidat/api/candidates
                .route("Candidat", r -> r.path("/candidat/**")
                        .uri("lb://candidat"))
                // Job n'a pas de context-path : on retire "/jobs" avant de transmettre.
                // http://localhost:9000/jobs/api/jobs/1 -> http://<instance>/api/jobs/1
                .route("Job", r -> r.path("/jobs/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://job"))
                .build();
    }
}
