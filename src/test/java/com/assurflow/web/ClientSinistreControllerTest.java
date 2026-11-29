package com.assurflow.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.assurflow.model.CommentaireSinistre;
import com.assurflow.model.Contrat;
import com.assurflow.model.Garantie;
import com.assurflow.model.HistoriqueStatutSinistre;
import com.assurflow.model.PieceJustificative;
import com.assurflow.model.PieceRequise;
import com.assurflow.model.Role;
import com.assurflow.model.Sinistre;
import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutSinistre;
import com.assurflow.model.TypeSinistre;
import com.assurflow.security.ComptesDeTest;
import com.assurflow.service.ContratService;
import com.assurflow.service.IntrouvableException;
import com.assurflow.service.SinistreService;
import com.assurflow.service.StockagePieces;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartResolver;

@WebMvcTest({ClientSinistreController.class, PieceController.class})
@Import(ComptesDeTest.class)
class ClientSinistreControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SinistreService sinistres;

    @MockitoBean
    private ContratService contrats;

    @MockitoBean
    private StockagePieces stockage;

    @MockitoBean(name = "multipartResolver")
    private MultipartResolver multipartResolver;

    @TempDir
    Path dossier;

    @Test
    void formulaireProposeLeContratActifSesGarantiesEtLesPiecesRequises() throws Exception {
        Contrat actif = new Contrat();
        actif.setId(3L);
        actif.setStatut(StatutContrat.ACTIF);
        Garantie garantie = new Garantie();
        garantie.setNom("Vol");
        actif.getGaranties().add(garantie);
        Contrat suspendu = new Contrat();
        suspendu.setId(8L);
        suspendu.setStatut(StatutContrat.SUSPENDU);
        PieceRequise piece = new PieceRequise();
        when(contrats.contratsDuClient(10L)).thenReturn(List.of(actif, suspendu));
        when(contrats.trouverPourClient(3L, 10L)).thenReturn(actif);
        when(sinistres.piecesRequises(TypeSinistre.VOL)).thenReturn(List.of(piece));

        mvc.perform(get("/client/sinistres/declarer").param("contrat", "8").param("type", "VOL")
                        .with(user(ComptesDeTest.compte(Role.CLIENT))))
                .andExpect(status().isOk())
                .andExpect(view().name("client/sinistre-form"))
                .andExpect(model().attribute("contrats", List.of(actif)))
                .andExpect(model().attribute("garanties", List.of(garantie)))
                .andExpect(model().attribute("piecesRequises", List.of(piece)));
    }

    @Test
    void declarationRedirigeVersLaFiche() throws Exception {
        Sinistre sinistre = new Sinistre();
        sinistre.setId(42L);
        when(sinistres.declarer(eq(10L), any())).thenReturn(sinistre);

        mvc.perform(post("/client/sinistres/declarer").param("contrat", "3").param("garantie", "4")
                        .param("type", "VOL").param("dateSurvenance", LocalDate.now().toString())
                        .param("montantEstime", "250,50").param("description", "Vol de plusieurs objets au domicile.")
                        .with(user(ComptesDeTest.compte(Role.CLIENT))).with(csrf()))
                .andExpect(redirectedUrl("/client/sinistres/42"));
    }

    @Test
    void accepteDeuxPiecesAvecLeJetonDansUrl() throws Exception {
        var client = ComptesDeTest.compte(Role.CLIENT);
        var page = mvc.perform(get("/client/sinistres/nouveau").with(user(client))).andReturn();
        CsrfToken csrf = (CsrfToken) page.getRequest().getAttribute("_csrf");
        String jeton = csrf.getToken();
        MockHttpSession session = (MockHttpSession) page.getRequest().getSession(false);
        MockMultipartFile constat = fichier("constat.pdf");
        MockMultipartFile facture = fichier("facture.pdf");

        mvc.perform(multipart("/client/sinistres/pieces")
                        .file(constat).file(facture)
                        .queryParam(csrf.getParameterName(), jeton).queryParam("sinistreId", "42")
                        .session(session).with(user(client)))
                .andExpect(redirectedUrl("/client/sinistres/42"));

        verify(stockage).ajouter(10L, 42L, constat);
        verify(stockage).ajouter(10L, 42L, facture);
    }

    @Test
    void refuseDepotSansJeton() throws Exception {
        mvc.perform(multipart("/client/sinistres/42/pieces").file(fichier("constat.pdf"))
                        .with(user(ComptesDeTest.compte(Role.CLIENT))))
                .andExpect(status().isForbidden());
    }

    @Test
    void revientALaFicheQuandLaLectureMultipartDepasseLePlafond() throws Exception {
        when(multipartResolver.isMultipart(any())).thenReturn(true);
        when(multipartResolver.resolveMultipart(any())).thenThrow(new MaxUploadSizeExceededException(5_242_880));

        mvc.perform(post("/client/sinistres/42/pieces").contentType("multipart/form-data")
                        .with(user(ComptesDeTest.compte(Role.CLIENT))).with(csrf().asHeader()))
                .andExpect(redirectedUrl("/client/sinistres/42"))
                .andExpect(flash().attribute("flash", new Flash("danger",
                        "Fichier trop gros : 5 Mo par fichier, 5 fichiers au maximum.")));
    }

    @Test
    void anonymeEstRedirigeVersLaConnexion() throws Exception {
        mvc.perform(get("/fichiers/7"))
                .andExpect(redirectedUrl("http://localhost/connexion"));
    }

    @Test
    void pieceDuSinistreDUnAutreClientDonne404() throws Exception {
        when(stockage.trouver(7L, Role.CLIENT, 10L))
                .thenThrow(new IntrouvableException(StockagePieces.PIECE_INTROUVABLE));

        mvc.perform(get("/pieces/7").with(user(ComptesDeTest.compte(Role.CLIENT))))
                .andExpect(status().isNotFound())
                .andExpect(view().name("common/erreur-404"));
    }

    @Test
    void agentPeutTelechargerUnePiece() throws Exception {
        MockMultipartFile fichier = fichier("constat.pdf");
        Path chemin = Files.write(dossier.resolve("constat"), fichier.getBytes());
        PieceJustificative piece = new PieceJustificative();
        piece.setNomOriginal(fichier.getOriginalFilename());
        piece.setTypeMime(fichier.getContentType());
        when(stockage.trouver(7L, Role.AGENT, null)).thenReturn(piece);
        when(stockage.fichierDe(piece)).thenReturn(chemin);

        mvc.perform(get("/pieces/7").with(user(ComptesDeTest.compte(Role.AGENT))))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(content().bytes(fichier.getBytes()));
    }

    @ParameterizedTest
    @CsvSource({"DECLARE,true", "EN_ANALYSE,true", "ACCEPTE,false", "REFUSE,false", "INDEMNISE,false"})
    void ficheAfficheLeSuiviEtOuvreLeDepotSelonLeStatut(StatutSinistre statutSinistre, boolean ajoutPossible)
            throws Exception {
        Sinistre sinistre = new Sinistre();
        sinistre.setStatut(statutSinistre);
        sinistre.setTypeSinistre(TypeSinistre.VOL);
        PieceJustificative piece = new PieceJustificative();
        piece.setDateDepot(LocalDateTime.of(2026, 10, 23, 12, 30));
        sinistre.getPieces().add(piece);
        HistoriqueStatutSinistre declaration = new HistoriqueStatutSinistre();
        declaration.setNouveauStatut(StatutSinistre.DECLARE);
        HistoriqueStatutSinistre transition = new HistoriqueStatutSinistre();
        transition.setNouveauStatut(StatutSinistre.EN_ANALYSE);
        var chronologie = statutSinistre == StatutSinistre.DECLARE
                ? List.of(declaration) : List.of(declaration, transition);
        CommentaireSinistre message = new CommentaireSinistre();
        message.setVisibleClient(true);
        when(sinistres.trouverPourClient(7L, 10L)).thenReturn(sinistre);
        when(sinistres.historique(7L)).thenReturn(chronologie);
        when(sinistres.commentairesVisibles(7L)).thenReturn(List.of(message));

        mvc.perform(get("/client/sinistres/7").with(user(ComptesDeTest.compte(Role.CLIENT))))
                .andExpect(status().isOk())
                .andExpect(view().name("client/sinistre"))
                .andExpect(model().attribute("sinistre", sinistre))
                .andExpect(model().attribute("historique", chronologie))
                .andExpect(model().attribute("commentaires", List.of(message)))
                .andExpect(model().attribute("pieces", List.of(piece)))
                .andExpect(model().attribute("ajoutPossible", ajoutPossible));
        verify(sinistres, never()).commentairesPourAgent(7L);
    }

    @Test
    void ficheDuSinistreDUnAutreClientDonne404() throws Exception {
        when(sinistres.trouverPourClient(7L, 10L))
                .thenThrow(new IntrouvableException(SinistreService.SINISTRE_INTROUVABLE));

        mvc.perform(get("/client/sinistres/7").with(user(ComptesDeTest.compte(Role.CLIENT))))
                .andExpect(status().isNotFound())
                .andExpect(view().name("common/erreur-404"));
        verify(sinistres, never()).historique(7L);
        verify(sinistres, never()).commentairesVisibles(7L);
    }

    private static MockMultipartFile fichier(String nom) {
        return new MockMultipartFile("fichiers", nom, "application/pdf",
                "%PDF-1.4".getBytes(StandardCharsets.UTF_8));
    }
}
