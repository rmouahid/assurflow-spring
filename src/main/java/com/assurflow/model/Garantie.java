package com.assurflow.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Garantie du catalogue (vol, incendie, responsabilité civile…), avec son
 * plafond d'indemnisation, sa franchise et son tarif annuel.
 */
@Entity
@Table(name = "garantie")
public class Garantie extends BaseEntity {

    @Column(name = "code", nullable = false, unique = true, length = 30)
    private String code;

    @Column(name = "nom", nullable = false, length = 100)
    private String nom;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "plafond", nullable = false, precision = 12, scale = 2)
    private BigDecimal plafond;

    @Column(name = "franchise", nullable = false, precision = 12, scale = 2)
    private BigDecimal franchise = BigDecimal.ZERO;

    @Column(name = "tarif_annuel", nullable = false, precision = 12, scale = 2)
    private BigDecimal tarifAnnuel;

    @Column(name = "actif", nullable = false)
    private boolean actif = true;

    public Garantie() {
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPlafond() {
        return plafond;
    }

    public void setPlafond(BigDecimal plafond) {
        this.plafond = plafond;
    }

    public BigDecimal getFranchise() {
        return franchise;
    }

    public void setFranchise(BigDecimal franchise) {
        this.franchise = franchise;
    }

    public BigDecimal getTarifAnnuel() {
        return tarifAnnuel;
    }

    public void setTarifAnnuel(BigDecimal tarifAnnuel) {
        this.tarifAnnuel = tarifAnnuel;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }
}
