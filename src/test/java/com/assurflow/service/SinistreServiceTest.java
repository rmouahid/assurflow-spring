package com.assurflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.assurflow.model.Client;
import com.assurflow.model.CommentaireSinistre;
import com.assurflow.model.Contrat;
import com.assurflow.model.Garantie;
import com.assurflow.model.HistoriqueStatutSinistre;
import com.assurflow.model.PieceRequise;
import com.assurflow.model.Sinistre;
import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutSinistre;
import com.assurflow.model.TypeSinistre;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.CommentaireSinistreRepository;
import com.assurflow.repository.ContratRepository;
import com.assurflow.repository.HistoriqueStatutSinistreRepository;
import com.assurflow.repository.PieceRequiseRepository;
import com.assurflow.repository.SinistreRepository;
import com.assurflow.repository.UtilisateurRepository;
import com.assurflow.web.form.SinistreForm;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

class SinistreServiceTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 11, 29);
    private static final LocalDateTime MAINTENANT = AUJOURDHUI.atTime(10, 0);
    private static final long CLIENT = 1L;
    private static final long AGENT = 7L;
    private static final long SINISTRE = 100L;

    private SinistreRepository sinistres;
    private ContratRepository contrats;
    private HistoriqueStatutSinistreRepository historique;
    private CommentaireSinistreRepository commentaires;
    private PieceRequiseRepository pieces;
    private SinistreService service;

    private Utilisateur utilisateurClient;
    private Utilisateur agent;
    private Garantie garantie;
    private Contrat contrat;

    @BeforeEach
    void preparer() {
        sinistres = mock(SinistreRepository.class);
        contrats = mock(ContratRepository.class);
        historique = mock(HistoriqueStatutSinistreRepository.class);
        commentaires = mock(CommentaireSinistreRepository.class);
        pieces = mock(PieceRequiseRepository.class);
        UtilisateurRepository utilisateurs = mock(UtilisateurRepository.class);
        NumerotationService numerotation = mock(NumerotationService.class);
        when(numerotation.prochainNumeroSinistre()).thenReturn("SIN-2026-000001");
        when(commentaires.save(any())).thenAnswer(i -> i.getArgument(0));
        Clock horloge = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC);
        service = new SinistreService(sinistres, contrats, historique, commentaires, pieces, utilisateurs,
                numerotation, horloge);

        utilisateurClient = new Utilisateur();
        utilisateurClient.setId(2L);
        agent = new Utilisateur();
        agent.setId(AGENT);
        when(utilisateurs.findById(AGENT)).thenReturn(Optional.of(agent));

        Client client = new Client();
        client.setId(CLIENT);
        client.setUtilisateur(utilisateurClient);
        garantie = new Garantie();
        garantie.setId(3L);
        garantie.setPlafond(new BigDecimal("2000.00"));
        garantie.setFranchise(new BigDecimal("150.00"));
        contrat = new Contrat();
        contrat.setId(10L);
        contrat.setClient(client);
        contrat.setStatut(StatutContrat.ACTIF);
        contrat.setDateDebut(LocalDate.of(2026, 1, 15));
        contrat.setDateFin(LocalDate.of(2027, 1, 14));
        contrat.setGaranties(Set.of(garantie));
        when(contrats.findPourModification(10L)).thenReturn(Optional.of(contrat));
    }

    private SinistreForm formulaire() {
        SinistreForm f = new SinistreForm();
        f.setContrat(10L);
        f.setGarantie(3L);
        f.setType(TypeSinistre.VOL);
        f.setDateSurvenance(LocalDate.of(2026, 11, 20));
        f.setMontantEstime("850,50");
        f.setDescription("  Vélo volé dans la cour de l'immeuble.  ");
        return f;
    }

    private Sinistre sinistre(StatutSinistre statut) {
        Sinistre s = new Sinistre();
        s.setId(SINISTRE);
        s.setContrat(contrat);
        s.setGarantie(garantie);
        s.setStatut(statut);
        when(sinistres.findPourModification(SINISTRE)).thenReturn(Optional.of(s));
        when(sinistres.findDetail(SINISTRE)).thenReturn(Optional.of(s));
        return s;
    }

    private HistoriqueStatutSinistre ligneEnregistree() {
        ArgumentCaptor<HistoriqueStatutSinistre> ligne = ArgumentCaptor.forClass(HistoriqueStatutSinistre.class);
        verify(historique).save(ligne.capture());
        return ligne.getValue();
    }

    private void verifierDeclarationRefusee(SinistreForm f, String message) {
        assertThatThrownBy(() -> service.declarer(CLIENT, f))
                .isInstanceOf(RegleMetierException.class).hasMessage(message);
        verify(sinistres, never()).save(any());
        verify(historique, never()).save(any());
    }

    // --- Déclaration ---

    @Test
    void declarationEnregistreeAvecNumeroEtHistorique() {
        Sinistre s = service.declarer(CLIENT, formulaire());

        verify(sinistres).save(s);
        assertThat(s.getNumero()).isEqualTo("SIN-2026-000001");
        assertThat(s.getStatut()).isEqualTo(StatutSinistre.DECLARE);
        assertThat(s.getContrat()).isSameAs(contrat);
        assertThat(s.getGarantie()).isSameAs(garantie);
        assertThat(s.getTypeSinistre()).isEqualTo(TypeSinistre.VOL);
        assertThat(s.getMontantEstime()).isEqualByComparingTo("850.50");
        assertThat(s.getDescription()).isEqualTo("Vélo volé dans la cour de l'immeuble.");
        assertThat(s.getDateDeclaration()).isEqualTo(MAINTENANT);
        assertThat(s.getAgentTraitant()).isNull();
        HistoriqueStatutSinistre ligne = ligneEnregistree();
        assertThat(ligne.getSinistre()).isSameAs(s);
        assertThat(ligne.getAncienStatut()).isNull();
        assertThat(ligne.getNouveauStatut()).isEqualTo(StatutSinistre.DECLARE);
        assertThat(ligne.getAuteur()).isSameAs(utilisateurClient);
        assertThat(ligne.getDateChangement()).isEqualTo(MAINTENANT);
    }

    @Test
    void contratDUnAutreClientOuInexistantIntrouvable() {
        assertThatThrownBy(() -> service.declarer(99L, formulaire()))
                .isInstanceOf(IntrouvableException.class).hasMessage("Contrat introuvable.");
        SinistreForm inconnu = formulaire();
        inconnu.setContrat(404L);
        assertThatThrownBy(() -> service.declarer(CLIENT, inconnu))
                .isInstanceOf(IntrouvableException.class).hasMessage("Contrat introuvable.");
        verify(sinistres, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = StatutContrat.class, mode = EnumSource.Mode.EXCLUDE, names = "ACTIF")
    void contratNonActifRefuse(StatutContrat statut) {
        contrat.setStatut(statut);
        verifierDeclarationRefusee(formulaire(), "Un sinistre ne peut être déclaré que sur un contrat actif.");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = 4L)
    void garantieHorsDuContratRefusee(Long garantieId) {
        SinistreForm f = formulaire();
        f.setGarantie(garantieId);
        verifierDeclarationRefusee(f, "Cette garantie ne fait pas partie du contrat.");
    }

    @Test
    void typeObligatoire() {
        SinistreForm f = formulaire();
        f.setType(null);
        verifierDeclarationRefusee(f, "Choisissez un type de sinistre.");
    }

    /** Veille du début, lendemain (futur, dans la période) et date absente. */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"2026-01-14", "2026-11-30", "2027-01-15"})
    void dateHorsPeriodeOuFutureRefusee(String date) {
        SinistreForm f = formulaire();
        f.setDateSurvenance(date == null ? null : LocalDate.parse(date));
        verifierDeclarationRefusee(f, "La date du sinistre doit être comprise dans la période du contrat.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-01-15", "2026-11-29"})
    void premierJourDuContratEtAujourdhuiAcceptes(String date) {
        SinistreForm f = formulaire();
        f.setDateSurvenance(LocalDate.parse(date));
        assertThat(service.declarer(CLIENT, f).getDateSurvenance()).isEqualTo(date);
    }

    @Test
    void dateApresLaFinDUnContratEncoreActifRefusee() {
        contrat.setDateFin(LocalDate.of(2026, 11, 10));
        verifierDeclarationRefusee(formulaire(), "La date du sinistre doit être comprise dans la période du contrat.");
        SinistreForm dernierJour = formulaire();
        dernierJour.setDateSurvenance(LocalDate.of(2026, 11, 10));
        assertThat(service.declarer(CLIENT, dernierJour).getStatut()).isEqualTo(StatutSinistre.DECLARE);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "0", "-5", "abc", "1.234", "12345678901"})
    void montantEstimeInvalideRefuse(String montant) {
        SinistreForm f = formulaire();
        f.setMontantEstime(montant);
        verifierDeclarationRefusee(f, "Le montant estimé doit être positif.");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"Trop court", "   dix-neuf caractères   "})
    void descriptionDeMoinsDeVingtCaracteresRefusee(String description) {
        SinistreForm f = formulaire();
        f.setDescription(description);
        verifierDeclarationRefusee(f, "Décrivez le sinistre en 20 caractères au moins.");
    }

    @Test
    void descriptionDeVingtADeuxMilleCaracteres() {
        SinistreForm f = formulaire();
        f.setDescription("a".repeat(2001));
        verifierDeclarationRefusee(f, "La description ne doit pas dépasser 2000 caractères.");
        f.setDescription("a".repeat(20));
        assertThat(service.declarer(CLIENT, f).getDescription()).hasSize(20);
        f.setDescription("a".repeat(2000));
        assertThat(service.declarer(CLIENT, f).getDescription()).hasSize(2000);
    }

    // --- Transitions ---

    @Test
    void priseEnChargeDesigneLAgentTraitant() {
        Sinistre s = sinistre(StatutSinistre.DECLARE);

        service.prendreEnCharge(SINISTRE, AGENT);

        assertThat(s.getStatut()).isEqualTo(StatutSinistre.EN_ANALYSE);
        assertThat(s.getAgentTraitant()).isSameAs(agent);
        assertThat(s.getDateDecision()).isNull();
        verifierLigne(StatutSinistre.DECLARE, StatutSinistre.EN_ANALYSE, null);
    }

    @Test
    void acceptationDateLaDecision() {
        Sinistre s = sinistre(StatutSinistre.EN_ANALYSE);

        service.accepter(SINISTRE, AGENT);

        assertThat(s.getStatut()).isEqualTo(StatutSinistre.ACCEPTE);
        assertThat(s.getDateDecision()).isEqualTo(MAINTENANT);
        verifierLigne(StatutSinistre.EN_ANALYSE, StatutSinistre.ACCEPTE, null);
    }

    @Test
    void refusEnregistreLeMotifEtDateLaDecision() {
        Sinistre s = sinistre(StatutSinistre.EN_ANALYSE);

        service.refuser(SINISTRE, AGENT, "  Dommage non couvert.  ");

        assertThat(s.getStatut()).isEqualTo(StatutSinistre.REFUSE);
        assertThat(s.getMotifRefus()).isEqualTo("Dommage non couvert.");
        assertThat(s.getDateDecision()).isEqualTo(MAINTENANT);
        verifierLigne(StatutSinistre.EN_ANALYSE, StatutSinistre.REFUSE, "Dommage non couvert.");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void refusSansMotifImpossible(String motif) {
        Sinistre s = sinistre(StatutSinistre.EN_ANALYSE);
        verifierRienChange(s, () -> service.refuser(SINISTRE, AGENT, motif), "Le motif du refus est obligatoire.");
    }

    @Test
    void motifDePlusDe500CaracteresRefuse() {
        Sinistre s = sinistre(StatutSinistre.EN_ANALYSE);
        verifierRienChange(s, () -> service.refuser(SINISTRE, AGENT, "a".repeat(501)),
                "Le motif ne doit pas dépasser 500 caractères.");
    }

    @Test
    void indemnisationJusquAuPlafondMoinsLaFranchise() {
        Sinistre s = sinistre(StatutSinistre.ACCEPTE);
        s.setDateDecision(MAINTENANT.minusDays(3));

        service.indemniser(SINISTRE, AGENT, new BigDecimal("1850"));

        assertThat(s.getStatut()).isEqualTo(StatutSinistre.INDEMNISE);
        assertThat(s.getMontantIndemnisation()).isEqualTo(new BigDecimal("1850.00"));
        assertThat(s.getDateDecision()).isEqualTo(MAINTENANT.minusDays(3));
        verifierLigne(StatutSinistre.ACCEPTE, StatutSinistre.INDEMNISE, "1850,00 €");
    }

    @Test
    void indemnisationAuDelaDuPlafondRefusee() {
        Sinistre s = sinistre(StatutSinistre.ACCEPTE);
        verifierRienChange(s, () -> service.indemniser(SINISTRE, AGENT, new BigDecimal("1850.01")),
                "Le montant dépasse le plafond de la garantie moins la franchise (1850,00 €).");
    }

    /** Le catalogue peut avoir changé : une franchise au moins égale au plafond interdit tout versement. */
    @Test
    void aucuneIndemnisationSiLaFranchiseAtteintLePlafond() {
        Sinistre s = sinistre(StatutSinistre.ACCEPTE);
        garantie.setFranchise(new BigDecimal("2500.00"));
        verifierRienChange(s, () -> service.indemniser(SINISTRE, AGENT, new BigDecimal("0.01")),
                "Le montant dépasse le plafond de la garantie moins la franchise (-500,00 €).");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-10", "0.001", "10.005"})
    void montantDIndemnisationInvalideRefuse(String montant) {
        Sinistre s = sinistre(StatutSinistre.ACCEPTE);
        verifierRienChange(s,
                () -> service.indemniser(SINISTRE, AGENT, montant == null ? null : new BigDecimal(montant)),
                "Le montant de l'indemnisation doit être positif.");
    }

    /** Tableau de la section 7.4 : toute transition qui n'y figure pas est refusée. */
    @ParameterizedTest
    @CsvSource({
        "prendre, EN_ANALYSE", "prendre, ACCEPTE", "prendre, REFUSE", "prendre, INDEMNISE",
        "accepter, DECLARE", "accepter, ACCEPTE", "accepter, REFUSE", "accepter, INDEMNISE",
        "refuser, DECLARE", "refuser, ACCEPTE", "refuser, REFUSE", "refuser, INDEMNISE",
        "indemniser, DECLARE", "indemniser, EN_ANALYSE", "indemniser, REFUSE", "indemniser, INDEMNISE"})
    void transitionHorsTableauRefusee(String action, StatutSinistre depuis) {
        Sinistre s = sinistre(depuis);
        Runnable appel = switch (action) {
            case "prendre" -> () -> service.prendreEnCharge(SINISTRE, AGENT);
            case "accepter" -> () -> service.accepter(SINISTRE, AGENT);
            case "refuser" -> () -> service.refuser(SINISTRE, AGENT, "Motif");
            default -> () -> service.indemniser(SINISTRE, AGENT, BigDecimal.TEN);
        };

        assertThatThrownBy(appel::run).isInstanceOf(RegleMetierException.class)
                .hasMessageStartingWith("Transition impossible : " + depuis);
        assertThat(s.getStatut()).isEqualTo(depuis);
        verify(historique, never()).save(any());
    }

    @Test
    void uneLigneDHistoriqueAChaqueEtape() {
        Sinistre s = service.declarer(CLIENT, formulaire());
        when(sinistres.findPourModification(SINISTRE)).thenReturn(Optional.of(s));

        service.prendreEnCharge(SINISTRE, AGENT);
        service.accepter(SINISTRE, AGENT);
        service.indemniser(SINISTRE, AGENT, new BigDecimal("100"));

        ArgumentCaptor<HistoriqueStatutSinistre> lignes = ArgumentCaptor.forClass(HistoriqueStatutSinistre.class);
        verify(historique, times(4)).save(lignes.capture());
        assertThat(lignes.getAllValues()).extracting(HistoriqueStatutSinistre::getNouveauStatut)
                .containsExactly(StatutSinistre.DECLARE, StatutSinistre.EN_ANALYSE, StatutSinistre.ACCEPTE,
                        StatutSinistre.INDEMNISE);
        assertThat(s.getStatut()).isEqualTo(StatutSinistre.INDEMNISE);
        // chaque transition lit le sinistre avec un verrou
        verify(sinistres, times(3)).findPourModification(SINISTRE);
    }

    @Test
    void sinistreOuAgentInconnuRefuse() {
        assertThatThrownBy(() -> service.accepter(404L, AGENT))
                .isInstanceOf(IntrouvableException.class).hasMessage("Sinistre introuvable.");
        Sinistre s = sinistre(StatutSinistre.DECLARE);
        verifierRienChange(s, () -> service.prendreEnCharge(SINISTRE, 404L), "Agent introuvable.");
        assertThat(s.getAgentTraitant()).isNull();
    }

    // --- Commentaires et consultation ---

    @Test
    void commentaireEnregistreAvecSaVisibilite() {
        Sinistre s = sinistre(StatutSinistre.EN_ANALYSE);

        CommentaireSinistre c = service.commenter(SINISTRE, AGENT, "  Expert mandaté.  ", true);

        verify(commentaires).save(c);
        assertThat(c.getSinistre()).isSameAs(s);
        assertThat(c.getAuteur()).isSameAs(agent);
        assertThat(c.getContenu()).isEqualTo("Expert mandaté.");
        assertThat(c.isVisibleClient()).isTrue();
        assertThat(c.getDateCreation()).isEqualTo(MAINTENANT);
        assertThat(service.commenter(SINISTRE, AGENT, "Note interne", false).isVisibleClient()).isFalse();
    }

    @Test
    void commentaireVideOuTropLongRefuse() {
        sinistre(StatutSinistre.EN_ANALYSE);
        assertThatThrownBy(() -> service.commenter(SINISTRE, AGENT, "  ", false))
                .hasMessage("Le commentaire ne peut pas être vide.");
        assertThatThrownBy(() -> service.commenter(SINISTRE, AGENT, "a".repeat(2001), false))
                .hasMessage("Le commentaire ne doit pas dépasser 2000 caractères.");
        verify(commentaires, never()).save(any());
    }

    @Test
    void piecesRequisesDuType() {
        List<PieceRequise> attendues = List.of(new PieceRequise());
        when(pieces.findByTypeSinistre(TypeSinistre.VOL)).thenReturn(attendues);

        assertThat(service.piecesRequises(TypeSinistre.VOL)).isEqualTo(attendues);
    }

    @Test
    void sinistreDUnAutreClientIntrouvable() {
        Sinistre s = sinistre(StatutSinistre.DECLARE);

        assertThat(service.trouverPourClient(SINISTRE, CLIENT)).isSameAs(s);
        assertThatThrownBy(() -> service.trouverPourClient(SINISTRE, 99L))
                .isInstanceOf(IntrouvableException.class).hasMessage("Sinistre introuvable.");
        assertThatThrownBy(() -> service.trouverPourClient(404L, CLIENT))
                .isInstanceOf(IntrouvableException.class).hasMessage("Sinistre introuvable.");
    }

    private void verifierLigne(StatutSinistre ancien, StatutSinistre nouveau, String commentaire) {
        HistoriqueStatutSinistre ligne = ligneEnregistree();
        assertThat(ligne.getAncienStatut()).isEqualTo(ancien);
        assertThat(ligne.getNouveauStatut()).isEqualTo(nouveau);
        assertThat(ligne.getAuteur()).isSameAs(agent);
        assertThat(ligne.getDateChangement()).isEqualTo(MAINTENANT);
        assertThat(ligne.getCommentaire()).isEqualTo(commentaire);
    }

    private void verifierRienChange(Sinistre s, Runnable appel, String message) {
        StatutSinistre avant = s.getStatut();
        assertThatThrownBy(appel::run).isInstanceOf(RegleMetierException.class).hasMessage(message);
        assertThat(s.getStatut()).isEqualTo(avant);
        assertThat(s.getMontantIndemnisation()).isNull();
        assertThat(s.getMotifRefus()).isNull();
        verify(historique, never()).save(any());
    }
}
