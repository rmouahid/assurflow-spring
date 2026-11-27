package com.assurflow.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Contrat d'assurance d'un client : un type, des garanties choisies, une prime
 * et une fréquence de paiement. Un contrat renouvelé pointe vers son contrat
 * d'origine ; un contrat n'est renouvelé qu'une fois.
 *
 * <p>Les règles de transition de statut et le calcul de la prime sont dans
 * {@code ContratService}, pas ici.
 */
@Entity
@Table(name = "contrat")
public class Contrat extends BaseEntity {

    /** Format {@code CTR-2026-000001}, attribué par {@code ContratDao.nextNumero()}. */
    @Column(name = "numero", nullable = false, unique = true, length = 20)
    private String numero;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "type_assurance_id", nullable = false)
    private TypeAssurance typeAssurance;

    /** Agent qui suit le contrat ; vide tant qu'aucun agent ne l'a pris en charge. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id")
    private Utilisateur agent;

    /** Contrat renouvelé par celui-ci ; vide pour une première souscription. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contrat_origine_id", unique = true)
    private Contrat contratOrigine;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    /** Prime annuelle. */
    @Column(name = "prime", nullable = false, precision = 12, scale = 2)
    private BigDecimal prime;

    @Enumerated(EnumType.STRING)
    @Column(name = "frequence_paiement", nullable = false, length = 15)
    private FrequencePaiement frequencePaiement;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 15)
    private StatutContrat statut;

    /** Raison du dernier changement de statut (suspension, résiliation…). */
    @Column(name = "motif_statut", length = 500)
    private String motifStatut;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @ManyToMany
    @JoinTable(name = "contrat_garantie",
            joinColumns = @JoinColumn(name = "contrat_id"),
            inverseJoinColumns = @JoinColumn(name = "garantie_id"))
    private Set<Garantie> garanties = new HashSet<>();

    public Contrat() {
    }

    @PrePersist
    void avantInsertion() {
        if (dateCreation == null) {
            dateCreation = LocalDateTime.now();
        }
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public Client getClient() {
        return client;
    }

    public void setClient(Client client) {
        this.client = client;
    }

    public TypeAssurance getTypeAssurance() {
        return typeAssurance;
    }

    public void setTypeAssurance(TypeAssurance typeAssurance) {
        this.typeAssurance = typeAssurance;
    }

    public Utilisateur getAgent() {
        return agent;
    }

    public void setAgent(Utilisateur agent) {
        this.agent = agent;
    }

    public Contrat getContratOrigine() {
        return contratOrigine;
    }

    public void setContratOrigine(Contrat contratOrigine) {
        this.contratOrigine = contratOrigine;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDate dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDate dateFin) {
        this.dateFin = dateFin;
    }

    public BigDecimal getPrime() {
        return prime;
    }

    public void setPrime(BigDecimal prime) {
        this.prime = prime;
    }

    public FrequencePaiement getFrequencePaiement() {
        return frequencePaiement;
    }

    public void setFrequencePaiement(FrequencePaiement frequencePaiement) {
        this.frequencePaiement = frequencePaiement;
    }

    public StatutContrat getStatut() {
        return statut;
    }

    public void setStatut(StatutContrat statut) {
        this.statut = statut;
    }

    public String getMotifStatut() {
        return motifStatut;
    }

    public void setMotifStatut(String motifStatut) {
        this.motifStatut = motifStatut;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public Set<Garantie> getGaranties() {
        return garanties;
    }

    public void setGaranties(Set<Garantie> garanties) {
        this.garanties = garanties;
    }
}
