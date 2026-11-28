package tn.esprit.apigateway.loadbalancer;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

/**
 * Partie 3 - question 3 : algorithme Random applique UNIQUEMENT au service "candidat".
 *
 * Les autres services (job...) gardent l'algorithme par defaut (Round Robin).
 * Active par la propriete gateway.loadbalancer.candidat.random=true (application.properties) :
 * mettre false pour revenir au comportement par defaut et refaire l'observation de la question 2.b.
 *
 * Attention : la classe passee dans "configuration" (RandomLoadBalancerConfiguration) ne doit PAS
 * etre annotee @Configuration, sinon son bean serait applique a tous les services.
 */
@Configuration
@ConditionalOnProperty(name = "gateway.loadbalancer.candidat.random", havingValue = "true")
@LoadBalancerClient(name = "candidat", configuration = RandomLoadBalancerConfiguration.class)
public class CandidatLoadBalancerConfig {
}
