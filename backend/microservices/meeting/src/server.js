const app = require('./app');
const { createEurekaClient } = require('./config/eureka');

const PORT = process.env.PORT || 8083;

app.listen(PORT, () => {
  console.log(`meeting microservice running on http://localhost:${PORT}`);
  console.log(`Swagger UI: http://localhost:${PORT}/swagger-ui`);

  if (process.env.EUREKA_ENABLED === 'false') {
    console.log('Eureka desactive (EUREKA_ENABLED=false)');
    return;
  }

  // ---- Enregistrement dans Eureka sous le nom MEETING ----
  const eurekaClient = createEurekaClient(PORT);
  eurekaClient.start((error) => {
    if (error) {
      console.error('Enregistrement Eureka impossible :', error.message || error);
    } else {
      console.log(`Instance meeting:${PORT} enregistree dans Eureka (MEETING)`);
    }
  });

  // Desinscription propre a l'arret (Ctrl+C) pour que l'instance disparaisse tout de suite du dashboard
  const stop = () => eurekaClient.stop(() => process.exit(0));
  process.on('SIGINT', stop);
  process.on('SIGTERM', stop);
});
