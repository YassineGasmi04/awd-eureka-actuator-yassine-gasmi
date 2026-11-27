package com.awd.candidat.health;

import com.awd.candidat.repository.AddressRepository;
import com.awd.candidat.repository.CandidateRepository;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * HealthIndicator personnalise (atelier Actuator).
 *
 * Il apparait dans /actuator/health sous le nom "candidatData" (nom du bean sans le suffixe
 * "HealthIndicator"). Il verifie que les donnees du service sont lisibles et publie le nombre
 * de candidats et d'adresses. Si la lecture echoue, le composant passe DOWN, donc le service
 * entier passe DOWN, et grace a eureka.client.healthcheck.enabled=true l'instance passe aussi
 * DOWN dans le dashboard Eureka.
 */
@Component
public class CandidatDataHealthIndicator implements HealthIndicator {

    private final CandidateRepository candidateRepository;
    private final AddressRepository addressRepository;

    public CandidatDataHealthIndicator(CandidateRepository candidateRepository,
                                       AddressRepository addressRepository) {
        this.candidateRepository = candidateRepository;
        this.addressRepository = addressRepository;
    }

    @Override
    public Health health() {
        try {
            long candidats = candidateRepository.count();
            long adresses = addressRepository.count();
            return Health.up()
                    .withDetail("candidats", candidats)
                    .withDetail("adresses", adresses)
                    .build();
        } catch (Exception e) {
            return Health.down(e)
                    .withDetail("message", "Impossible de lire les donnees des candidats")
                    .build();
        }
    }
}
