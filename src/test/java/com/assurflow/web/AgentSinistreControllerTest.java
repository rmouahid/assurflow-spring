package com.assurflow.web;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.assurflow.model.Client;
import com.assurflow.model.CommentaireSinistre;
import com.assurflow.model.Contrat;
import com.assurflow.model.Garantie;
import com.assurflow.model.HistoriqueStatutSinistre;
import com.assurflow.model.Role;
import com.assurflow.model.Sinistre;
import com.assurflow.model.StatutSinistre;
import com.assurflow.model.TypeSinistre;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.CommentaireSinistreRepository;
import com.assurflow.repository.ContratRepository;
import com.assurflow.repository.HistoriqueStatutSinistreRepository;
import com.assurflow.repository.PieceRequiseRepository;
import com.assurflow.repository.SinistreRepository;
import com.assurflow.repository.UtilisateurRepository;
import com.assurflow.security.CompteUtilisateur;
import com.assurflow.security.ComptesDeTest;
import com.assurflow.service.ContratService;
import com.assurflow.service.NumerotationService;
import com.assurflow.service.SinistreService;
import com.assurflow.service.StockagePieces;
import com.assurflow.util.Page;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({AgentSinistreController.class, ClientSinistreController.class})
@Import({ComptesDeTest.class, SinistreService.class})
class AgentSinistreControllerTest {

    private static final String LISTE = "/agent/sinistres";
    private static final String FICHE = LISTE + "/42";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SinistreRepository sinistres;
    @MockitoBean
    private ContratRepository contrats;
    @MockitoBean
    private HistoriqueStatutSinistreRepository historique;
    @MockitoBean
    private CommentaireSinistreRepository commentaires;
    @MockitoBean
    private PieceRequiseRepository pieces;
    @MockitoBean
    private UtilisateurRepository utilisateurs;
    @MockitoBean
    private NumerotationService numerotation;
    @MockitoBean
    private ContratService contratService;
    @MockitoBean
    private StockagePieces stockage;

    private final CompteUtilisateur agent = ComptesDeTest.compte(Role.AGENT);
    private final CompteUtilisateur admin = ComptesDeTest.compte(Role.ADMIN);
    private final CompteUtilisateur client = ComptesDeTest.compte(Role.CLIENT);
    private final Sinistre sinistre = new Sinistre();

    @BeforeEach
    void preparer() {
        Client titulaire = new Client();
        titulaire.setId(client.getClientId());
        Contrat contrat = new Contrat();
        contrat.setClient(titulaire);
        Garantie garantie = new Garantie();
        garantie.setPlafond(new BigDecimal("2000.00"));
        garantie.setFranchise(new BigDecimal("150.00"));
        sinistre.setId(42L);
        sinistre.setContrat(contrat);
        sinistre.setGarantie(garantie);
        sinistre.setTypeSinistre(TypeSinistre.VOL);
        sinistre.setStatut(StatutSinistre.DECLARE);
        when(sinistres.findDetail(42L)).thenReturn(Optional.of(sinistre));
        when(sinistres.findPourModification(42L)).thenReturn(Optional.of(sinistre));
        when(utilisateurs.findById(agent.getId())).thenReturn(Optional.of(new Utilisateur()));
    }

    @Test
    void listePagineeAvecLesFiltresJ2eePourUnAdministrateur() throws Exception {
        var pagination = PageRequest.of(1, Page.TAILLE);
        when(sinistres.rechercher("%vélo & fils%", StatutSinistre.EN_ANALYSE, TypeSinistre.VOL,
                admin.getId(), pagination)).thenReturn(new PageImpl<>(List.of(sinistre), pagination, 21));

        mvc.perform(get(LISTE).with(user(admin)).param("q", " Vélo & fils ")
                        .param("statut", "EN_ANALYSE").param("type", "VOL").param("mes", "1").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("agent/sinistres"))
                .andExpect(model().attribute("page", new Page<>(List.of(sinistre), 1, 20, 21)))
                .andExpect(model().attribute("filtresUrl", "?q=V%C3%A9lo+%26+fils&statut=EN_ANALYSE&type=VOL&mes=1"));
    }

    @Test
    void traitementCompletDepuisLaFiche() throws Exception {
        var lignes = new ArrayList<HistoriqueStatutSinistre>();
        var declaration = new HistoriqueStatutSinistre();
        declaration.setNouveauStatut(StatutSinistre.DECLARE);
        lignes.add(declaration);
        when(historique.findBySinistreIdOrderByDateChangementAscIdAsc(42L)).thenReturn(lignes);
        when(historique.save(any())).thenAnswer(appel -> {
            HistoriqueStatutSinistre ligne = appel.getArgument(0);
            lignes.add(ligne);
            return ligne;
        });

        mvc.perform(get(FICHE).with(user(agent))).andExpect(view().name("agent/sinistre"))
                .andExpect(model().attribute("actions", contains("prendre")))
                .andExpect(model().attribute("maxIndemnisation", new BigDecimal("1850.00")));
        mvc.perform(post(FICHE + "/prendre").with(user(agent)).with(csrf())).andExpect(redirectedUrl(FICHE));
        mvc.perform(get(FICHE).with(user(agent)))
                .andExpect(model().attribute("actions", containsInAnyOrder("accepter", "refuser")));
        mvc.perform(post(FICHE + "/accepter").with(user(agent)).with(csrf())).andExpect(redirectedUrl(FICHE));
        mvc.perform(get(FICHE).with(user(agent))).andExpect(model().attribute("actions", contains("indemniser")));
        mvc.perform(post(FICHE + "/indemniser").with(user(agent)).with(csrf()).param("montant", "1250,00"))
                .andExpect(redirectedUrl(FICHE))
                .andExpect(flash().attribute("flash", new Flash("success", "Indemnisation enregistrée.")));

        mvc.perform(get(FICHE).with(user(admin))).andExpect(status().isOk())
                .andExpect(model().attribute("actions", empty()))
                .andExpect(model().attribute("sinistre", hasProperty("montantIndemnisation", is(new BigDecimal("1250.00")))))
                .andExpect(model().attribute("historique", contains(
                        hasProperty("nouveauStatut", is(StatutSinistre.DECLARE)),
                        hasProperty("nouveauStatut", is(StatutSinistre.EN_ANALYSE)),
                        hasProperty("nouveauStatut", is(StatutSinistre.ACCEPTE)),
                        hasProperty("nouveauStatut", is(StatutSinistre.INDEMNISE)))));
    }

    @Test
    void seulsLesCommentairesVisiblesParviennentALaFicheClient() throws Exception {
        var messages = new ArrayList<CommentaireSinistre>();
        when(commentaires.save(any())).thenAnswer(appel -> {
            CommentaireSinistre commentaire = appel.getArgument(0);
            messages.add(commentaire);
            return commentaire;
        });
        when(commentaires.findBySinistreIdOrderByDateCreationAscIdAsc(42L)).thenReturn(messages);
        when(commentaires.findBySinistreIdAndVisibleClientTrueOrderByDateCreationAscIdAsc(42L))
                .thenAnswer(appel -> messages.stream().filter(CommentaireSinistre::isVisibleClient).toList());

        mvc.perform(post(FICHE + "/commenter").with(user(agent)).with(csrf()).param("contenu", "Note interne"))
                .andExpect(flash().attribute("flash", new Flash("success", "Commentaire interne ajouté.")));
        mvc.perform(post(FICHE + "/commenter").with(user(agent)).with(csrf())
                        .param("contenu", "Expert mandaté").param("visibleClient", "1"))
                .andExpect(flash().attribute("flash", new Flash("success", "Commentaire ajouté, le client le verra.")));

        mvc.perform(get(FICHE).with(user(agent))).andExpect(model().attribute("commentaires", contains(
                hasProperty("contenu", is("Note interne")), hasProperty("contenu", is("Expert mandaté")))));
        mvc.perform(get("/client/sinistres/42").with(user(client)))
                .andExpect(model().attribute("commentaires", contains(hasProperty("contenu", is("Expert mandaté")))));
        verify(commentaires).findBySinistreIdAndVisibleClientTrueOrderByDateCreationAscIdAsc(42L);
    }

    @Test
    void refusSansMotifRevientALaFicheAvecLeMessageJ2ee() throws Exception {
        sinistre.setStatut(StatutSinistre.EN_ANALYSE);
        mvc.perform(post(FICHE + "/refuser").with(user(agent)).with(csrf()))
                .andExpect(redirectedUrl(FICHE))
                .andExpect(flash().attribute("flash", new Flash("danger", "Le motif du refus est obligatoire.")));
        mvc.perform(get(FICHE).with(user(agent)))
                .andExpect(model().attribute("sinistre", hasProperty("statut", is(StatutSinistre.EN_ANALYSE))));
    }

    @Test
    void espaceAgentProtegeEtSinistreInconnuEn404() throws Exception {
        mvc.perform(get(FICHE).with(user(client))).andExpect(status().isForbidden());
        mvc.perform(post(FICHE + "/prendre").with(user(agent))).andExpect(status().isForbidden());
        mvc.perform(get(LISTE + "/99").with(user(admin)))
                .andExpect(status().isNotFound()).andExpect(view().name("common/erreur-404"));
    }
}
