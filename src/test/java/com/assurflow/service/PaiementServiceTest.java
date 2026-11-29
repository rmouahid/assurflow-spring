package com.assurflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.assurflow.model.Contrat;
import com.assurflow.model.ModePaiement;
import com.assurflow.model.Paiement;
import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutPaiement;
import com.assurflow.repository.PaiementRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PaiementServiceTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 11, 29);

    private final PaiementRepository repository = mock(PaiementRepository.class);
    private final PaiementService service = new PaiementService(repository,
            Clock.fixed(AUJOURDHUI.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault()));

    @Test
    void enregistre_une_echeance_en_attente_d_un_contrat_actif() {
        Paiement p = echeance(1L, StatutPaiement.EN_ATTENTE, StatutContrat.ACTIF, AUJOURDHUI.minusDays(5));
        when(repository.findPourEnregistrement(1L)).thenReturn(Optional.of(p));

        service.enregistrer(1L, AUJOURDHUI, ModePaiement.VIREMENT);

        assertThat(p.getStatut()).isEqualTo(StatutPaiement.PAYE);
        assertThat(p.getDatePaiement()).isEqualTo(AUJOURDHUI);
        assertThat(p.getModePaiement()).isEqualTo(ModePaiement.VIREMENT);
    }

    @Test
    void contrat_suspendu_accepte() {
        Paiement p = echeance(1L, StatutPaiement.EN_ATTENTE, StatutContrat.SUSPENDU, AUJOURDHUI);
        when(repository.findPourEnregistrement(1L)).thenReturn(Optional.of(p));

        service.enregistrer(1L, AUJOURDHUI.minusDays(1), ModePaiement.CARTE);

        assertThat(p.getStatut()).isEqualTo(StatutPaiement.PAYE);
    }

    @Test
    void echeance_deja_payee_refusee() {
        Paiement p = echeance(1L, StatutPaiement.PAYE, StatutContrat.ACTIF, AUJOURDHUI);
        p.setDatePaiement(AUJOURDHUI.minusDays(3));
        p.setModePaiement(ModePaiement.CHEQUE);
        when(repository.findPourEnregistrement(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.enregistrer(1L, AUJOURDHUI, ModePaiement.CARTE))
                .isInstanceOf(RegleMetierException.class).hasMessage(PaiementService.PAS_EN_ATTENTE);
        assertThat(p.getDatePaiement()).isEqualTo(AUJOURDHUI.minusDays(3));
        assertThat(p.getModePaiement()).isEqualTo(ModePaiement.CHEQUE);
    }

    @Test
    void contrat_resilie_refuse() {
        Paiement p = echeance(1L, StatutPaiement.EN_ATTENTE, StatutContrat.RESILIE, AUJOURDHUI);
        when(repository.findPourEnregistrement(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.enregistrer(1L, AUJOURDHUI, ModePaiement.CARTE))
                .isInstanceOf(RegleMetierException.class).hasMessage(PaiementService.CONTRAT_NON_EN_COURS);
        assertThat(p.getStatut()).isEqualTo(StatutPaiement.EN_ATTENTE);
    }

    @Test
    void contrat_expire_refuse() {
        Paiement p = echeance(1L, StatutPaiement.EN_ATTENTE, StatutContrat.EXPIRE, AUJOURDHUI);
        when(repository.findPourEnregistrement(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.enregistrer(1L, AUJOURDHUI, ModePaiement.CARTE))
                .hasMessage(PaiementService.CONTRAT_NON_EN_COURS);
    }

    @Test
    void date_future_refusee_sans_lire_la_base() {
        assertThatThrownBy(() -> service.enregistrer(1L, AUJOURDHUI.plusDays(1), ModePaiement.CARTE))
                .isInstanceOf(RegleMetierException.class).hasMessage(PaiementService.DATE_FUTURE);
        verify(repository, never()).findPourEnregistrement(anyLong());
    }

    @Test
    void date_et_mode_obligatoires() {
        assertThatThrownBy(() -> service.enregistrer(1L, null, ModePaiement.CARTE))
                .hasMessage(PaiementService.DATE_INVALIDE);
        assertThatThrownBy(() -> service.enregistrer(1L, AUJOURDHUI, null))
                .hasMessage(PaiementService.MODE_OBLIGATOIRE);
    }

    @Test
    void echeance_inexistante() {
        when(repository.findPourEnregistrement(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.enregistrer(9L, AUJOURDHUI, ModePaiement.CARTE))
                .hasMessage(PaiementService.ECHEANCE_INTROUVABLE);
    }

    @Test
    void resume_client_classe_en_retard_a_venir_et_payes() {
        Paiement retard = echeance(1L, StatutPaiement.EN_ATTENTE, StatutContrat.ACTIF, AUJOURDHUI.minusMonths(1));
        Paiement paye = echeance(2L, StatutPaiement.PAYE, StatutContrat.ACTIF, AUJOURDHUI.minusDays(10));
        paye.setDatePaiement(AUJOURDHUI.minusDays(10));
        Paiement echeanceDuJour = echeance(3L, StatutPaiement.EN_ATTENTE, StatutContrat.ACTIF, AUJOURDHUI);
        Paiement annule = echeance(4L, StatutPaiement.ANNULE, StatutContrat.ACTIF, AUJOURDHUI.plusMonths(1));
        when(repository.findDuClient(7L)).thenReturn(List.of(retard, paye, echeanceDuJour, annule));

        PaiementService.ResumeClient r = service.resumeClient(7L, null);

        assertThat(r.enRetard()).containsExactly(retard);
        assertThat(r.prochainesEcheances()).containsExactly(echeanceDuJour);
        assertThat(r.payes()).containsExactly(paye);
        assertThat(r.historique()).containsExactly(annule, echeanceDuJour, paye, retard);
        assertThat(r.nombreEnRetard()).isEqualTo(1);
        assertThat(r.prochaineEcheance()).isEqualTo(AUJOURDHUI);
        assertThat(r.montantEnAttente()).isEqualByComparingTo("200.00");
        assertThat(r.totalPayeAnnee()).isEqualByComparingTo("100.00");
    }

    @Test
    void resume_client_limite_au_contrat_demande() {
        Paiement a = echeance(1L, StatutPaiement.EN_ATTENTE, StatutContrat.ACTIF, AUJOURDHUI);
        Paiement b = echeance(2L, StatutPaiement.EN_ATTENTE, StatutContrat.ACTIF, AUJOURDHUI);
        b.getContrat().setId(99L);
        when(repository.findDuClient(7L)).thenReturn(List.of(a, b));

        assertThat(service.resumeClient(7L, 99L).historique()).containsExactly(b);
    }

    private static Paiement echeance(Long id, StatutPaiement statut, StatutContrat statutContrat, LocalDate date) {
        Contrat c = new Contrat();
        c.setId(10L);
        c.setStatut(statutContrat);
        Paiement p = new Paiement();
        p.setId(id);
        p.setContrat(c);
        p.setStatut(statut);
        p.setMontant(new BigDecimal("100.00"));
        p.setDateEcheance(date);
        return p;
    }
}
