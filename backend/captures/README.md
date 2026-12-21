# Captures - Atelier Keycloak (sécurisation de l'API Gateway)

| Fichier | Ce que la capture montre |
|---|---|
| 01-keycloak-realm-JobBoardKeycloack.png | Realm JobBoardKeycloack créé dans Keycloak (port 8089) |
| 02-keycloak-client-apiGateway.png | Client apiGateway (OpenID Connect, Home URL http://localhost:9000) |
| 03-keycloak-users-ahmed-amine.png | Utilisateurs ahmed et amine créés dans le realm |
| 04-eureka-apigateway-candidat.png | APIGATEWAY (9000) et CANDIDAT (8081) enregistrés dans Eureka |
| 05-swagger-sans-token-401.png | Appel GET /candidat/api/candidates via la Gateway sans token : 401 Unauthorized |
| 06-swagger-authorize-keycloak.png | Bouton Authorize de Swagger : token Keycloak obtenu (Authorized) |
| 07-swagger-avec-token-200.png | Même appel avec "Authorization: Bearer <token>" : 200 OK |
| 08-jwt-token-role-apiGateway.png | Token décodé sur jwt.io : iss = realm JobBoardKeycloack, resource_access.apiGateway.roles |
