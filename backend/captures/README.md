# Captures - Atelier RabbitMQ (communication asynchrone Job -> Candidat)

| Fichier | Ce que la capture montre |
|---|---|
| 01-rabbitmq-overview-1-queue-1-consumer.png | Interface RabbitMQ : 1 queue, 1 consommateur (Candidat connecté) |
| 02-candidat-demarre-connecte-rabbitmq.png | Console Candidat : connexion au broker (CachingConnectionFactory) et démarrage |
| 03-swagger-post-job-201.png | Création d'un Job via Swagger (POST /api/jobs), réponse 201 |
| 04-jobqueue-message-consomme.png | jobQueue (durable) : message publié puis consommé aussitôt (Ready = 0, 1 consumer) |
| 05-jobqueue-candidat-arrete-ready-1.png | Candidat arrêté : le message attend dans jobQueue (Ready = 1, Consumers = 0) |
| 06-jobqueue-apres-redemarrage-ready-0.png | Candidat redémarré : le message est livré (Ready = 0, Consumers = 1) |
| 07-candidat-notification-apres-redemarrage.png | Console Candidat : notification reçue au redémarrage |
| 08-job-console-notification-envoyee.png | Console Job : insert MySQL puis « Notification envoyée à RabbitMQ » |
| 09-candidat-console-notifications.png | Console Candidat : notification reçue après redémarrage et notification reçue en direct |
