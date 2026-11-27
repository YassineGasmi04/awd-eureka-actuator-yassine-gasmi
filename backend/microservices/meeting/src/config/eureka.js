/**
 * Enregistrement du microservice Meeting dans le serveur Eureka (ateliers Eureka + Actuator).
 *
 * - Nom dans Eureka : MEETING
 * - Port lu dans la variable d'environnement PORT (plusieurs instances = plusieurs ports)
 * - healthCheckUrl -> /health et statusPageUrl -> /info (le lien de l'instance dans le dashboard ouvre /info)
 *
 * Variables d'environnement utiles :
 *   PORT            port de l'instance (defaut 8083)
 *   EUREKA_HOST     hote du serveur Eureka (defaut localhost)
 *   EUREKA_PORT     port du serveur Eureka (defaut 8761)
 *   INSTANCE_HOST   adresse annoncee aux autres services (defaut localhost)
 *   EUREKA_ENABLED  mettre "false" pour lancer le service sans Eureka
 */
const { Eureka } = require('eureka-js-client');

const createEurekaClient = (port) => {
  const host = process.env.INSTANCE_HOST || 'localhost';
  const baseUrl = `http://${host}:${port}`;

  return new Eureka({
    instance: {
      app: 'MEETING',
      instanceId: `meeting:${port}`, // unique par instance
      hostName: host,
      ipAddr: process.env.INSTANCE_IP || '127.0.0.1',
      port: { $: Number(port), '@enabled': true },
      vipAddress: 'meeting',
      homePageUrl: `${baseUrl}/`,
      statusPageUrl: `${baseUrl}/info`, // lien de l'instance dans le dashboard Eureka
      healthCheckUrl: `${baseUrl}/health`, // sante du service
      dataCenterInfo: {
        '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo',
        name: 'MyOwn',
      },
    },
    eureka: {
      host: process.env.EUREKA_HOST || 'localhost',
      port: Number(process.env.EUREKA_PORT || 8761),
      servicePath: '/eureka/apps/',
      maxRetries: 10, // reessaie si Eureka n'est pas encore demarre
      requestRetryDelay: 2000,
    },
  });
};

module.exports = { createEurekaClient };
