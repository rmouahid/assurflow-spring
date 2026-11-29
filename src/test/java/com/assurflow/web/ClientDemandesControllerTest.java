package com.assurflow.web;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.assurflow.model.Contrat;
import com.assurflow.model.Role;
import com.assurflow.model.Sinistre;
import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutSinistre;
import com.assurflow.security.ComptesDeTest;
import com.assurflow.service.ContratService;
import com.assurflow.service.HistoriqueService;
import com.assurflow.service.SinistreService;
import com.assurflow.service.dto.DemandeLigne;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ClientDemandesController.class)
@Import({ComptesDeTest.class, HistoriqueService.class})
class ClientDemandesControllerTest {

    private static final LocalDateTime DECLARATION = LocalDateTime.of(2026, 10, 23, 12, 30);
    private static final DemandeLigne SINISTRE = new DemandeLigne(
            "Sinistre", "S-7", DECLARATION, "EN_ANALYSE", "/client/sinistres/7");
    private static final DemandeLigne CONTRAT_RECENT = new DemandeLigne(
            "Souscription", "C-4", DECLARATION.plusHours(1), "EN_ATTENTE", "/client/contrats/4");
    private static final DemandeLigne CONTRAT_ANCIEN = new DemandeLigne(
            "Souscription", "C-3", DECLARATION.minusHours(1), "ACTIF", "/client/contrats/3");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ContratService contrats;

    @MockitoBean
    private SinistreService sinistres;

    @BeforeEach
    void preparerDemandes() {
        Sinistre sinistre = new Sinistre();
        sinistre.setId(7L);
        sinistre.setNumero(SINISTRE.numero());
        sinistre.setDateDeclaration(DECLARATION);
        sinistre.setStatut(StatutSinistre.EN_ANALYSE);
        when(sinistres.sinistresDuClient(10L)).thenReturn(List.of(sinistre));
        when(contrats.contratsDuClient(10L)).thenReturn(
                List.of(contrat(4L, CONTRAT_RECENT), contrat(3L, CONTRAT_ANCIEN)));
    }

    @Test
    void melangeLesDemandesDuClientParDateDecroissante() throws Exception {
        mvc.perform(get("/client/demandes").with(user(ComptesDeTest.compte(Role.CLIENT))))
                .andExpect(status().isOk())
                .andExpect(view().name("client/demandes"))
                .andExpect(model().attribute("demandes", List.of(CONTRAT_RECENT, SINISTRE, CONTRAT_ANCIEN)));
    }

    @Test
    void filtreParTypeCommeLeJ2ee() throws Exception {
        mvc.perform(get("/client/demandes").param("type", " Sinistre ")
                        .with(user(ComptesDeTest.compte(Role.CLIENT))))
                .andExpect(status().isOk())
                .andExpect(model().attribute("typeSelectionne", "Sinistre"))
                .andExpect(model().attribute("demandes", List.of(SINISTRE)));
    }

    @Test
    void filtreInconnuAfficheToutesLesDemandes() throws Exception {
        mvc.perform(get("/client/demandes").param("type", "inconnu")
                        .with(user(ComptesDeTest.compte(Role.CLIENT))))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("typeSelectionne"))
                .andExpect(model().attribute("demandes", List.of(CONTRAT_RECENT, SINISTRE, CONTRAT_ANCIEN)));
    }

    @Test
    void agentNePeutPasConsulterLaPageClient() throws Exception {
        mvc.perform(get("/client/demandes").with(user(ComptesDeTest.compte(Role.AGENT))))
                .andExpect(status().isForbidden());
    }

    private static Contrat contrat(Long id, DemandeLigne ligne) {
        Contrat contrat = new Contrat();
        contrat.setId(id);
        contrat.setNumero(ligne.numero());
        contrat.setDateCreation(ligne.date());
        contrat.setStatut(StatutContrat.valueOf(ligne.statut()));
        return contrat;
    }
}
