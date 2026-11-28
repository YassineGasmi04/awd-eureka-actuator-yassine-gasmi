package tn.esprit.apigateway.loadbalancer;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.loadbalancer.core.RandomLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ReactorLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

/**
 * Configuration du load balancer utilisee pour le service "candidat" (voir CandidatLoadBalancerConfig).
 * Pas d'annotation @Configuration : elle est chargee seulement dans le contexte du client "candidat".
 */
public class RandomLoadBalancerConfiguration {

    @Bean
    public ReactorLoadBalancer<ServiceInstance> randomLoadBalancer(Environment environment,
                                                                   LoadBalancerClientFactory factory) {
        // Nom du service concerne ("candidat"), fourni par Spring Cloud LoadBalancer
        String name = environment.getProperty(LoadBalancerClientFactory.PROPERTY_NAME);
        // RandomLoadBalancer : choisit une instance au hasard parmi celles fournies par Eureka
        return new RandomLoadBalancer(
                factory.getLazyProvider(name, ServiceInstanceListSupplier.class), name);
    }
}
