package com.assurflow.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Fichier déposé par le client à l'appui d'un sinistre. Le fichier est stocké
 * sous un nom généré ; {@code nomOriginal} sert seulement à l'affichage.
 */
@Entity
@Table(name = "piece_justificative")
public class PieceJustificative extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sinistre_id", nullable = false)
    private Sinistre sinistre;

    @Column(name = "nom_original", nullable = false, length = 255)
    private String nomOriginal;

    /** Nom généré du fichier dans le dossier de dépôt ; unique. */
    @Column(name = "chemin_stockage", nullable = false, unique = true, length = 255)
    private String cheminStockage;

    @Column(name = "type_mime", nullable = false, length = 50)
    private String typeMime;

    /** Taille en octets. */
    @Column(name = "taille", nullable = false)
    private long taille;

    @Column(name = "date_depot", nullable = false, updatable = false)
    private LocalDateTime dateDepot;

    public PieceJustificative() {
    }

    @PrePersist
    void avantInsertion() {
        if (dateDepot == null) {
            dateDepot = LocalDateTime.now();
        }
    }

    public Sinistre getSinistre() {
        return sinistre;
    }

    public void setSinistre(Sinistre sinistre) {
        this.sinistre = sinistre;
    }

    public String getNomOriginal() {
        return nomOriginal;
    }

    public void setNomOriginal(String nomOriginal) {
        this.nomOriginal = nomOriginal;
    }

    public String getCheminStockage() {
        return cheminStockage;
    }

    public void setCheminStockage(String cheminStockage) {
        this.cheminStockage = cheminStockage;
    }

    public String getTypeMime() {
        return typeMime;
    }

    public void setTypeMime(String typeMime) {
        this.typeMime = typeMime;
    }

    public long getTaille() {
        return taille;
    }

    public void setTaille(long taille) {
        this.taille = taille;
    }

    public LocalDateTime getDateDepot() {
        return dateDepot;
    }

    public void setDateDepot(LocalDateTime dateDepot) {
        this.dateDepot = dateDepot;
    }
}
