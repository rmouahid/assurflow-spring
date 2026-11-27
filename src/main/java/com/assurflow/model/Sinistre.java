package com.assurflow.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Sinistre déclaré sur un contrat, au titre d'une garantie. Il est pris en
 * charge par un agent, qui l'accepte ou le refuse, puis l'indemnise.
 *
 * <p>Les règles de transition de statut sont dans {@code SinistreService}, pas ici.
 */
@Entity
@Table(name = "sinistre")
public class Sinistre extends BaseEntity {

    /** Format {@code SIN-2026-000001}, attribué par {@code SinistreDao.nextNumero()}. */
    @Column(name = "numero", nullable = false, unique = true, length = 20)
    private String numero;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contrat_id", nullable = false)
    private Contrat contrat;

    /** Garantie du contrat au titre de laquelle le sinistre est déclaré. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "garantie_id", nullable = false)
    private Garantie garantie;

    /** Agent qui traite le sinistre ; vide tant qu'aucun agent ne l'a pris en charge. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_traitant_id")
    private Utilisateur agentTraitant;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_sinistre", nullable = false, length = 25)
    private TypeSinistre typeSinistre;

    @Column(name = "date_survenance", nullable = false)
    private LocalDate dateSurvenance;

    @Column(name = "date_declaration", nullable = false, updatable = false)
    private LocalDateTime dateDeclaration;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "montant_estime", nullable = false, precision = 12, scale = 2)
    private BigDecimal montantEstime;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 15)
    private StatutSinistre statut;

    /** Renseigné quand le sinistre est accepté ou indemnisé. */
    @Column(name = "montant_indemnisation", precision = 12, scale = 2)
    private BigDecimal montantIndemnisation;

    /** Renseigné quand le sinistre est refusé. */
    @Column(name = "motif_refus", length = 500)
    private String motifRefus;

    /** Date de l'acceptation ou du refus ; sert au délai moyen de traitement. */
    @Column(name = "date_decision")
    private LocalDateTime dateDecision;

    @OneToMany(mappedBy = "sinistre")
    private Set<PieceJustificative> pieces = new HashSet<>();

    @OneToMany(mappedBy = "sinistre")
    private Set<CommentaireSinistre> commentaires = new HashSet<>();

    @OneToMany(mappedBy = "sinistre")
    private Set<HistoriqueStatutSinistre> historique = new HashSet<>();

    public Sinistre() {
    }

    @PrePersist
    void avantInsertion() {
        if (dateDeclaration == null) {
            dateDeclaration = LocalDateTime.now();
        }
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public Contrat getContrat() {
        return contrat;
    }

    public void setContrat(Contrat contrat) {
        this.contrat = contrat;
    }

    public Garantie getGarantie() {
        return garantie;
    }

    public void setGarantie(Garantie garantie) {
        this.garantie = garantie;
    }

    public Utilisateur getAgentTraitant() {
        return agentTraitant;
    }

    public void setAgentTraitant(Utilisateur agentTraitant) {
        this.agentTraitant = agentTraitant;
    }

    public TypeSinistre getTypeSinistre() {
        return typeSinistre;
    }

    public void setTypeSinistre(TypeSinistre typeSinistre) {
        this.typeSinistre = typeSinistre;
    }

    public LocalDate getDateSurvenance() {
        return dateSurvenance;
    }

    public void setDateSurvenance(LocalDate dateSurvenance) {
        this.dateSurvenance = dateSurvenance;
    }

    public LocalDateTime getDateDeclaration() {
        return dateDeclaration;
    }

    public void setDateDeclaration(LocalDateTime dateDeclaration) {
        this.dateDeclaration = dateDeclaration;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getMontantEstime() {
        return montantEstime;
    }

    public void setMontantEstime(BigDecimal montantEstime) {
        this.montantEstime = montantEstime;
    }

    public StatutSinistre getStatut() {
        return statut;
    }

    public void setStatut(StatutSinistre statut) {
        this.statut = statut;
    }

    public BigDecimal getMontantIndemnisation() {
        return montantIndemnisation;
    }

    public void setMontantIndemnisation(BigDecimal montantIndemnisation) {
        this.montantIndemnisation = montantIndemnisation;
    }

    public String getMotifRefus() {
        return motifRefus;
    }

    public void setMotifRefus(String motifRefus) {
        this.motifRefus = motifRefus;
    }

    public LocalDateTime getDateDecision() {
        return dateDecision;
    }

    public void setDateDecision(LocalDateTime dateDecision) {
        this.dateDecision = dateDecision;
    }

    public Set<PieceJustificative> getPieces() {
        return pieces;
    }

    public void setPieces(Set<PieceJustificative> pieces) {
        this.pieces = pieces;
    }

    public Set<CommentaireSinistre> getCommentaires() {
        return commentaires;
    }

    public void setCommentaires(Set<CommentaireSinistre> commentaires) {
        this.commentaires = commentaires;
    }

    public Set<HistoriqueStatutSinistre> getHistorique() {
        return historique;
    }

    public void setHistorique(Set<HistoriqueStatutSinistre> historique) {
        this.historique = historique;
    }
}
