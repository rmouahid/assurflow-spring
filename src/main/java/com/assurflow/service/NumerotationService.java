package com.assurflow.service;

import java.time.Clock;
import java.time.Year;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Numéros lisibles des clients, contrats, paiements et sinistres, tirés des séquences PostgreSQL.
 * Formats : {@code CLI-000001}, {@code CTR-2026-000001}, {@code PAY-2026-000001}, {@code SIN-2026-000001}.
 */
@Service
public class NumerotationService {

    private final JdbcTemplate jdbc;
    private final Clock horloge;

    @Autowired
    public NumerotationService(JdbcTemplate jdbc) {
        this(jdbc, Clock.systemDefaultZone());
    }

    NumerotationService(JdbcTemplate jdbc, Clock horloge) {
        this.jdbc = jdbc;
        this.horloge = horloge;
    }

    public String prochainNumeroClient() {
        return String.format("CLI-%06d", nextval("seq_numero_client"));
    }

    public String prochainNumeroContrat() {
        return avecAnnee("CTR", nextval("seq_numero_contrat"));
    }

    public String prochaineReferencePaiement() {
        return avecAnnee("PAY", nextval("seq_reference_paiement"));
    }

    public String prochainNumeroSinistre() {
        return avecAnnee("SIN", nextval("seq_numero_sinistre"));
    }

    private String avecAnnee(String prefixe, long valeur) {
        return String.format("%s-%d-%06d", prefixe, Year.now(horloge).getValue(), valeur);
    }

    private long nextval(String sequence) {
        Long valeur = jdbc.queryForObject("SELECT nextval('" + sequence + "')", Long.class);
        if (valeur == null) {
            throw new IllegalStateException("Séquence sans valeur : " + sequence);
        }
        return valeur;
    }
}
