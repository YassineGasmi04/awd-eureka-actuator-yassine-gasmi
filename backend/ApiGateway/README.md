# Atelier n°6 – API Gateway (Module AWD)

Travail réalisé seul par **Yassine Gasmi**.

Projet Spring Boot `ApiGateway` (Spring Boot 4.2, Spring Cloud 2026.0, **Spring Cloud Gateway WebFlux** + **Eureka Discovery Client**),
point d'entrée unique vers les microservices **Candidat** et **Job**.

| Composant | Port | URL |
|---|---|---|
| Eureka Server | 8761 | http://localhost:8761 |
| **API Gateway** | **9000** | http://localhost:9000 *(l'énoncé propose 8085, déjà utilisé par Candidature)* |
| Candidat (2 instances) | 8081 et 8091 | context-path `/candidat` |
| Job | 8082 | — |

Ordre de démarrage : Eureka → Job → Candidat (8081 puis 8091) → ApiGateway.

## Partie 1 – Création du projet
Starters **Gateway** (`spring-cloud-starter-gateway-server-webflux`) et **Eureka Discovery Client**, annotation
`@EnableDiscoveryClient` sur `ApiGatewayApplication`. La Gateway apparaît dans Eureka sous le nom **APIGATEWAY**.

## Partie 2 – Configuration statique
La Gateway pointe directement vers l'adresse du microservice, sans Eureka (simple, mais casse si le port change).
Les deux méthodes sont écrites en commentaire, pour référence, dans `ApiGatewayApplication.java` (méthode 1) et
`application.properties` (méthode 2) :
```java
.route("Candidat", r -> r.path("/candidat/**").uri("http://localhost:8081"))
```
```properties
spring.cloud.gateway.server.webflux.routes[0].id=CANDIDAT
spring.cloud.gateway.server.webflux.routes[0].uri=http://localhost:8081
spring.cloud.gateway.server.webflux.routes[0].predicates[0]=Path=/candidat/**
```
Remarque : depuis Spring Cloud Gateway 4.3, le préfixe des propriétés est `spring.cloud.gateway.server.webflux.routes`
(l'ancien `spring.cloud.gateway.routes` de l'énoncé est obsolète).

## Partie 3 – Configuration dynamique avec Eureka
Routes utilisées (méthode 1, `ApiGatewayApplication.java`) :
```java
.route("Candidat", r -> r.path("/candidat/**").uri("lb://candidat"))
.route("Job", r -> r.path("/jobs/**").filters(f -> f.stripPrefix(1)).uri("lb://job"))
```
- `lb://candidat` : la Gateway demande à Eureka les instances de `candidat`, puis le load balancer en choisit une.
- Candidat a un `context-path` `/candidat` : le chemin est transmis tel quel (`/candidat/api/candidates`).
- Job n'en a pas : `StripPrefix=1` retire `/jobs` (`/jobs/api/jobs/1` → `/api/jobs/1`).

**2.a – Visualiser le routage** : `logging.level.org.springframework.cloud.gateway=DEBUG` et
`logging.level.reactor.netty.http.client=DEBUG`. J'ai ajouté un filtre global, `LoadBalancerLoggingFilter`, qui écrit pour
chaque requête l'instance choisie et l'algorithme utilisé. Les logs sont aussi copiés dans `logs/gateway.log`.

### Question 2.b – Algorithme de load balancing par défaut
Test : 2 instances de Candidat (8081 et 8091), 8 requêtes `GET http://localhost:9000/candidat/api/candidates`,
**sans configuration particulière** (`gateway.loadbalancer.candidat.random=false`) :
```
2026-11-28T15:15:20.196 [LoadBalancer] route=Candidat service=candidat algorithme=RoundRobinLoadBalancer -> instance 192.168.1.5:8091
2026-11-28T15:15:20.541 [LoadBalancer] route=Candidat service=candidat algorithme=RoundRobinLoadBalancer -> instance 192.168.1.5:8081
2026-11-28T15:15:20.854 [LoadBalancer] route=Candidat service=candidat algorithme=RoundRobinLoadBalancer -> instance 192.168.1.5:8091
2026-11-28T15:15:21.166 [LoadBalancer] route=Candidat service=candidat algorithme=RoundRobinLoadBalancer -> instance 192.168.1.5:8081
2026-11-28T15:15:21.482 [LoadBalancer] route=Candidat service=candidat algorithme=RoundRobinLoadBalancer -> instance 192.168.1.5:8091
2026-11-28T15:15:21.799 [LoadBalancer] route=Candidat service=candidat algorithme=RoundRobinLoadBalancer -> instance 192.168.1.5:8081
2026-11-28T15:15:22.115 [LoadBalancer] route=Candidat service=candidat algorithme=RoundRobinLoadBalancer -> instance 192.168.1.5:8091
2026-11-28T15:15:22.429 [LoadBalancer] route=Candidat service=candidat algorithme=RoundRobinLoadBalancer -> instance 192.168.1.5:8081
2026-11-28T15:15:22.760 [LoadBalancer] route=Job service=job algorithme=RoundRobinLoadBalancer -> instance 192.168.1.5:8082
2026-11-28T15:15:22.775 [LoadBalancer] route=Job service=job algorithme=RoundRobinLoadBalancer -> instance 192.168.1.5:8082
2026-11-28T15:15:22.788 [LoadBalancer] route=Job service=job algorithme=RoundRobinLoadBalancer -> instance 192.168.1.5:8082
```
**Réponse : Round Robin** (`RoundRobinLoadBalancer` de Spring Cloud LoadBalancer). Les requêtes sont envoyées
**à tour de rôle** à chaque instance : 8091, 8081, 8091, 8081… L'alternance est strictement régulière.
Job, qui n'a qu'une instance, utilise aussi `RoundRobinLoadBalancer`.

### Question 3 – Autres algorithmes et test de Random sur Candidat uniquement
**Algorithmes existants** :
- **Spring Cloud LoadBalancer** (utilisé ici) : **Round Robin** (par défaut) et **Random**. On peut aussi influencer le
  choix avec des `ServiceInstanceListSupplier` : **Weighted** (poids par instance), **Zone Preference** (même zone),
  **Health Check** (instances saines seulement), **Same Instance Preference**, **Request-based Sticky Session**, **Hint-based**.
- **Netflix Ribbon** (ancien, abandonné) : Round Robin, Random, **Weighted Response Time**, **Zone Avoidance**,
  **Best Available**, **Availability Filtering**, **Retry**.
- Autres stratégies classiques : **Least Connections**, **IP Hash**.

**Configuration de Random pour Candidat uniquement** (package `tn.esprit.apigateway.loadbalancer`) :
```java
@Configuration
@ConditionalOnProperty(name = "gateway.loadbalancer.candidat.random", havingValue = "true")
@LoadBalancerClient(name = "candidat", configuration = RandomLoadBalancerConfiguration.class)
public class CandidatLoadBalancerConfig { }

public class RandomLoadBalancerConfiguration {   // pas de @Configuration : sinon appliqué à tous les services
    @Bean
    public ReactorLoadBalancer<ServiceInstance> randomLoadBalancer(Environment env, LoadBalancerClientFactory factory) {
        String name = env.getProperty(LoadBalancerClientFactory.PROPERTY_NAME);
        return new RandomLoadBalancer(factory.getLazyProvider(name, ServiceInstanceListSupplier.class), name);
    }
}
```
Activé par `gateway.loadbalancer.candidat.random=true` dans `application.properties` (`false` = retour au Round Robin).

**Logs obtenus** (Random activé, 2 instances de Candidat) :
```
2026-11-28T15:08:44.401 [LoadBalancer] route=Candidat service=candidat algorithme=RandomLoadBalancer -> instance 192.168.1.5:8091
2026-11-28T15:08:46.405 [LoadBalancer] route=Candidat service=candidat algorithme=RandomLoadBalancer -> instance 192.168.1.5:8091
2026-11-28T15:08:46.612 [LoadBalancer] route=Candidat service=candidat algorithme=RandomLoadBalancer -> instance 192.168.1.5:8091
2026-11-28T15:08:50.005 [LoadBalancer] route=Candidat service=candidat algorithme=RandomLoadBalancer -> instance 192.168.1.5:8081
2026-11-28T15:08:50.217 [LoadBalancer] route=Candidat service=candidat algorithme=RandomLoadBalancer -> instance 192.168.1.5:8081
2026-11-28T15:08:51.511 [LoadBalancer] route=Candidat service=candidat algorithme=RandomLoadBalancer -> instance 192.168.1.5:8091
2026-11-28T15:08:51.705 [LoadBalancer] route=Candidat service=candidat algorithme=RandomLoadBalancer -> instance 192.168.1.5:8091
2026-11-28T15:08:52.751 [LoadBalancer] route=Candidat service=candidat algorithme=RandomLoadBalancer -> instance 192.168.1.5:8081
2026-11-28T15:08:52.900 [LoadBalancer] route=Candidat service=candidat algorithme=RandomLoadBalancer -> instance 192.168.1.5:8091
2026-11-28T15:08:54.164 [LoadBalancer] route=Candidat service=candidat algorithme=RandomLoadBalancer -> instance 192.168.1.5:8081
2026-11-28T15:08:54.323 [LoadBalancer] route=Candidat service=candidat algorithme=RandomLoadBalancer -> instance 192.168.1.5:8081
2026-11-28T15:11:32.905 [LoadBalancer] route=Candidat service=candidat algorithme=RandomLoadBalancer -> instance 192.168.1.5:8091
```
L'ordre devient **irrégulier** : la même instance peut être choisie plusieurs fois de suite (8091, 8091, 8091 puis
8081, 8081…). Sur l'ensemble du test : **21 requêtes vers 8081 et 19 vers 8091**. Pendant ce temps, les requêtes vers
**Job restent en `RoundRobinLoadBalancer`**, ce qui prouve que Random ne s'applique **qu'au service Candidat**.

### Statique ou dynamique ?
| | Statique `uri("http://localhost:8081")` | Dynamique `uri("lb://candidat")` |
|---|---|---|
| Eureka | non nécessaire | nécessaire |
| Changement de port / d'IP | la route ne marche plus | pris en compte automatiquement |
| Plusieurs instances / load balancing | non | oui (Round Robin, Random…) |

## Partie 4 – Documentation et tests
**Swagger dans chaque microservice** (springdoc, déjà présent) :
- Candidat : http://localhost:8081/candidat/swagger-ui.html
- Job : http://localhost:8082/swagger-ui.html

**Portail Swagger unifié** au niveau de la Gateway (dépendance `springdoc-openapi-starter-webflux-ui`, car la Gateway est en WebFlux) :
```properties
springdoc.swagger-ui.urls[0].name=Candidat
springdoc.swagger-ui.urls[0].url=/candidat/v3/api-docs
springdoc.swagger-ui.urls[1].name=Job
springdoc.swagger-ui.urls[1].url=/jobs/v3/api-docs
```
👉 **http://localhost:9000/swagger-ui.html**, menu « Select a definition » : Candidat / Job.
Les api-docs sont récupérées **via les routes de la Gateway**. Pour que « Try it out » passe aussi par la Gateway :
Candidat déclare un serveur relatif (`/candidat`) et Job propose le serveur « Via l'API Gateway » (`http://localhost:9000/jobs`).

**Collection Postman** : [`postman/Atelier_API_Gateway.postman_collection.json`](postman/Atelier_API_Gateway.postman_collection.json),
10 requêtes, **toutes via la Gateway (port 9000)**, avec des tests automatiques (code 200/201 et contenu de la réponse) :

| Microservice | Requêtes |
|---|---|
| Candidat | créer un candidat (201), lister, récupérer par id, ajouter un job aux favoris, lister les favoris |
| Job | lister les jobs, récupérer le job 1, lister les catégories |
| Documentation | `/candidat/v3/api-docs`, `/jobs/v3/api-docs` |

Les 10 requêtes ont été rejouées avec succès le 28/11/2026. Import dans Postman : *Import* → fichier `.json` → *Run collection*.

## Captures
Les captures d'écran du rendu sont dans [`../captures/`](../captures/) : portail Swagger unifié et logs du load balancer.
