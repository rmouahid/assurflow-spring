package com.assurflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.assurflow.model.Client;
import com.assurflow.model.Contrat;
import com.assurflow.model.FrequencePaiement;
import com.assurflow.model.Garantie;
import com.assurflow.model.Paiement;
import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutPaiement;
import com.assurflow.model.TypeAssurance;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.ClientRepository;
import com.assurflow.repository.ContratRepository;
import com.assurflow.repository.GarantieRepository;
import com.assurflow.repository.PaiementRepository;
import com.assurflow.repository.TypeAssuranceRepository;
import com.assurflow.repository.UtilisateurRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ContratServiceTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 11, 29);

    private ContratRepository contrats;
    private PaiementRepository paiements;
    private TypeAssuranceRepository types;
    private GarantieRepository garanties;
    private ContratService service;

    private final List<Paiement> echeances = new ArrayList<>();
    private TypeAssurance type;
    private Garantie vol;
    private Garantie incendie;
    private Client client;
    private Utilisateur agent;

    @BeforeEach
    void preparer() {
        contrats = mock(ContratRepository.class);
        paiements = mock(PaiementRepository.class);
        types = mock(TypeAssuranceRepository.class);
        garanties = mock(GarantieRepository.class);
        ClientRepository clients = mock(ClientRepository.class);
        UtilisateurRepository utilisateurs = mock(UtilisateurRepository.class);
        NumerotationService numerotation = mock(NumerotationService.class);
        when(numerotation.prochainNumeroContrat()).thenReturn("CTR-2026-000099");
        when(numerotation.prochaineReferencePaiement()).thenReturn("PAY-2026-000001");
        when(contrats.save(any())).thenAnswer(i -> i.getArgument(0));
        when(paiements.save(any())).thenAnswer(i -> {
            echeances.add(i.getArgument(0));
            return i.getArgument(0);
        });
        when(paiements.findByContratIdOrderByDateEcheance(1L)).thenAnswer(i -> List.copyOf(echeances));
        doAnswer(i -> {
            Iterable<Paiement> supprimees = i.getArgument(0);
            supprimees.forEach(p -> echeances.removeIf(e -> e == p));
            return null;
        }).when(paiements).deleteAll(any());

        vol = garantie(1L, "40.00");
        incendie = garantie(2L, "25.50");
        type = new TypeAssurance();
        type.setId(10L);
        type.setPrixBase(new BigDecimal("34.50"));
        type.setGarantiesDisponibles(new HashSet<>(Set.of(vol, incendie)));
        when(types.findAvecGaranties(10L)).thenReturn(Optional.of(type));
        client = new Client();
        client.setId(5L);
        when(clients.findById(5L)).thenReturn(Optional.of(client));
        agent = new Utilisateur();
        agent.setId(7L);
        when(utilisateurs.findById(7L)).thenReturn(Optional.of(agent));

        Clock horloge = Clock.fixed(AUJOURDHUI.atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new ContratService(contrats, paiements, clients, types, garanties, utilisateurs, numerotation,
                horloge);
    }

    private Garantie garantie(long id, String tarif) {
        Garantie g = new Garantie();
        g.setId(id);
        g.setTarifAnnuel(new BigDecimal(tarif));
        when(garanties.findById(id)).thenReturn(Optional.of(g));
        return g;
    }

    /** Contrat n° 1, mensuel, prime 100,00 €, commencé aujourd'hui. */
    private Contrat contrat(StatutContrat statut) {
        Contrat c = new Contrat();
        c.setId(1L);
        c.setClient(client);
        c.setTypeAssurance(type);
        c.setAgent(agent);
        c.setGaranties(new HashSet<>(Set.of(vol)));
        c.setDateDebut(AUJOURDHUI);
        c.setDateFin(AUJOURDHUI.plusYears(1).minusDays(1));
        c.setPrime(new BigDecimal("100.00"));
        c.setFrequencePaiement(FrequencePaiement.MENSUELLE);
        c.setStatut(statut);
        when(contrats.findPourModification(1L)).thenReturn(Optional.of(c));
        return c;
    }

    private Paiement echeance(StatutPaiement statut, String montant, LocalDate date) {
        Paiement p = new Paiement();
        p.setStatut(statut);
        p.setMontant(new BigDecimal(montant));
        p.setDateEcheance(date);
        echeances.add(p);
        return p;
    }

    private Contrat creer(Set<Long> ids, LocalDate debut, LocalDate fin) {
        return service.creer(5L, 10L, ids, debut, fin, FrequencePaiement.MENSUELLE, 7L);
    }

    // --- Espace client ---

    @Test
    void trouverPourClientRendLeContratDuClient() {
        Contrat c = contrat(StatutContrat.ACTIF);
        when(contrats.findDetail(1L)).thenReturn(Optional.of(c));

        assertThat(service.trouverPourClient(1L, 5L)).isSameAs(c);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = 6L)
    void contratDUnAutreClientIntrouvable(Long autreClient) {
        Contrat c = contrat(StatutContrat.ACTIF);
        when(contrats.findDetail(1L)).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.trouverPourClient(1L, autreClient))
                .isInstanceOf(IntrouvableException.class)
                .hasMessage(ContratService.CONTRAT_INTROUVABLE);
    }

    @Test
    void contratInexistantIntrouvablePourLeClient() {
        assertThatThrownBy(() -> service.trouverPourClient(99L, 5L)).isInstanceOf(IntrouvableException.class);
    }

    @Test
    void demandeDUnClientEnAttenteSansAgentPourUnAn() {
        Contrat c = demander(Set.of(1L, 2L), AUJOURDHUI, new BigDecimal("100"));

        assertThat(c.getStatut()).isEqualTo(StatutContrat.EN_ATTENTE);
        assertThat(c.getAgent()).isNull();
        assertThat(c.getDateFin()).isEqualTo(AUJOURDHUI.plusYears(1).minusDays(1));
        assertThat(c.getPrime()).isEqualTo(new BigDecimal("100.00"));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
            "-, La date de début est obligatoire.",
            "2026-11-28, La date de début ne peut pas être passée.",
            "1800-01-01, La date de début ne peut pas être passée.",
            "2101-01-01, La date de début n'est pas valide."
    })
    void demandeRefuseeSelonLaDateDeDebut(LocalDate debut, String message) {
        assertThatThrownBy(() -> demander(Set.of(1L), debut, new BigDecimal("74.50")))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage(message);
        verify(contrats, never()).save(any());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"74.50", "100.01", "0"})
    void demandeRefuseeSiLaPrimeVueNEstPasCelleDeLaDemande(String vue) {
        BigDecimal affichee = vue == null ? null : new BigDecimal(vue);

        assertThatThrownBy(() -> demander(Set.of(1L, 2L), AUJOURDHUI, affichee))
                .isInstanceOf(PrimeAConfirmerException.class)
                .hasMessage(ContratService.PRIME_A_CONFIRMER);
        verify(contrats, never()).save(any());
    }

    @Test
    void demandeRefuseeSiUnTarifAChangeDepuisLEstimation() {
        BigDecimal affichee = service.estimerPrime(null, 10L, Set.of(1L));
        vol.setTarifAnnuel(new BigDecimal("45.00"));

        assertThatThrownBy(() -> demander(Set.of(1L), AUJOURDHUI, affichee))
                .isInstanceOf(PrimeAConfirmerException.class);
        verify(contrats, never()).save(any());
    }

    private Contrat demander(Set<Long> ids, LocalDate debut, BigDecimal primeAffichee) {
        return service.demander(5L, 10L, ids, debut, FrequencePaiement.ANNUELLE, primeAffichee);
    }

    @Test
    void seulsLesContratsRenouvelablesSontSignales() {
        Contrat proche = contrat(StatutContrat.ACTIF);
        proche.setDateFin(AUJOURDHUI.plusDays(30));
        Contrat lointain = contrat(StatutContrat.ACTIF);
        lointain.setId(2L);
        when(contrats.findByClientIdOrderByDateCreationDescIdDesc(5L)).thenReturn(List.of(proche, lointain));

        assertThat(service.contratsRenouvelables(5L)).containsExactly(1L);
    }

    // --- Prime et création ---

    @Test
    void primeEgaleAuPrixDeBasePlusLesTarifs() {
        assertThat(service.calculerPrime(type, Set.of(vol, incendie))).isEqualTo(new BigDecimal("100.00"));
    }

    @Test
    void creationEnAttenteAvecPrimeFigeeEtFinParDefaut() {
        Contrat c = creer(Set.of(1L, 2L), LocalDate.of(2027, 1, 1), null);

        assertThat(c.getStatut()).isEqualTo(StatutContrat.EN_ATTENTE);
        assertThat(c.getNumero()).isEqualTo("CTR-2026-000099");
        assertThat(c.getDateFin()).isEqualTo(LocalDate.of(2027, 12, 31));
        assertThat(c.getPrime()).isEqualTo(new BigDecimal("100.00"));
        assertThat(c.getGaranties()).containsExactlyInAnyOrder(vol, incendie);
        assertThat(c.getClient()).isSameAs(client);
        assertThat(c.getAgent()).isSameAs(agent);
        verify(paiements, never()).save(any());
    }

    @Test
    void demandeDuClientSansAgentAvecDateDeFinChoisie() {
        Contrat c = service.creer(5L, 10L, Set.of(1L), AUJOURDHUI, AUJOURDHUI.plusMonths(6),
                FrequencePaiement.ANNUELLE, null);

        assertThat(c.getAgent()).isNull();
        assertThat(c.getDateFin()).isEqualTo(AUJOURDHUI.plusMonths(6));
    }

    @ParameterizedTest
    @NullAndEmptySource
    void auMoinsUneGarantie(Set<Long> ids) {
        assertThatThrownBy(() -> creer(ids, AUJOURDHUI, null))
                .isInstanceOf(RegleMetierException.class).hasMessage("Au moins une garantie est obligatoire.");
        verify(contrats, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void dateDeFinApresLaDateDeDebut(int jours) {
        assertThatThrownBy(() -> creer(Set.of(1L), AUJOURDHUI, AUJOURDHUI.plusDays(jours)))
                .hasMessage("La date de fin doit être après la date de début.");
    }

    @Test
    void garantieHorsDuTypeOuDesactiveeRefusee() {
        garantie(3L, "5.00");
        assertThatThrownBy(() -> creer(Set.of(3L), AUJOURDHUI, null))
                .hasMessage(ContratService.GARANTIE_INDISPONIBLE);
        vol.setActif(false);
        assertThatThrownBy(() -> creer(Set.of(1L), AUJOURDHUI, null))
                .hasMessage(ContratService.GARANTIE_INDISPONIBLE);
    }

    @Test
    void typeDesactiveOuSaisieIncompleteRefuses() {
        assertThatThrownBy(() -> service.creer(5L, 10L, Set.of(1L), AUJOURDHUI, null, null, null))
                .hasMessage(ContratService.FREQUENCE_OBLIGATOIRE);
        assertThatThrownBy(() -> creer(Set.of(1L), null, null)).hasMessage(ContratService.DATE_DEBUT_OBLIGATOIRE);
        type.setActif(false);
        assertThatThrownBy(() -> creer(Set.of(1L), AUJOURDHUI, null)).hasMessage(ContratService.TYPE_INDISPONIBLE);
    }

    // --- Transitions autorisées ---

    @Test
    void enAttenteVersActif() {
        contrat(StatutContrat.EN_ATTENTE);
        assertThat(service.activer(1L, 7L).getStatut()).isEqualTo(StatutContrat.ACTIF);
        assertThat(echeances).hasSize(12);
    }

    @Test
    void enAttenteVersResilieDemandeRefusee() {
        contrat(StatutContrat.EN_ATTENTE);
        Contrat c = service.refuserDemande(1L, 7L, "  Dossier incomplet.  ");
        assertThat(c.getStatut()).isEqualTo(StatutContrat.RESILIE);
        assertThat(c.getMotifStatut()).isEqualTo("Dossier incomplet.");
    }

    @Test
    void actifVersSuspendu() {
        contrat(StatutContrat.ACTIF);
        Contrat c = service.suspendre(1L, "Impayés");
        assertThat(c.getStatut()).isEqualTo(StatutContrat.SUSPENDU);
        assertThat(c.getMotifStatut()).isEqualTo("Impayés");
    }

    @Test
    void suspenduVersActifSansNouvellesEcheances() {
        contrat(StatutContrat.SUSPENDU).setMotifStatut("Impayés");
        Contrat c = service.reactiver(1L);
        assertThat(c.getStatut()).isEqualTo(StatutContrat.ACTIF);
        assertThat(c.getMotifStatut()).isNull();
        verify(paiements, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(names = {"ACTIF", "SUSPENDU"})
    void resiliationAnnuleLesEcheancesNonPayees(StatutContrat de) {
        contrat(de);
        Paiement payee = echeance(StatutPaiement.PAYE, "8.33", AUJOURDHUI.minusMonths(1));
        Paiement enRetard = echeance(StatutPaiement.EN_ATTENTE, "8.33", AUJOURDHUI.minusDays(1));
        Paiement aVenir = echeance(StatutPaiement.EN_ATTENTE, "8.33", AUJOURDHUI.plusMonths(1));

        Contrat c = service.resilier(1L, "Vente du véhicule");

        assertThat(c.getStatut()).isEqualTo(StatutContrat.RESILIE);
        assertThat(c.getMotifStatut()).isEqualTo("Vente du véhicule");
        assertThat(payee.getStatut()).isEqualTo(StatutPaiement.PAYE);
        assertThat(enRetard.getStatut()).isEqualTo(StatutPaiement.ANNULE);
        assertThat(aVenir.getStatut()).isEqualTo(StatutPaiement.ANNULE);
    }

    @Test
    void actifEtSuspenduEchusVersExpire() {
        Contrat actif = contrat(StatutContrat.ACTIF);
        Contrat suspendu = contrat(StatutContrat.SUSPENDU);
        when(contrats.findByStatutInAndDateFinBefore(
                EnumSet.of(StatutContrat.ACTIF, StatutContrat.SUSPENDU), AUJOURDHUI))
                .thenReturn(List.of(actif, suspendu));

        assertThat(service.expirerContratsEchus()).isEqualTo(2);
        assertThat(actif.getStatut()).isEqualTo(StatutContrat.EXPIRE);
        assertThat(suspendu.getStatut()).isEqualTo(StatutContrat.EXPIRE);
    }

    @Test
    void aucunContratEchu() {
        assertThat(service.expirerContratsEchus()).isZero();
    }

    // --- Transitions refusées et motif ---

    /** Chaque action, depuis chaque statut que le tableau des transitions ne lui permet pas. */
    static Stream<Arguments> transitionsRefusees() {
        record Action(String nom, StatutContrat vers, Set<StatutContrat> depuis,
                      BiConsumer<ContratService, Long> appel) {
        }
        return Stream.of(
                new Action("activer", StatutContrat.ACTIF, EnumSet.of(StatutContrat.EN_ATTENTE),
                        (s, id) -> s.activer(id, 7L)),
                new Action("refuser", StatutContrat.RESILIE, EnumSet.of(StatutContrat.EN_ATTENTE),
                        (s, id) -> s.refuserDemande(id, 7L, "motif")),
                new Action("suspendre", StatutContrat.SUSPENDU, EnumSet.of(StatutContrat.ACTIF),
                        (s, id) -> s.suspendre(id, "motif")),
                new Action("reactiver", StatutContrat.ACTIF, EnumSet.of(StatutContrat.SUSPENDU),
                        ContratService::reactiver),
                new Action("resilier", StatutContrat.RESILIE,
                        EnumSet.of(StatutContrat.ACTIF, StatutContrat.SUSPENDU),
                        (s, id) -> s.resilier(id, "motif")))
                .flatMap(a -> EnumSet.complementOf(EnumSet.copyOf(a.depuis())).stream()
                        .map(de -> Arguments.of(a.nom(), de, a.vers(), a.appel())));
    }

    @ParameterizedTest(name = "{0} depuis {1}")
    @MethodSource("transitionsRefusees")
    void transitionRefusee(String action, StatutContrat de, StatutContrat vers,
                           BiConsumer<ContratService, Long> appel) {
        Contrat c = contrat(de);

        assertThatThrownBy(() -> appel.accept(service, 1L))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Transition impossible : " + de + " → " + vers + ".");
        assertThat(c.getStatut()).isEqualTo(de);
        verify(paiements, never()).save(any());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void motifObligatoire(String motif) {
        contrat(StatutContrat.EN_ATTENTE);
        assertThatThrownBy(() -> service.refuserDemande(1L, 7L, motif)).hasMessage("Le motif est obligatoire.");
        Contrat c = contrat(StatutContrat.ACTIF);
        assertThatThrownBy(() -> service.suspendre(1L, motif)).hasMessage("Le motif est obligatoire.");
        assertThatThrownBy(() -> service.resilier(1L, motif)).hasMessage("Le motif est obligatoire.");
        assertThat(c.getStatut()).isEqualTo(StatutContrat.ACTIF);
    }

    @Test
    void motifLimiteACinqCentsCaracteres() {
        contrat(StatutContrat.ACTIF);
        assertThatThrownBy(() -> service.suspendre(1L, "a".repeat(501))).hasMessage(ContratService.MOTIF_TROP_LONG);
        assertThat(service.suspendre(1L, "a".repeat(500)).getMotifStatut()).hasSize(500);
    }

    @Test
    void contratIntrouvable() {
        assertThatThrownBy(() -> service.activer(404L, 7L)).hasMessage(ContratService.CONTRAT_INTROUVABLE);
    }

    // --- Échéances ---

    @ParameterizedTest
    @CsvSource({"MENSUELLE, 12, 1, 8.33, 8.37", "TRIMESTRIELLE, 4, 3, 25.00, 25.00", "ANNUELLE, 1, 12, 100.00, 100.00"})
    void echeancesDUnePrimeDeCentEuros(FrequencePaiement f, int nombre, int mois, BigDecimal part,
                                       BigDecimal derniere) {
        contrat(StatutContrat.EN_ATTENTE).setFrequencePaiement(f);

        service.activer(1L, 7L);

        assertThat(echeances).hasSize(nombre);
        assertThat(echeances.subList(0, nombre - 1)).allSatisfy(p -> assertThat(p.getMontant()).isEqualTo(part));
        assertThat(echeances.getLast().getMontant()).isEqualTo(derniere);
        for (int i = 0; i < nombre; i++) {
            Paiement p = echeances.get(i);
            assertThat(p.getDateEcheance()).isEqualTo(AUJOURDHUI.plusMonths((long) i * mois));
            assertThat(p.getStatut()).isEqualTo(StatutPaiement.EN_ATTENTE);
            assertThat(p.getReference()).isEqualTo("PAY-2026-000001");
        }
    }

    @ParameterizedTest
    @CsvSource({"MENSUELLE, 1000.01", "TRIMESTRIELLE, 999.99", "ANNUELLE, 123.45", "MENSUELLE, 0.05"})
    void sommeDesEcheancesEgaleALaPrime(FrequencePaiement f, BigDecimal prime) {
        Contrat c = contrat(StatutContrat.EN_ATTENTE);
        c.setFrequencePaiement(f);
        c.setPrime(prime);

        service.activer(1L, 7L);

        assertThat(echeances.stream().map(Paiement::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo(prime);
        assertThat(echeances).allSatisfy(p -> assertThat(p.getMontant()).isPositive());
    }

    @Test
    void echeancesDUnContratCommenceLeTrenteEtUn() {
        contrat(StatutContrat.EN_ATTENTE).setDateDebut(LocalDate.of(2027, 1, 31));

        service.activer(1L, 7L);

        assertThat(echeances).extracting(Paiement::getDateEcheance)
                .startsWith(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 31));
    }

    // --- Modification des garanties ---

    @Test
    @SuppressWarnings("unchecked")
    void garantiesDUnContratActifRecalculentLaPrimeEtLesEcheancesEnAttente() {
        Contrat c = contrat(StatutContrat.ACTIF);
        c.setDateDebut(AUJOURDHUI.minusMonths(2));
        Paiement payee = echeance(StatutPaiement.PAYE, "8.33", AUJOURDHUI.minusMonths(2));
        Paiement enAttente = echeance(StatutPaiement.EN_ATTENTE, "8.33", AUJOURDHUI.minusMonths(1));

        service.modifierGaranties(1L, Set.of(1L, 2L));

        assertThat(c.getPrime()).isEqualTo(new BigDecimal("100.00"));
        verify(paiements).deleteAll(List.of(enAttente));
        assertThat(echeances).contains(payee).doesNotContain(enAttente);
        List<Paiement> nouvelles = echeances.stream().filter(p -> p != payee).toList();
        // Dix dates restantes (aujourd'hui comprise) pour 100,00 - 8,33 = 91,67 €.
        assertThat(nouvelles).hasSize(10);
        assertThat(nouvelles.getFirst().getDateEcheance()).isEqualTo(AUJOURDHUI);
        assertThat(nouvelles.getFirst().getMontant()).isEqualTo(new BigDecimal("9.16"));
        assertThat(nouvelles.getLast().getMontant()).isEqualTo(new BigDecimal("9.23"));
    }

    private void assertEcheancierCoherent(Contrat c) {
        assertThat(echeances).extracting(Paiement::getDateEcheance).doesNotHaveDuplicates();
        assertThat(echeances.stream().map(Paiement::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo(c.getPrime());
    }

    private static void payer(Paiement p) {
        p.setStatut(StatutPaiement.PAYE);
    }

    /** Aucune, la première (datée d'aujourd'hui), une à venir payée d'avance, ou la première et la dernière. */
    @ParameterizedTest
    @CsvSource({
            "MENSUELLE, '', 12", "MENSUELLE, 0, 12", "MENSUELLE, 3, 12", "MENSUELLE, 0 11, 12",
            "TRIMESTRIELLE, '', 4", "TRIMESTRIELLE, 0, 4", "TRIMESTRIELLE, 2, 4", "TRIMESTRIELLE, 0 3, 4",
            "ANNUELLE, '', 1", "ANNUELLE, 0, 1"})
    void regenerationSansDateEnDoubleEtSommeEgaleALaPrime(FrequencePaiement f, String payees, int total) {
        Contrat c = contrat(StatutContrat.EN_ATTENTE);
        c.setFrequencePaiement(f);
        service.activer(1L, 7L);
        List<Paiement> reglees = Stream.of(payees.split(" ")).filter(i -> !i.isEmpty())
                .map(i -> echeances.get(Integer.parseInt(i))).toList();
        reglees.forEach(ContratServiceTest::payer);

        service.modifierGaranties(1L, Set.of(1L, 2L));

        assertThat(echeances).hasSize(total).containsAll(reglees);
        assertEcheancierCoherent(c);
    }

    @ParameterizedTest
    @EnumSource(FrequencePaiement.class)
    void augmentationDeLaPrimeAvecUneEcheancePayee(FrequencePaiement f) {
        Contrat c = contrat(StatutContrat.EN_ATTENTE);
        c.setFrequencePaiement(f);
        c.setPrime(new BigDecimal("74.50"));
        service.activer(1L, 7L);
        Paiement reglee = echeances.getFirst();
        payer(reglee);

        service.modifierGaranties(1L, Set.of(1L, 2L));

        assertThat(c.getPrime()).isEqualTo(new BigDecimal("100.00"));
        assertThat(echeances).contains(reglee);
        assertEcheancierCoherent(c);
    }

    @ParameterizedTest
    @EnumSource(names = {"EN_ATTENTE", "ACTIF"})
    void memesGarantiesRienNeChange(StatutContrat statut) {
        Contrat c = contrat(statut);
        Paiement enAttente = echeance(StatutPaiement.EN_ATTENTE, "100.00", AUJOURDHUI.minusDays(1));
        vol.setTarifAnnuel(new BigDecimal("500.00"));
        vol.setActif(false);

        service.modifierGaranties(1L, Set.of(1L));

        assertThat(c.getPrime()).isEqualTo(new BigDecimal("100.00"));
        assertThat(c.getGaranties()).containsExactly(vol);
        assertThat(echeances).containsExactly(enAttente);
        verify(paiements, never()).deleteAll(any());
        verify(paiements, never()).save(any());
    }

    @Test
    void garantieDesactiveeRefuseeSiLesGarantiesChangent() {
        contrat(StatutContrat.ACTIF);
        vol.setActif(false);

        assertThatThrownBy(() -> service.modifierGaranties(1L, Set.of(1L, 2L)))
                .hasMessage(ContratService.GARANTIE_INDISPONIBLE);
    }

    @Test
    void sansDateLibreEtAujourdhuiPayeLeSupplementPasseAuPremierJourLibre() {
        Contrat c = contrat(StatutContrat.ACTIF);
        c.setFrequencePaiement(FrequencePaiement.ANNUELLE);
        echeance(StatutPaiement.PAYE, "74.50", AUJOURDHUI);
        echeance(StatutPaiement.PAYE, "5.00", AUJOURDHUI.plusDays(1));

        service.modifierGaranties(1L, Set.of(1L, 2L));

        assertThat(echeances.getLast().getDateEcheance()).isEqualTo(AUJOURDHUI.plusDays(2));
        assertThat(echeances.getLast().getMontant()).isEqualTo(new BigDecimal("20.50"));
        assertEcheancierCoherent(c);
    }

    @Test
    void sansDateRestanteLeSupplementEstDemandeAujourdhui() {
        Contrat c = contrat(StatutContrat.ACTIF);
        c.setFrequencePaiement(FrequencePaiement.ANNUELLE);
        c.setDateDebut(AUJOURDHUI.minusMonths(2));
        echeance(StatutPaiement.PAYE, "74.50", AUJOURDHUI.minusMonths(2));

        service.modifierGaranties(1L, Set.of(1L, 2L));

        assertThat(echeances).hasSize(2);
        assertThat(echeances.getLast().getMontant()).isEqualTo(new BigDecimal("25.50"));
        assertThat(echeances.getLast().getDateEcheance()).isEqualTo(AUJOURDHUI);
    }

    @Test
    void rienARecreerQuandLaNouvellePrimeEstDejaPayee() {
        Contrat c = contrat(StatutContrat.ACTIF);
        echeance(StatutPaiement.PAYE, "100.00", AUJOURDHUI);

        service.modifierGaranties(1L, Set.of(2L));

        assertThat(c.getPrime()).isEqualTo(new BigDecimal("60.00"));
        verify(paiements, never()).save(any());
    }

    @Test
    void garantiesDUneDemandeEnAttenteSansEcheances() {
        contrat(StatutContrat.EN_ATTENTE);

        assertThat(service.modifierGaranties(1L, Set.of(2L)).getPrime()).isEqualTo(new BigDecimal("60.00"));
        verify(paiements, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(names = {"SUSPENDU", "EXPIRE", "RESILIE"})
    void garantiesNonModifiables(StatutContrat statut) {
        contrat(statut);
        assertThatThrownBy(() -> service.modifierGaranties(1L, Set.of(2L))).hasMessage(ContratService.NON_MODIFIABLE);
    }

    @Test
    void modificationSansGarantieRefusee() {
        Contrat c = contrat(StatutContrat.ACTIF);
        assertThatThrownBy(() -> service.modifierGaranties(1L, Set.of()))
                .hasMessage("Au moins une garantie est obligatoire.");
        assertThat(c.getGaranties()).containsExactly(vol);
        assertThat(c.getPrime()).isEqualTo(new BigDecimal("100.00"));
    }

    // --- Renouvellement ---

    @Test
    void renouvellementAuxTarifsActuels() {
        Contrat ancien = contrat(StatutContrat.ACTIF);
        ancien.setDateFin(AUJOURDHUI.plusDays(60));
        vol.setTarifAnnuel(new BigDecimal("50.00"));

        Contrat nouveau = service.renouveler(1L);

        assertThat(nouveau.getStatut()).isEqualTo(StatutContrat.EN_ATTENTE);
        assertThat(nouveau.getContratOrigine()).isSameAs(ancien);
        assertThat(nouveau.getClient()).isSameAs(client);
        assertThat(nouveau.getTypeAssurance()).isSameAs(type);
        assertThat(nouveau.getAgent()).isSameAs(agent);
        assertThat(nouveau.getGaranties()).containsExactly(vol);
        assertThat(nouveau.getFrequencePaiement()).isEqualTo(FrequencePaiement.MENSUELLE);
        assertThat(nouveau.getDateDebut()).isEqualTo(AUJOURDHUI.plusDays(61));
        assertThat(nouveau.getDateFin()).isEqualTo(AUJOURDHUI.plusDays(61).plusYears(1).minusDays(1));
        assertThat(nouveau.getPrime()).isEqualTo(new BigDecimal("84.50"));
        assertThat(ancien.getPrime()).isEqualTo(new BigDecimal("100.00"));
        assertThat(ancien.getStatut()).isEqualTo(StatutContrat.ACTIF);
    }

    @Test
    void renouvellementDUnContratExpireDemarreAujourdhui() {
        contrat(StatutContrat.EXPIRE).setDateFin(AUJOURDHUI.minusMonths(3));

        assertThat(service.renouveler(1L).getDateDebut()).isEqualTo(AUJOURDHUI);
    }

    @Test
    void renouvellementRefuseAPlusDeSoixanteJours() {
        contrat(StatutContrat.ACTIF).setDateFin(AUJOURDHUI.plusDays(61));

        assertThatThrownBy(() -> service.renouveler(1L))
                .hasMessage("Ce contrat ne peut pas encore être renouvelé.");
        verify(contrats, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(names = {"EN_ATTENTE", "SUSPENDU", "RESILIE"})
    void renouvellementRefuseSelonLeStatut(StatutContrat statut) {
        contrat(statut).setDateFin(AUJOURDHUI.plusDays(10));

        assertThatThrownBy(() -> service.renouveler(1L))
                .hasMessage("Ce contrat ne peut pas encore être renouvelé.");
    }

    @Test
    void doubleRenouvellementRefuse() {
        contrat(StatutContrat.EXPIRE);
        when(contrats.existsByContratOrigineId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.renouveler(1L)).hasMessage("Ce contrat a déjà été renouvelé.");
        verify(contrats, never()).save(any());
    }

    @Test
    void renouvellementSansLesGarantiesQuiNeSontPlusProposees() {
        contrat(StatutContrat.EXPIRE).setGaranties(new HashSet<>(Set.of(vol, incendie)));
        incendie.setActif(false);

        assertThat(service.renouveler(1L).getGaranties()).containsExactly(vol);

        vol.setActif(false);
        assertThatThrownBy(() -> service.renouveler(1L)).hasMessage("Au moins une garantie est obligatoire.");
    }

    @Test
    void renouvellementRefuseSiLeTypeEstDesactive() {
        contrat(StatutContrat.EXPIRE);
        type.setActif(false);

        assertThatThrownBy(() -> service.renouveler(1L)).hasMessage(ContratService.TYPE_INDISPONIBLE);
    }

    // --- Modification complète ---

    private TypeAssurance autreType(Garantie... disponibles) {
        TypeAssurance autre = new TypeAssurance();
        autre.setId(11L);
        autre.setPrixBase(new BigDecimal("10.00"));
        autre.setGarantiesDisponibles(new HashSet<>(Set.of(disponibles)));
        when(types.findAvecGaranties(11L)).thenReturn(Optional.of(autre));
        return autre;
    }

    @Test
    void contratEnAttenteEntierementModifiable() {
        Contrat c = contrat(StatutContrat.EN_ATTENTE);
        TypeAssurance autre = autreType(incendie);

        service.modifier(1L, 11L, Set.of(2L), AUJOURDHUI.plusDays(3), null, FrequencePaiement.ANNUELLE);

        assertThat(c.getTypeAssurance()).isSameAs(autre);
        assertThat(c.getGaranties()).containsExactly(incendie);
        assertThat(c.getPrime()).isEqualTo(new BigDecimal("35.50"));
        assertThat(c.getDateDebut()).isEqualTo(AUJOURDHUI.plusDays(3));
        assertThat(c.getDateFin()).isEqualTo(AUJOURDHUI.plusDays(3).plusYears(1).minusDays(1));
        assertThat(c.getFrequencePaiement()).isEqualTo(FrequencePaiement.ANNUELLE);
        verify(paiements, never()).save(any());
    }

    @Test
    void primeFigeeSiNiLeTypeNiLesGarantiesNeChangent() {
        Contrat c = contrat(StatutContrat.EN_ATTENTE);

        service.modifier(1L, 10L, Set.of(1L), AUJOURDHUI, AUJOURDHUI.plusMonths(6), FrequencePaiement.ANNUELLE);

        assertThat(c.getPrime()).isEqualTo(new BigDecimal("100.00"));
        assertThat(c.getDateFin()).isEqualTo(AUJOURDHUI.plusMonths(6));
    }

    @Test
    void modificationRefuseeSansRienChanger() {
        Contrat c = contrat(StatutContrat.EN_ATTENTE);
        autreType(incendie);

        assertThatThrownBy(() -> service.modifier(1L, 11L, Set.of(2L), AUJOURDHUI, AUJOURDHUI,
                FrequencePaiement.ANNUELLE)).hasMessage(ContratService.DATE_FIN_AVANT_DEBUT);
        assertThatThrownBy(() -> service.modifier(1L, 11L, Set.of(1L), AUJOURDHUI, null,
                FrequencePaiement.ANNUELLE)).hasMessage(ContratService.GARANTIE_INDISPONIBLE);
        assertThat(c.getTypeAssurance()).isSameAs(type);
        assertThat(c.getFrequencePaiement()).isEqualTo(FrequencePaiement.MENSUELLE);
    }

    @Test
    void contratActifSeulesLesGarantiesChangent() {
        Contrat c = contrat(StatutContrat.ACTIF);

        assertThatThrownBy(() -> service.modifier(1L, null, Set.of(2L), AUJOURDHUI.plusDays(1), null, null))
                .hasMessage(ContratService.SEULES_GARANTIES);
        assertThatThrownBy(() -> service.modifier(1L, 11L, Set.of(2L), null, null, null))
                .hasMessage(ContratService.SEULES_GARANTIES);
        assertThat(c.getGaranties()).containsExactly(vol);

        service.modifier(1L, 10L, Set.of(1L, 2L), null, null, null);

        assertThat(c.getPrime()).isEqualTo(new BigDecimal("100.00"));
        assertThat(c.getGaranties()).containsExactlyInAnyOrder(vol, incendie);
        assertThat(echeances).isNotEmpty();
    }

    @ParameterizedTest
    @EnumSource(names = {"SUSPENDU", "EXPIRE", "RESILIE"})
    void modificationRefuseeSelonLeStatut(StatutContrat statut) {
        contrat(statut);
        assertThatThrownBy(() -> service.modifier(1L, 10L, Set.of(1L), AUJOURDHUI, null, FrequencePaiement.ANNUELLE))
                .hasMessage(ContratService.NON_MODIFIABLE);
    }

    @Test
    void estimationDeLaPrimeSansRienEnregistrer() {
        Contrat c = contrat(StatutContrat.EN_ATTENTE);
        when(contrats.findFiche(1L)).thenReturn(Optional.of(c));

        assertThat(service.estimerPrime(null, 10L, Set.of(1L, 2L))).isEqualTo(new BigDecimal("100.00"));
        assertThat(service.estimerPrime(1L, 10L, Set.of(1L))).isEqualTo(new BigDecimal("100.00"));
        assertThat(service.estimerPrime(1L, 10L, Set.of(2L))).isEqualTo(new BigDecimal("60.00"));
        assertThatThrownBy(() -> service.estimerPrime(null, 10L, Set.of()))
                .hasMessage(ContratService.AUCUNE_GARANTIE);
        verify(contrats, never()).save(any());
    }

    @Test
    void contratInexistantIntrouvable() {
        assertThatThrownBy(() -> service.trouver(404L)).isInstanceOf(IntrouvableException.class);
    }

    // --- Actions possibles ---

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
            "EN_ATTENTE, modifier activer refuser",
            "ACTIF, modifier suspendre resilier",
            "SUSPENDU, reactiver resilier",
            "EXPIRE, renouveler",
            "RESILIE, ''"
    })
    void actionsPossiblesSelonLeStatut(StatutContrat statut, String attendues) {
        Contrat c = contrat(statut);
        assertThat(String.join(" ", service.actionsPossibles(c))).isEqualTo(attendues);
    }

    @Test
    void renouvelerProposeSeulementSiLeRenouvellementEstPermis() {
        Contrat c = contrat(StatutContrat.ACTIF);
        c.setDateFin(AUJOURDHUI.plusDays(61));
        assertThat(service.actionsPossibles(c)).doesNotContain("renouveler");

        c.setDateFin(AUJOURDHUI.plusDays(60));
        assertThat(service.actionsPossibles(c)).contains("renouveler");

        when(contrats.existsByContratOrigineId(1L)).thenReturn(true);
        assertThat(service.actionsPossibles(c)).doesNotContain("renouveler");

        when(contrats.existsByContratOrigineId(1L)).thenReturn(false);
        type.setActif(false);
        assertThat(service.actionsPossibles(c)).doesNotContain("renouveler");
    }

    // --- Agent du contrat ---

    @Test
    void agentQuiValideOuRefuseRattacheAUneDemandeSansAgent() {
        contrat(StatutContrat.EN_ATTENTE).setAgent(null);
        assertThat(service.activer(1L, 7L).getAgent()).isSameAs(agent);

        contrat(StatutContrat.EN_ATTENTE).setAgent(null);
        assertThat(service.refuserDemande(1L, 7L, "Dossier incomplet.").getAgent()).isSameAs(agent);
    }

    @Test
    void agentCreateurConserve() {
        Utilisateur createur = new Utilisateur();
        createur.setId(8L);

        contrat(StatutContrat.EN_ATTENTE).setAgent(createur);
        assertThat(service.activer(1L, 7L).getAgent()).isSameAs(createur);

        contrat(StatutContrat.EN_ATTENTE).setAgent(createur);
        assertThat(service.refuserDemande(1L, 7L, "Dossier incomplet.").getAgent()).isSameAs(createur);
    }

    @Test
    void decisionRefuseeSansRattacherDAgent() {
        Contrat c = contrat(StatutContrat.EN_ATTENTE);
        c.setAgent(null);

        assertThatThrownBy(() -> service.refuserDemande(1L, 7L, " ")).hasMessage(ContratService.MOTIF_OBLIGATOIRE);

        assertThat(c.getAgent()).isNull();
    }

    // --- Saisies forgées ---

    @Test
    void garantieVideRefusee() {
        Set<Long> ids = new HashSet<>(Arrays.asList(null, 1L));
        Contrat c = contrat(StatutContrat.EN_ATTENTE);
        when(contrats.findFiche(1L)).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> creer(ids, AUJOURDHUI, null)).hasMessage(ContratService.GARANTIE_INDISPONIBLE);
        assertThatThrownBy(() -> service.estimerPrime(null, 10L, ids))
                .hasMessage(ContratService.GARANTIE_INDISPONIBLE);
        assertThatThrownBy(() -> service.estimerPrime(1L, 10L, ids))
                .hasMessage(ContratService.GARANTIE_INDISPONIBLE);
        assertThatThrownBy(() -> service.modifierGaranties(1L, ids))
                .hasMessage(ContratService.GARANTIE_INDISPONIBLE);
        verify(contrats, never()).save(any());
    }

    @Test
    void datesHorsBornesRefusees() {
        assertThatThrownBy(() -> creer(Set.of(1L), LocalDate.MAX, null))
                .hasMessage(ContratService.DATE_DEBUT_INVALIDE);
        assertThatThrownBy(() -> creer(Set.of(1L), LocalDate.MIN, null))
                .hasMessage(ContratService.DATE_DEBUT_INVALIDE);
        assertThatThrownBy(() -> creer(Set.of(1L), AUJOURDHUI, LocalDate.MAX))
                .hasMessage(ContratService.DATE_FIN_INVALIDE);
        verify(contrats, never()).save(any());
    }
}
