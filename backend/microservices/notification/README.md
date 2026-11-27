# notification microservice

Python / FastAPI microservice, **no database**, with Swagger documentation generated automatically.
It exposes one endpoint for now; the notification logic is a TODO for students (see [TODO.md](TODO.md)).

## Run
```bash
cd chemin\vers\notification

# 1. Créer et activer l'environnement virtuel (une seule fois)
python -m venv venv
.\venv\Scripts\Activate.ps1

# 2. Installer les dépendances
python -m pip install -r requirements.txt

# 3. Lancer le microservice
python -m uvicorn app.main:app --reload --port 8084   # or: python -m app.main
```
- API: http://localhost:8084/api/notifications/hello
- Swagger UI: http://localhost:8084/swagger-ui
- OpenAPI JSON: http://localhost:8084/v3/api-docs
- ReDoc: http://localhost:8084/redoc

Port `8084` (candidat = 8081, job = 8082, meeting = 8083).

## Endpoints
| Method | Path | Response |
|---|---|---|
| GET | /api/notifications/hello | `200 {"message": "hello I'm microservice notification"}` |
| GET | /health | `200 {"status": "UP"}` (health_check_url declare dans Eureka) |
| GET | /info | `200 {"app": {"name": "notification", "version": "1.0.0", ...}}` (status_page_url declare dans Eureka) |

## Eureka (ateliers Eureka + Actuator)
Au demarrage de FastAPI (evenement `lifespan`, voir `app/eureka.py`), le service s'enregistre dans
Eureka (http://localhost:8761) sous le nom **NOTIFICATION** avec `py-eureka-client`, puis se desinscrit
a l'arret. Demarrer Eureka **avant** ce service.

Le port annonce a Eureka est lu dans la variable `PORT` : il doit etre identique au port de uvicorn.
Plusieurs instances (PowerShell, venv active) :
```powershell
$env:PORT=8084; python -m app.main      # terminal 1
$env:PORT=8094; python -m app.main      # terminal 2
```
Verification : http://localhost:8761/eureka/apps/NOTIFICATION (les deux URL `healthCheckUrl` et
`statusPageUrl` apparaissent pour chaque instance).

Variables : `PORT`, `EUREKA_URL` (http://localhost:8761/eureka), `EUREKA_ENABLED=false` pour lancer sans Eureka.

## Tests
```bash
pip install -r requirements-dev.txt
pytest
```

## Structure
```
notification/
├── app/
│   ├── main.py                    FastAPI app + Swagger config
│   ├── schemas.py                 Pydantic models (validation + Swagger schemas)
│   └── routers/notification.py    /api/notifications routes (hello + TODO)
├── tests/test_hello.py
├── TODO.md                        work for students
├── requirements.txt / requirements-dev.txt
└── pytest.ini
```
