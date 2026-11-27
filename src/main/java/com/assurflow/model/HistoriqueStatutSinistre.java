package com.assurflow.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Une ligne par changement de statut d'un sinistre : qui, quand, de quel
 * statut à quel statut. {@code ancienStatut} est vide pour la ligne créée à la
 * déclaration.
 */
@Entity
@Table(name = "historique_statut_sinistre")
public class HistoriqueStatutSinistre extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sinistre_id", nullable = false)
    private Sinistre sinistre;

    @Enumerated(EnumType.STRING)
    @Column(name = "ancien_statut", length = 15)
    private StatutSinistre ancienStatut;

    @Enumerated(EnumType.STRING)
    @Column(name = "nouveau_statut", nullable = false, length = 15)
    private StatutSinistre nouveauStatut;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "auteur_id", nullable = false)
    private Utilisateur auteur;

    @Column(name = "date_changement", nullable = false, updatable = false)
    private LocalDateTime dateChangement;

    @Column(name = "commentaire", length = 500)
    private String commentaire;

    public HistoriqueStatutSinistre() {
    }

    @PrePersist
    void avantInsertion() {
        if (dateChangement == null) {
            dateChangement = LocalDateTime.now();
        }
    }

    public Sinistre getSinistre() {
        return sinistre;
    }

    public void setSinistre(Sinistre sinistre) {
        this.sinistre = sinistre;
    }

    public StatutSinistre getAncienStatut() {
        return ancienStatut;
    }

    public void setAncienStatut(StatutSinistre ancienStatut) {
        this.ancienStatut = ancienStatut;
    }

    public StatutSinistre getNouveauStatut() {
        return nouveauStatut;
    }

    public void setNouveauStatut(StatutSinistre nouveauStatut) {
        this.nouveauStatut = nouveauStatut;
    }

    public Utilisateur getAuteur() {
        return auteur;
    }

    public void setAuteur(Utilisateur auteur) {
        this.auteur = auteur;
    }

    public LocalDateTime getDateChangement() {
        return dateChangement;
    }

    public void setDateChangement(LocalDateTime dateChangement) {
        this.dateChangement = dateChangement;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public void setCommentaire(String commentaire) {
        this.commentaire = commentaire;
    }
}
