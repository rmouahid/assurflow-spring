package com.assurflow.service;

import com.assurflow.model.PieceJustificative;
import com.assurflow.model.Role;
import com.assurflow.model.Sinistre;
import com.assurflow.model.StatutSinistre;
import com.assurflow.repository.PieceJustificativeRepository;
import com.assurflow.repository.SinistreRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

/** Dépôt et lecture des pièces justificatives d'un sinistre. */
@Service
public class StockagePieces {

    public static final int NOMBRE_MAX = 5;
    public static final int TAILLE_MAX = 5 * 1024 * 1024;
    public static final String PIECE_INTROUVABLE = "Pièce introuvable.";
    private static final String TYPE_REFUSE = "Seuls les fichiers PDF, JPG et PNG sont acceptés.";
    private static final String TAILLE_DEPASSEE = "Chaque fichier doit faire 5 Mo au maximum.";
    private static final String NOMBRE_DEPASSE = "Un sinistre accepte 5 pièces justificatives au maximum.";
    private static final Logger JOURNAL = LoggerFactory.getLogger(StockagePieces.class);

    private enum Format {
        PDF("application/pdf", Set.of("pdf"), new byte[] {0x25, 0x50, 0x44, 0x46}),
        JPG("image/jpeg", Set.of("jpg", "jpeg"), new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff}),
        PNG("image/png", Set.of("png"), new byte[] {(byte) 0x89, 0x50, 0x4e, 0x47});

        private final String mime;
        private final Set<String> extensions;
        private final byte[] signature;

        Format(String mime, Set<String> extensions, byte[] signature) {
            this.mime = mime;
            this.extensions = extensions;
            this.signature = signature;
        }
    }

    private final Path dossier;
    private final SinistreRepository sinistres;
    private final PieceJustificativeRepository pieces;

    public StockagePieces(@Value("${assurflow.upload-dir}") Path dossier,
                          SinistreRepository sinistres, PieceJustificativeRepository pieces) {
        this.dossier = dossier.toAbsolutePath().normalize();
        this.sinistres = sinistres;
        this.pieces = pieces;
    }

    public static boolean depotOuvert(StatutSinistre statut) {
        return statut == StatutSinistre.DECLARE || statut == StatutSinistre.EN_ANALYSE;
    }

    /** Une transaction par pièce, avec le même verrou que les transitions de statut. */
    @Transactional
    public void ajouter(Long clientId, Long sinistreId, MultipartFile fichier) {
        Sinistre sinistre = sinistres.findPourModification(sinistreId)
                .filter(s -> s.getContrat().getClient().getId().equals(clientId))
                .orElseThrow(() -> new IntrouvableException(SinistreService.SINISTRE_INTROUVABLE));
        if (!depotOuvert(sinistre.getStatut())) {
            throw new RegleMetierException(
                    "Des pièces ne peuvent être ajoutées que tant que le sinistre est déclaré ou en analyse.");
        }
        if (pieces.countBySinistreId(sinistreId) >= NOMBRE_MAX) {
            throw new RegleMetierException(NOMBRE_DEPASSE);
        }
        if (fichier.getSize() > TAILLE_MAX) {
            throw new RegleMetierException(TAILLE_DEPASSEE);
        }

        String nom = nomAffichable(fichier.getOriginalFilename());
        try (var flux = fichier.getInputStream()) {
            byte[] contenu = flux.readNBytes(TAILLE_MAX + 1);
            if (contenu.length > TAILLE_MAX) {
                throw new RegleMetierException(TAILLE_DEPASSEE);
            }
            if (contenu.length == 0) {
                throw new RegleMetierException("Le fichier est vide.");
            }
            Format format = reconnaitre(nom, contenu);
            Path chemin = ecrire(contenu);
            PieceJustificative piece = new PieceJustificative();
            piece.setSinistre(sinistre);
            piece.setNomOriginal(nom);
            piece.setCheminStockage(chemin.getFileName().toString());
            piece.setTypeMime(format.mime);
            piece.setTaille(contenu.length);
            pieces.save(piece);
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible d'enregistrer la pièce justificative.", e);
        }
    }

    @Transactional(readOnly = true)
    public PieceJustificative trouver(Long id, Role role, Long clientId) {
        return pieces.findById(id)
                .filter(p -> role == Role.AGENT || role == Role.ADMIN
                        || (role == Role.CLIENT && clientId != null
                        && clientId.equals(p.getSinistre().getContrat().getClient().getId())))
                .orElseThrow(() -> new IntrouvableException(PIECE_INTROUVABLE));
    }

    public Path fichierDe(PieceJustificative piece) {
        Path fichier = dossier.resolve(piece.getCheminStockage()).normalize();
        if (!fichier.startsWith(dossier) || !Files.isRegularFile(fichier, LinkOption.NOFOLLOW_LINKS)) {
            throw new IntrouvableException(PIECE_INTROUVABLE);
        }
        return fichier;
    }

    private Path ecrire(byte[] contenu) throws IOException {
        Files.createDirectories(dossier);
        Path chemin = dossier.resolve(UUID.randomUUID().toString());
        try (var sortie = Files.newOutputStream(chemin, StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE)) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int statut) {
                    if (statut == STATUS_ROLLED_BACK) {
                        try {
                            Files.deleteIfExists(chemin);
                        } catch (IOException e) {
                            JOURNAL.warn("Impossible de supprimer le fichier de la pièce annulée.", e);
                        }
                    }
                }
            });
            sortie.write(contenu);
        }
        return chemin;
    }

    private static Format reconnaitre(String nom, byte[] contenu) {
        int point = nom.lastIndexOf('.');
        String extension = point < 0 ? "" : nom.substring(point + 1).toLowerCase(Locale.ROOT);
        for (Format format : Format.values()) {
            int longueur = format.signature.length;
            if (format.extensions.contains(extension) && contenu.length >= longueur
                    && Arrays.equals(contenu, 0, longueur, format.signature, 0, longueur)) {
                return format;
            }
        }
        throw new RegleMetierException(TYPE_REFUSE);
    }

    private static String nomAffichable(String brut) {
        String nom = brut == null ? "" : brut.replaceAll("\\p{Cntrl}", "");
        nom = nom.substring(Math.max(nom.lastIndexOf('/'), nom.lastIndexOf('\\')) + 1).trim();
        if (nom.isEmpty()) {
            return "fichier";
        }
        return nom.length() > 255 ? nom.substring(nom.length() - 255) : nom;
    }
}
