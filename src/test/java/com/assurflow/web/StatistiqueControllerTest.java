package com.assurflow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.assurflow.model.Role;
import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutSinistre;
import com.assurflow.model.TypeSinistre;
import com.assurflow.security.ComptesDeTest;
import com.assurflow.service.RegleMetierException;
import com.assurflow.service.StatistiqueService;
import com.assurflow.service.stats.PointMensuel;
import com.assurflow.service.stats.TableauAdmin;
import com.assurflow.service.stats.TableauAgent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest({AgentStatistiqueController.class, AdminStatistiqueController.class})
@Import({ComptesDeTest.class, GraphiquesStatistiques.class})
class StatistiqueControllerTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 11, 29);
    private static final LocalDate DU = LocalDate.of(2025, 12, 1);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private StatistiqueService statistiques;

    @BeforeEach
    void donnees() {
        when(statistiques.aujourdhui()).thenReturn(AUJOURDHUI);
        when(statistiques.tableauAgent(any(), any())).thenAnswer(i -> tableau(i.getArgument(0), i.getArgument(1)));
        when(statistiques.tableauAdmin(any(), any())).thenAnswer(i -> new TableauAdmin(
                tableau(i.getArgument(0), i.getArgument(1)), new BigDecimal("100.00"), BigDecimal.TEN,
                BigDecimal.ZERO, List.of(new PointMensuel(YearMonth.of(2026, 1), BigDecimal.ONE)),
                null, new BigDecimal("0.250"), null, null, null));
    }

    @Test
    void agent_periode_par_defaut_douze_mois() throws Exception {
        mvc.perform(get("/agent/statistiques").with(user(ComptesDeTest.compte(Role.AGENT))))
                .andExpect(status().isOk())
                .andExpect(view().name("agent/statistiques"))
                .andExpect(model().attribute("valeurs", Map.of("du", "2025-12-01", "au", "2026-11-29")))
                .andExpect(model().attributeDoesNotExist("erreur"));
        verify(statistiques).tableauAgent(DU, AUJOURDHUI);
    }

    @Test
    void la_periode_choisie_est_appliquee_et_conservee() throws Exception {
        mvc.perform(get("/agent/statistiques?du=2026-03-01&au=2026-06-30").with(user(ComptesDeTest.compte(Role.AGENT))))
                .andExpect(model().attribute("valeurs", Map.of("du", "2026-03-01", "au", "2026-06-30")));
        verify(statistiques).tableauAgent(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 6, 30));
    }

    @Test
    void periode_refusee_message_et_douze_derniers_mois() throws Exception {
        when(statistiques.tableauAgent(LocalDate.of(2026, 6, 1), LocalDate.of(2026, 1, 1)))
                .thenThrow(new RegleMetierException(StatistiqueService.PERIODE_INVALIDE));
        mvc.perform(get("/agent/statistiques?du=2026-06-01&au=2026-01-01").with(user(ComptesDeTest.compte(Role.AGENT))))
                .andExpect(status().isOk())
                .andExpect(model().attribute("erreur", "La période n'est pas valide."))
                .andExpect(model().attribute("valeurs", Map.of("du", "2026-06-01", "au", "2026-01-01")));
        verify(statistiques).tableauAgent(DU, AUJOURDHUI);
    }

    @Test
    void date_illisible_refusee() throws Exception {
        mvc.perform(get("/agent/statistiques?du=n-importe-quoi").with(user(ComptesDeTest.compte(Role.AGENT))))
                .andExpect(model().attribute("erreur", StatistiqueService.PERIODE_INVALIDE));
    }

    @Test
    void json_des_graphiques_echappe_les_balises() throws Exception {
        MvcResult r = mvc.perform(get("/agent/statistiques").with(user(ComptesDeTest.compte(Role.AGENT))))
                .andReturn();
        String json = (String) r.getModelAndView().getModel().get("donneesJson");
        assertThat(json).contains("\"contratsParStatut\"").contains("Actif")
                .contains("\\u003c/script>").doesNotContain("</script>");
    }

    @Test
    void admin_voit_finances_et_performance() throws Exception {
        MvcResult r = mvc.perform(get("/admin/statistiques").with(user(ComptesDeTest.compte(Role.ADMIN))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/statistiques"))
                .andExpect(model().attributeExists("tableau", "admin", "taux"))
                .andReturn();
        assertThat((String) r.getModelAndView().getModel().get("donneesJson")).contains("\"revenusParMois\"");
    }

    @Test
    void agent_n_a_pas_acces_aux_statistiques_admin() throws Exception {
        mvc.perform(get("/admin/statistiques").with(user(ComptesDeTest.compte(Role.AGENT))))
                .andExpect(status().isForbidden());
    }

    @Test
    void client_n_a_acces_a_aucun_tableau() throws Exception {
        mvc.perform(get("/agent/statistiques").with(user(ComptesDeTest.compte(Role.CLIENT))))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_accede_au_tableau_agent() throws Exception {
        mvc.perform(get("/agent/statistiques").with(user(ComptesDeTest.compte(Role.ADMIN))))
                .andExpect(status().isOk());
    }

    private static TableauAgent tableau(LocalDate du, LocalDate au) {
        Map<StatutContrat, Long> contrats = new EnumMap<>(StatutContrat.class);
        contrats.put(StatutContrat.ACTIF, 3L);
        return new TableauAgent(du, au, 5, 1, 3, 0, contrats, List.of(),
                new EnumMap<>(StatutSinistre.class), new EnumMap<>(TypeSinistre.class),
                Map.of("Auto </script><script>alert(1)</script>", 2L));
    }
}
