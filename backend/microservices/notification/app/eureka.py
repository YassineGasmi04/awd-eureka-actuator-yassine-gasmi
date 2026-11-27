"""Enregistrement du microservice Notification dans Eureka (ateliers Eureka + Actuator).

- Nom dans Eureka : NOTIFICATION
- Port lu dans la variable d'environnement PORT (plusieurs instances = plusieurs ports)
- health_check_url -> /health et status_page_url -> /info

Variables d'environnement utiles :
  PORT            port de l'instance (defaut 8084)
  EUREKA_URL      URL du serveur Eureka (defaut http://localhost:8761/eureka)
  INSTANCE_HOST   adresse annoncee aux autres services (defaut localhost)
  EUREKA_ENABLED  mettre "false" pour lancer le service sans Eureka
"""
import logging
import os
from contextlib import asynccontextmanager

import py_eureka_client.eureka_client as eureka_client
from fastapi import FastAPI

log = logging.getLogger("notification.eureka")

APP_NAME = "NOTIFICATION"


def eureka_settings(port: int) -> dict:
    """Parametres passes a eureka_client.init_async (separes pour pouvoir les tester)."""
    host = os.getenv("INSTANCE_HOST", "localhost")
    base_url = f"http://{host}:{port}"
    return {
        "eureka_server": os.getenv("EUREKA_URL", "http://localhost:8761/eureka"),
        "app_name": APP_NAME,
        "instance_id": f"notification:{port}",  # unique par instance
        "instance_host": host,
        "instance_ip": os.getenv("INSTANCE_IP", "127.0.0.1"),
        "instance_port": port,
        "home_page_url": f"{base_url}/",
        "status_page_url": f"{base_url}/info",  # lien de l'instance dans le dashboard Eureka
        "health_check_url": f"{base_url}/health",  # sante du service
    }


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Enregistre le service au demarrage de FastAPI et le desinscrit a l'arret."""
    enabled = os.getenv("EUREKA_ENABLED", "true").lower() != "false"
    port = int(os.getenv("PORT", "8084"))
    registered = False

    if enabled:
        try:
            await eureka_client.init_async(**eureka_settings(port))
            registered = True
            log.warning("Instance notification:%s enregistree dans Eureka (%s)", port, APP_NAME)
        except Exception as exc:  # le service reste utilisable meme si Eureka est arrete
            log.error("Enregistrement Eureka impossible : %s", exc)

    yield

    if registered:
        await eureka_client.stop_async()  # desinscription : l'instance disparait du dashboard
