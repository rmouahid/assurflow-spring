package com.assurflow.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.assurflow.model.Contrat;
import com.assurflow.model.FrequencePaiement;
import com.assurflow.model.Role;
import com.assurflow.model.TypeAssurance;
import com.assurflow.security.ComptesDeTest;
import com.assurflow.service.CatalogueService;
import com.assurflow.service.ContratService;
import com.assurflow.service.IntrouvableException;
import com.assurflow.service.PrimeAConfirmerException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Le client vient du compte connecté (identifiant 10) et une requête forgée ne change rien d'autre. */
@WebMvcTest(ClientContratController.class)
@Import(ComptesDeTest.class)
class ClientContratControllerTest {

    private static final LocalDate DEBUT = LocalDate.of(2090, 1, 15);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ContratService contrats;

    @MockitoBean
    private CatalogueService catalogue;

    @BeforeEach
    void typeActif() {
        TypeAssurance type = new TypeAssurance();
        type.setId(3L);
        when(catalogue.tousLesTypes()).thenReturn(List.of(type));
    }

    @Test
    void contratDUnAutreClientDonne404() throws Exception {
        when(contrats.trouverPourClient(8L, 10L))
                .thenThrow(new IntrouvableException(ContratService.CONTRAT_INTROUVABLE));

        mvc.perform(get("/client/contrats/8").with(user(ComptesDeTest.compte(Role.CLIENT))))
                .andExpect(status().isNotFound());
        verify(contrats, never()).echeances(any());
    }

    @Test
    void lesChampsForgesSontIgnores() throws Exception {
        Contrat cree = new Contrat();
        cree.setId(42L);
        when(contrats.demander(10L, 3L, Set.of(1L), DEBUT, FrequencePaiement.ANNUELLE, new BigDecimal("380.00")))
                .thenReturn(cree);

        mvc.perform(demande().param("action", "confirmer").param("garanties", "1")
                        .param("primeAffichee", "380.00").param("clientId", "99").param("client.id", "99").param("agentId", "2")
                        .param("statut", "ACTIF").param("prime", "1").param("dateFin", "2099-01-01")
                        .param("garanties[0]", "7"))
                .andExpect(redirectedUrl("/client/contrats/42"));
    }

    @Test
    void sansGarantieLaDemandeNEstPasEnvoyee() throws Exception {
        mvc.perform(demande().param("action", "confirmer"))
                .andExpect(view().name("client/contrat-form"))
                .andExpect(model().attribute("erreurs", Map.of("garanties", ContratService.AUCUNE_GARANTIE)));
        verify(contrats, never()).demander(any(), any(), any(), any(), any(), any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"abc", "-1", "1e999999999", "380,00", "NaN"})
    void primeAfficheeAbsenteOuIllisibleReafficheLEstimation(String affichee) throws Exception {
        when(contrats.demander(eq(10L), eq(3L), eq(Set.of(1L)), eq(DEBUT), eq(FrequencePaiement.ANNUELLE), isNull()))
                .thenThrow(new PrimeAConfirmerException(ContratService.PRIME_A_CONFIRMER));
        when(contrats.estimerPrime(null, 3L, Set.of(1L))).thenReturn(new BigDecimal("380.00"));
        MockHttpServletRequestBuilder requete = demande().param("action", "confirmer").param("garanties", "1");
        if (affichee != null) {
            requete.param("primeAffichee", affichee);
        }

        mvc.perform(requete)
                .andExpect(view().name("client/contrat-form"))
                .andExpect(model().attribute("primeEstimee", new BigDecimal("380.00")))
                .andExpect(model().attribute("erreurs", Map.of("formulaire", ContratService.PRIME_A_CONFIRMER)));
    }

    @Test
    void typeInconnuRenvoieAuChoixDuType() throws Exception {
        mvc.perform(post("/client/contrats/demande").with(csrf()).with(user(ComptesDeTest.compte(Role.CLIENT)))
                        .param("type", "abc"))
                .andExpect(redirectedUrl("/client/contrats/demande"));
    }

    @Test
    void demandeRefuseeSansJetonCsrf() throws Exception {
        mvc.perform(post("/client/contrats/demande").with(user(ComptesDeTest.compte(Role.CLIENT))))
                .andExpect(status().isForbidden());
    }

    private MockHttpServletRequestBuilder demande() {
        return post("/client/contrats/demande").with(csrf()).with(user(ComptesDeTest.compte(Role.CLIENT)))
                .param("type", "3").param("dateDebut", DEBUT.toString()).param("frequencePaiement", "ANNUELLE");
    }
}
