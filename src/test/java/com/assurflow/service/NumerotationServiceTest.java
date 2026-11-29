package com.assurflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class NumerotationServiceTest {

    private JdbcTemplate jdbc;
    private NumerotationService service;

    @BeforeEach
    void preparer() {
        jdbc = mock(JdbcTemplate.class);
        Clock horloge = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC);
        service = new NumerotationService(jdbc, horloge);
    }

    private void sequence(String nom, long valeur) {
        when(jdbc.queryForObject(eq("SELECT nextval('" + nom + "')"), eq(Long.class))).thenReturn(valeur);
    }

    @Test
    void numeroClientSurSixChiffres() {
        sequence("seq_numero_client", 1);
        assertThat(service.prochainNumeroClient()).isEqualTo("CLI-000001");
    }

    @Test
    void numeroContratAvecAnneeEtZerosAGauche() {
        sequence("seq_numero_contrat", 42);
        assertThat(service.prochainNumeroContrat()).isEqualTo("CTR-2026-000042");
    }

    @Test
    void referencePaiementAvecAnnee() {
        sequence("seq_reference_paiement", 203);
        assertThat(service.prochaineReferencePaiement()).isEqualTo("PAY-2026-000203");
    }

    @Test
    void numeroSinistreAvecAnnee() {
        sequence("seq_numero_sinistre", 123456);
        assertThat(service.prochainNumeroSinistre()).isEqualTo("SIN-2026-123456");
    }
}
