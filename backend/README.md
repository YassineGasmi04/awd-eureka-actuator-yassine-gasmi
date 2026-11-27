# Architecture Web Distribuée – Ateliers Eureka & Actuator

## Auteur
Travail réalisé seul par **Yassine Gasmi**.

## Architecture
Tous les microservices s'enregistrent auprès du même serveur Eureka et se retrouvent grâce à leur nom
(`spring.application.name` ou nom déclaré par le client Node.js / Python).

| Microservice | Technologie | Port | Nom dans Eureka | Santé | Infos |
|---|---|---|---|---|---|
| Eureka Server | Spring Boot | 8761 | – | – | – |
| Candidat | Spring Boot + H2 | 8081 | CANDIDAT | `/actuator/health` (+ indicateur `candidatData`) | `/actuator/info` |
| Job | Spring Boot + MySQL | 8082 | JOB | `/actuator/health` (composant `db`) | `/actuator/info` |
| Candidature | Spring Boot | 8085 | CANDIDATURE | `/actuator/health` | `/actuator/info` |
| Meeting | Node.js / Express | 8083 | MEETING | `/health` | `/info` |
| Notification | Python / FastAPI | 8084 | NOTIFICATION | `/health` | `/info` |

```
backend/
├── eureka-server/            serveur Eureka (@EnableEurekaServer)
└── microservices/
    ├── candidat/             client Eureka + Actuator + HealthIndicator personnalisé
    ├── job/                  client Eureka + Actuator (santé MySQL)
    ├── canditature/          client Eureka + Actuator (nom Eureka : CANDIDATURE)
    ├── meeting/              eureka-js-client + /health + /info
    └── notification/         py-eureka-client + /health + /info
```

## Ordre de démarrage
1. **MySQL** (XAMPP ou WAMP) – pour Job.
2. **Eureka** : `eureka-server` → `EurekaApplication` → http://localhost:8761
3. **Candidat**, **Job**, **Candidature** : lancer `CandidatApplication`, `JobApplication`, `CanditatureApplication`.
4. **Meeting** :
   ```powershell
   cd microservices/meeting
   npm install
   npm start
   ```
5. **Notification** :
   ```powershell
   cd microservices/notification
   python -m venv venv
   .\venv\Scripts\Activate.ps1
   python -m pip install -r requirements.txt
   python -m app.main
   ```

## Atelier 1 – Eureka

### Ce qui a été fait
- **Eureka Server** : dépendance `spring-cloud-starter-netflix-eureka-server`, annotation `@EnableEurekaServer`,
  port 8761, `register-with-eureka=false` et `fetch-registry=false`.
- **Candidat, Job, Candidature** : dépendance `spring-cloud-starter-netflix-eureka-client`, `@EnableDiscoveryClient`,
  `eureka.client.service-url.defaultZone=http://localhost:8761/eureka`, `prefer-ip-address=true` et
  `instance-id=${spring.application.name}:${server.port}` pour distinguer les instances.
- **Meeting** (`src/config/eureka.js`) : `eureka-js-client`, nom **MEETING**, port lu dans `PORT`,
  désinscription à l'arrêt (Ctrl+C).
- **Notification** (`app/eureka.py`) : `py-eureka-client`, nom **NOTIFICATION**, enregistrement dans
  l'événement `lifespan` de FastAPI, `stop_async()` à l'arrêt, port lu dans `PORT`.

### Lancer plusieurs instances
| Service | Deuxième instance |
|---|---|
| Candidat | IntelliJ : *Run → Edit Configurations* → dupliquer `CandidatApplication` (*Copy Configuration*) → *Modify options → Add VM options* : `-Dserver.port=8091` |
| Meeting | `$env:PORT=8093; npm start` (dans un 2ᵉ terminal) |
| Notification | `$env:PORT=8094; python -m app.main` (dans un 2ᵉ terminal, venv activé) |

Candidat utilise une base H2 en mémoire : chaque instance a ses propres données.

### Vérification
- Dashboard : http://localhost:8761 → CANDIDAT, JOB, CANDIDATURE, MEETING et NOTIFICATION visibles,
  avec 2 instances pour MEETING et NOTIFICATION.
- Les endpoints hello répondent toujours :
  - http://localhost:8083/api/meetings/hello
  - http://localhost:8084/api/notifications/hello

**Capture du dashboard Eureka :**

![Dashboard Eureka](captures/eureka-dashboard.png)

## Atelier 2 – Observabilité avec Actuator

### Ce qui a été fait
Dans Candidat, Job et Candidature : dépendance `spring-boot-starter-actuator` et dans `application.properties` :
```properties
management.endpoints.web.exposure.include=health,info,metrics,loggers
management.endpoint.health.show-details=always
eureka.client.healthcheck.enabled=true     # le statut de /health est transmis à Eureka
management.info.env.enabled=true
info.app.name=...
info.app.version=1.0.0
info.app.description=...
```

**HealthIndicator personnalisé** (`candidat/.../health/CandidatDataHealthIndicator.java`) : composant
`candidatData` de `/actuator/health`, qui publie le nombre de candidats et d'adresses et passe **DOWN**
si les données ne sont plus lisibles.

**Meeting et Notification** : routes `GET /health` (`{"status":"UP"}`) et `GET /info` (nom et version),
déclarées dans Eureka comme `healthCheckUrl` / `statusPageUrl` (`health_check_url` / `status_page_url` en Python).
Le lien de chaque instance dans le dashboard ouvre `/info`.

### Endpoints à tester
| URL | Attendu |
|---|---|
| http://localhost:8082/actuator/health | `UP` avec `db` (MySQL), `diskSpace`, `discoveryComposite`, `ping` |
| http://localhost:8081/actuator/health | `UP` avec `candidatData` (nombre de candidats et d'adresses) |
| http://localhost:8081/actuator/info | `{"app":{"name":"candidat","version":"1.0.0",...}}` |
| http://localhost:8081/actuator/metrics/jvm.memory.used | mémoire utilisée par la JVM |
| http://localhost:8083/health, http://localhost:8083/info | santé et infos de Meeting |
| http://localhost:8084/health, http://localhost:8084/info | santé et infos de Notification |
| http://localhost:8761/eureka/apps/NOTIFICATION | `healthCheckUrl` et `statusPageUrl` de chaque instance |

### Panne de la base MySQL (Job)
1. Arrêter MySQL dans XAMPP / WAMP.
2. http://localhost:8082/actuator/health → `"status":"DOWN"` (composant `db` DOWN, code HTTP 503).
3. Dashboard Eureka → **JOB** passe **DOWN** (grâce à `eureka.client.healthcheck.enabled=true`).
4. Redémarrer MySQL → Job repasse **UP** (après le prochain heartbeat, ≈ 30 s).

![Job DOWN dans /actuator/health](captures/job-health-down.png)
![JOB DOWN dans Eureka](captures/eureka-job-down.png)

### Changer le niveau des logs sans redémarrer (`/actuator/loggers`)
```powershell
# Lire le niveau actuel
curl.exe http://localhost:8081/actuator/loggers/com.awd.candidat
# Passer en DEBUG à chaud
curl.exe -X POST http://localhost:8081/actuator/loggers/com.awd.candidat -H "Content-Type: application/json" -d '{\"configuredLevel\":\"DEBUG\"}'
# Revenir au niveau par défaut
curl.exe -X POST http://localhost:8081/actuator/loggers/com.awd.candidat -H "Content-Type: application/json" -d '{\"configuredLevel\":null}'
```

### Question sur `/actuator/metrics`
Appeler plusieurs fois http://localhost:8081/api/candidates, puis ouvrir
http://localhost:8081/actuator/metrics/http.server.requests.

| Question | Où lire la réponse | Réponse |
|---|---|---|
| Nombre de requêtes HTTP traitées | mesure `COUNT` de `http.server.requests` | _À compléter avec votre valeur_ |
| Durée de la requête la plus lente | mesure `MAX` (en secondes) | _À compléter avec votre valeur_ |
| `/actuator/metrics/http.server.requests?tag=status:200` | même métrique, filtrée sur les réponses 200 | Seules les requêtes réussies (code 200) sont comptées : `COUNT` est donc inférieur ou égal au total si certaines requêtes ont échoué (404, 400…) |

![Métrique http.server.requests](captures/metrics-http-requests.png)

## Tests automatiques
| Service | Commande |
|---|---|
| Candidat, Job, Candidature | `mvn test` (Eureka désactivé pendant les tests) |
| Meeting | `npm test` (7 tests, dont `/health`, `/info` et la configuration Eureka) |
| Notification | `pip install -r requirements-dev.txt` puis `pytest` (7 tests) |
