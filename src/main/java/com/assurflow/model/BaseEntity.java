package com.assurflow.model;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.util.Objects;
import org.hibernate.Hibernate;

/**
 * Base de toutes les entités : un identifiant généré par la base.
 *
 * <p><b>Conventions de mapping</b>, à respecter dans toutes les entités :
 * <ul>
 *   <li>pas de Lombok : getters et setters écrits ;</li>
 *   <li>un constructeur sans argument (exigé par JPA) ;</li>
 *   <li>enums en {@code @Enumerated(EnumType.STRING)}, jamais en ordinal ;</li>
 *   <li>{@code @ManyToOne(fetch = FetchType.LAZY)} partout ;</li>
 *   <li>collections en {@code Set} ;</li>
 *   <li>noms de colonnes en {@code snake_case} via {@code @Column(name = …)}.</li>
 * </ul>
 *
 * <p>Deux entités sont égales si elles ont le même identifiant ; deux entités
 * sans identifiant (pas encore enregistrées) ne sont jamais égales, sauf s'il
 * s'agit du même objet.
 */
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    @Override
    public boolean equals(Object autre) {
        if (this == autre) {
            return true;
        }
        if (autre == null || Hibernate.getClass(this) != Hibernate.getClass(autre)) {
            return false;
        }
        // getId() et non le champ : sur un proxy Hibernate, le champ n'est pas chargé.
        Long idAutre = ((BaseEntity) autre).getId();
        return getId() != null && Objects.equals(getId(), idAutre);
    }

    @Override
    public int hashCode() {
        // Constant par classe : ne change pas quand l'entité reçoit son id au persist.
        return Hibernate.getClass(this).hashCode();
    }
}
