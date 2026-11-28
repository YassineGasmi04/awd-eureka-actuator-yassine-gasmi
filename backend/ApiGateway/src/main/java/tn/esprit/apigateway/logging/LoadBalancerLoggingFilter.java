package tn.esprit.apigateway.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;

/**
 * Partie 3 - questions 2.b et 3 : ecrit dans la console, pour chaque requete routee avec "lb://",
 * l'instance choisie par le load balancer et l'algorithme utilise. Exemple :
 *
 *   [LoadBalancer] route=Candidat service=candidat algorithme=RoundRobinLoadBalancer -> instance 192.168.1.109:8081
 *
 * En lancant 2 instances de Candidat, on observe l'alternance (Round Robin) ou un ordre aleatoire (Random).
 */
@Component
public class LoadBalancerLoggingFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(LoadBalancerLoggingFilter.class);

    private final LoadBalancerClientFactory loadBalancerClientFactory;

    public LoadBalancerLoggingFilter(LoadBalancerClientFactory loadBalancerClientFactory) {
        this.loadBalancerClientFactory = loadBalancerClientFactory;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
        URI target = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);

        if (route != null && target != null && "lb".equals(route.getUri().getScheme())) {
            String service = route.getUri().getHost();
            Object balancer = loadBalancerClientFactory.getInstance(service);
            String algorithme = balancer != null ? balancer.getClass().getSimpleName() : "inconnu";
            log.info("[LoadBalancer] route={} service={} algorithme={} -> instance {}:{}",
                    route.getId(), service, algorithme, target.getHost(), target.getPort());
        }
        return chain.filter(exchange);
    }

    /** Juste apres le filtre du load balancer (ordre 10150), qui a deja remplace lb://... par l'instance choisie. */
    @Override
    public int getOrder() {
        return 10151;
    }
}
