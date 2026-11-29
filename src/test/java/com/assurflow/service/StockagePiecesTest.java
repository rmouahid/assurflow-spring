package com.assurflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.assurflow.model.Client;
import com.assurflow.model.Contrat;
import com.assurflow.model.PieceJustificative;
import com.assurflow.model.Role;
import com.assurflow.model.Sinistre;
import com.assurflow.model.StatutSinistre;
import com.assurflow.repository.PieceJustificativeRepository;
import com.assurflow.repository.SinistreRepository;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class StockagePiecesTest {

    @TempDir
    Path dossier;

    private final SinistreRepository sinistres = mock(SinistreRepository.class);
    private final PieceJustificativeRepository pieces = mock(PieceJustificativeRepository.class);
    private Sinistre sinistre;
    private StockagePieces stockage;

    @BeforeEach
    void preparer() {
        stockage = new StockagePieces(dossier, sinistres, pieces);
        Client client = new Client();
        client.setId(10L);
        Contrat contrat = new Contrat();
        contrat.setClient(client);
        sinistre = new Sinistre();
        sinistre.setContrat(contrat);
        sinistre.setStatut(StatutSinistre.DECLARE);
        when(sinistres.findPourModification(42L)).thenReturn(Optional.of(sinistre));
    }

    @Test
    void refuseExecutableRenommeEnPdf() {
        verifierRefus(fichier("MZ"), "Seuls les fichiers PDF, JPG et PNG sont acceptés.");
    }

    @Test
    void refuseFichierDePlusDeCinqMo() {
        MockMultipartFile fichier = new MockMultipartFile("fichiers", "constat.pdf", "application/pdf",
                new byte[StockagePieces.TAILLE_MAX + 1]);
        verifierRefus(fichier, "Chaque fichier doit faire 5 Mo au maximum.");
    }

    @Test
    void refuseSixiemePiece() {
        when(pieces.countBySinistreId(42L)).thenReturn(5L);
        verifierRefus(fichier("%PDF-1.4"), "Un sinistre accepte 5 pièces justificatives au maximum.");
    }

    @Test
    void refuseDepotSurUnDossierAccepte() {
        sinistre.setStatut(StatutSinistre.ACCEPTE);
        verifierRefus(fichier("%PDF-1.4"),
                "Des pièces ne peuvent être ajoutées que tant que le sinistre est déclaré ou en analyse.");
        verifyNoInteractions(pieces);
    }

    @Test
    void reserveLaLectureAuProprietaireEtAuxAgentsEtAdministrateurs() {
        PieceJustificative piece = new PieceJustificative();
        piece.setSinistre(sinistre);
        when(pieces.findById(7L)).thenReturn(Optional.of(piece));

        assertThat(stockage.trouver(7L, Role.CLIENT, 10L)).isSameAs(piece);
        assertThat(stockage.trouver(7L, Role.AGENT, null)).isSameAs(piece);
        assertThat(stockage.trouver(7L, Role.ADMIN, null)).isSameAs(piece);
        assertThatThrownBy(() -> stockage.trouver(7L, Role.CLIENT, 11L))
                .isInstanceOf(IntrouvableException.class);
    }

    @Test
    void enregistreLeContenuSousUnUuidEtNettoieLeFichierSiLaTransactionEstAnnulee() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            stockage.ajouter(10L, 42L, fichier("%PDF-1.4"));
            var enregistrement = ArgumentCaptor.forClass(PieceJustificative.class);
            verify(pieces).save(enregistrement.capture());
            PieceJustificative piece = enregistrement.getValue();
            assertThat(piece.getTypeMime()).isEqualTo("application/pdf");
            assertThat(piece.getCheminStockage()).matches("[0-9a-f-]{36}");
            assertThat(stockage.fichierDe(piece)).hasContent("%PDF-1.4");

            TransactionSynchronizationManager.getSynchronizations().forEach(
                    synchronisation -> synchronisation.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
            assertThat(dossier).isEmptyDirectory();
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private void verifierRefus(MockMultipartFile fichier, String message) {
        assertThatThrownBy(() -> stockage.ajouter(10L, 42L, fichier))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage(message);
        assertThat(dossier).isEmptyDirectory();
    }

    private static MockMultipartFile fichier(String contenu) {
        return new MockMultipartFile("fichiers", "constat.pdf", "application/pdf",
                contenu.getBytes(StandardCharsets.UTF_8));
    }
}
