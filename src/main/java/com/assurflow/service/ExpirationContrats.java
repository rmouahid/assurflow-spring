package com.assurflow.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Expiration automatique des contrats échus (document de conception, section 7.2) : au démarrage de
 * l'application, pour qu'une démo lancée après une longue pause soit à jour, puis chaque nuit à 2 h.
 * Équivalent Spring de l'{@code ExpirationListener} de la version J2EE.
 *
 * <p>Désactivable avec {@code assurflow.planification.active=false} (tests, outils).
 */
@Component
@ConditionalOnProperty(name = "assurflow.planification.active", havingValue = "true", matchIfMissing = true)
public class ExpirationContrats {

    /** Chaque jour à 2 h du matin. */
    static final String CHAQUE_NUIT = "0 0 2 * * *";

    private static final Logger LOG = LoggerFactory.getLogger(ExpirationContrats.class);

    private final ContratService contrats;

    public ExpirationContrats(ContratService contrats) {
        this.contrats = contrats;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void auDemarrage() {
        expirer();
    }

    @Scheduled(cron = CHAQUE_NUIT)
    public void chaqueNuit() {
        expirer();
    }

    /**
     * Une erreur est journalisée sans être relancée : elle ne doit ni empêcher le démarrage ni
     * arrêter les exécutions suivantes.
     *
     * @return le nombre de contrats expirés, ou -1 en cas d'erreur
     */
    int expirer() {
        try {
            int n = contrats.expirerContratsEchus();
            LOG.info("Contrats expirés : {}", n);
            return n;
        } catch (RuntimeException e) {
            LOG.error("Échec de l'expiration automatique des contrats", e);
            return -1;
        }
    }
}
