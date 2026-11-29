package com.assurflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutSinistre;
import com.assurflow.repository.StatistiqueRepository;
import com.assurflow.repository.StatistiqueRepository.Rapport;
import com.assurflow.service.stats.TableauAdmin;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StatistiqueServiceTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 11, 29);
    private static final LocalDate DU = LocalDate.of(2025, 12, 1);

    private final StatistiqueRepository repository = mock(StatistiqueRepository.class);
    private final StatistiqueService service = new StatistiqueService(repository,
            Clock.fixed(AUJOURDHUI.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault()));

    @Test
    void taux_avec_denominateur_nul_vaut_null() {
        assertThat(StatistiqueService.taux(new Rapport(0, 0))).isNull();
        assertThat(StatistiqueService.taux(BigDecimal.TEN, BigDecimal.ZERO)).isNull();
        assertThat(StatistiqueService.taux(BigDecimal.TEN, null)).isNull();
    }

    @Test
    void pourcentage_arrondi_a_une_decimale() {
        // 1/8 = 12,5 % ; 1/3 = 33,3 % ; 2/3 = 66,7 % ; 1/7 = 14,3 %
        assertThat(StatistiqueService.taux(new Rapport(1, 8))).isEqualByComparingTo("0.125");
        assertThat(StatistiqueService.taux(new Rapport(1, 3))).isEqualByComparingTo("0.333");
        assertThat(StatistiqueService.taux(new Rapport(2, 3))).isEqualByComparingTo("0.667");
        assertThat(StatistiqueService.taux(new Rapport(1, 7)).movePointRight(2)).isEqualByComparingTo("14.3");
    }

    @Test
    void sinistralite_peut_depasser_un() {
        assertThat(StatistiqueService.taux(new BigDecimal("1500"), new BigDecimal("1000")))
                .isEqualByComparingTo("1.5");
    }

    @Test
    void delai_arrondi_a_une_decimale() {
        assertThat(StatistiqueService.arrondirJours(3.46)).isEqualTo(3.5);
        assertThat(StatistiqueService.arrondirJours(null)).isNull();
    }

    @Test
    void periode_invalide_refusee_sans_requete() {
        assertThatThrownBy(() -> service.tableauAgent(null, AUJOURDHUI)).hasMessage(StatistiqueService.PERIODE_INVALIDE);
        assertThatThrownBy(() -> service.tableauAgent(AUJOURDHUI, AUJOURDHUI.minusDays(1)))
                .isInstanceOf(RegleMetierException.class).hasMessage("La période n'est pas valide.");
        assertThatThrownBy(() -> service.tableauAgent(DU, AUJOURDHUI.plusDays(1)))
                .hasMessage(StatistiqueService.PERIODE_INVALIDE);
        verifyNoInteractions(repository);
    }

    @Test
    void periode_par_defaut_douze_mois_entiers() {
        assertThat(StatistiqueService.debutParDefaut(AUJOURDHUI)).isEqualTo(DU);
    }

    @Test
    void tableau_admin_sans_aucune_donnee_affiche_des_tirets() {
        when(repository.contratsParStatut()).thenReturn(new EnumMap<>(StatutContrat.class));
        when(repository.sinistresParStatut(any(), any())).thenReturn(Map.of(StatutSinistre.DECLARE, 2L,
                StatutSinistre.EN_ANALYSE, 1L));
        when(repository.chiffreAffaires(any(), any())).thenReturn(BigDecimal.ZERO);
        when(repository.indemnisationsVersees(any(), any())).thenReturn(new BigDecimal("300.00"));
        when(repository.revenusParMois(any(), any())).thenReturn(List.of());
        when(repository.refusesEtDecides(any(), any())).thenReturn(new Rapport(0, 0));
        when(repository.renouvelesEtEchus(any(), any())).thenReturn(new Rapport(1, 4));
        when(repository.echeancesEnRetard(AUJOURDHUI)).thenReturn(new Rapport(0, 0));
        when(repository.delaiMoyenTraitementJours(any(), any())).thenReturn(null);

        TableauAdmin t = service.tableauAdmin(DU, AUJOURDHUI);

        assertThat(t.tauxSinistralite()).isNull();
        assertThat(t.tauxRefus()).isNull();
        assertThat(t.tauxEcheancesEnRetard()).isNull();
        assertThat(t.delaiMoyenTraitementJours()).isNull();
        assertThat(t.tauxRenouvellement()).isEqualByComparingTo("0.25");
        assertThat(t.activite().sinistresEnCours()).isEqualTo(3);
    }
}
