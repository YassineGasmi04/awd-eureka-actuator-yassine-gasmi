"""Sante et informations du service (atelier Actuator), declarees dans Eureka.

GET /health : equivalent de /actuator/health de Spring Boot (health_check_url)
GET /info   : nom et version du service (status_page_url, lien de l'instance dans le dashboard)
"""
from fastapi import APIRouter

router = APIRouter(tags=["Monitoring"])

SERVICE_NAME = "notification"
SERVICE_VERSION = "1.0.0"


@router.get("/health", summary="Sante du microservice")
def health() -> dict:
    return {"status": "UP"}


@router.get("/info", summary="Nom et version du microservice")
def info() -> dict:
    return {
        "app": {
            "name": SERVICE_NAME,
            "version": SERVICE_VERSION,
            "description": "Microservice de gestion des notifications",
        }
    }
