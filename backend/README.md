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

Raccourcis Windows (dossier `outils-windows/` à côté de `backend/`) : `1-installer-meeting.bat`,
`2-installer-notification.bat`, puis `meeting-8083.bat`, `meeting-8093.bat`, `notification-8084.bat`, `notification-8094.bat`.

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
| Meeting | `$env:PORT=8093; npm start` (dans un 2ᵉ terminal) ou double-clic sur `outils-windows/meeting-8093.bat` |
| Notification | `$env:PORT=8094; python -m app.main` (dans un 2ᵉ terminal, venv activé) ou double-clic sur `outils-windows/notification-8094.bat` |

Candidat utilise une base H2 en mémoire : chaque instance a ses propres données.

### Vérification
- Dashboard : http://localhost:8761 → CANDIDAT, JOB, CANDIDATURE, MEETING et NOTIFICATION visibles,
  avec 2 instances pour MEETING (`meeting:8083`, `meeting:8093`) et NOTIFICATION (`notification:8084`, `notification:8094`).
- Registre : http://localhost:8761/eureka/apps/NOTIFICATION → pour chaque instance,
  `healthCheckUrl` = `http://localhost:808x/health` et `statusPageUrl` = `http://localhost:808x/info`.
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
| http://localhost:8081/actuator/loggers/com.awd.candidat | niveau de log du package (modifiable à chaud, voir plus bas) |
| http://localhost:8083/health, http://localhost:8083/info | santé et infos de Meeting |
| http://localhost:8084/health, http://localhost:8084/info | santé et infos de Notification |
| http://localhost:8761/eureka/apps/NOTIFICATION | `healthCheckUrl` et `statusPageUrl` de chaque instance |

### Panne de la base MySQL (Job)
1. Arrêter MySQL dans XAMPP / WAMP.
2. http://localhost:8082/actuator/health → `"status":"DOWN"` (composant `db` DOWN, code HTTP 503).
3. Dashboard Eureka → **JOB** passe **DOWN** (grâce à `eureka.client.healthcheck.enabled=true`).
4. Redémarrer MySQL → Job repasse **UP** (après le prochain heartbeat, ≈ 30 s).

Résultat obtenu (MySQL arrêté) – `GET http://localhost:8082/actuator/health` → **HTTP 503** :
```json
{"status":"DOWN","components":{"db":{"status":"DOWN","details":{"error":"org.springframework.jdbc.CannotGetJdbcConnectionException: Failed to obtain JDBC Connection"}},"discoveryComposite":{"status":"UP"},"diskSpace":{"status":"UP"},"ping":{"status":"UP"},"refreshScope":{"status":"UP"}}}
```
Dashboard Eureka pendant la panne : **JOB DOWN**, alors que les autres services restent UP
(on voit aussi les 2 instances de MEETING et de NOTIFICATION) :

![JOB DOWN dans Eureka](captures/eureka-job-down.png)

Après le redémarrage de MySQL, `/actuator/health` de Job renvoie de nouveau `"db":{"status":"UP","details":{"database":"MySQL"}}`
et JOB repasse **UP** dans Eureka au heartbeat suivant.

Remarque : le message rouge « EMERGENCY! EUREKA MAY BE INCORRECTLY CLAIMING INSTANCES ARE UP… » est normal
en local : c'est le mode d'auto-préservation d'Eureka (peu de renouvellements par rapport au seuil attendu).

### Changer le niveau des logs sans redémarrer (`/actuator/loggers`)
Testé sur Candidat : `effectiveLevel` passe de **INFO** à **DEBUG** (réponse 204), puis revient à **INFO**, sans redémarrage.
```powershell
# Lire le niveau actuel
curl.exe http://localhost:8081/actuator/loggers/com.awd.candidat
# Passer en DEBUG à chaud
curl.exe -X POST http://localhost:8081/actuator/loggers/com.awd.candidat -H "Content-Type: application/json" -d '{\"configuredLevel\":\"DEBUG\"}'
# Revenir au niveau par défaut
curl.exe -X POST http://localhost:8081/actuator/loggers/com.awd.candidat -H "Content-Type: application/json" -d '{\"configuredLevel\":null}'
```

### Question sur `/actuator/metrics`
Scénario exécuté sur Candidat : 1 création (`POST /api/candidates` → 201), 5 appels à la liste
(`GET /api/candidates` → 200), 1 appel à un candidat inexistant (`GET /api/candidates/999` → 404),
en plus des appels à Swagger et à Actuator. Puis lecture de
http://localhost:8081/actuator/metrics/http.server.requests.

| Question | Réponse (mesurée le 27/11/2026) |
|---|---|
| Combien de requêtes HTTP Candidat a-t-il traitées (mesure `COUNT`) ? | **31 requêtes** (toutes URI confondues : API, Swagger, Actuator), dont **6** sur `/api/candidates` (`?tag=uri:/api/candidates`) |
| Durée de la requête la plus lente (mesure `MAX`) ? | **0,268 s** (≈ 268 ms, la première requête, plus lente car la JVM « chauffe ») ; sur `/api/candidates` seul : **0,099 s** |
| Que donne `?tag=status:200` ? | La même métrique **filtrée sur les réponses 200** : **COUNT = 20**. Les autres requêtes ne sont pas comptées : la création (201), le candidat inexistant (404) et les redirections de Swagger (302). Les tags disponibles (`status`, `uri`, `method`, `outcome`…) permettent ce filtrage. |

Remarque : la mesure a été faite quand l'API s'appelait encore `/mic1/...`. Elle a ensuite été renommée
en `/api/candidates` et `/api/addresses` à la demande de l'enseignante (les valeurs ne changent pas).
Les valeurs changent à chaque exécution (elles dépendent du nombre d'appels et de la machine).


## Tests automatiques
| Service | Commande |
|---|---|
| Candidat, Job, Candidature | `mvn test` (Eureka désactivé pendant les tests) |
| Meeting | `npm test` (7 tests, dont `/health`, `/info` et la configuration Eureka) |
| Notification | `pip install -r requirements-dev.txt` puis `pytest` (7 tests) |
