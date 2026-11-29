package com.assurflow.repository;

import com.assurflow.model.Sinistre;
import com.assurflow.model.StatutSinistre;
import com.assurflow.model.TypeSinistre;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SinistreRepository extends JpaRepository<Sinistre, Long> {

    String FILTRES_RECHERCHE = """
            from Sinistre s
            join s.contrat c
            join c.client cl
            join cl.utilisateur u
            where (:texte is null or lower(s.numero) like :texte or lower(c.numero) like :texte
                or lower(concat(u.prenom, ' ', u.nom)) like :texte
                or lower(concat(u.nom, ' ', u.prenom)) like :texte)
              and (:statut is null or s.statut = :statut)
              and (:type is null or s.typeSinistre = :type)
              and (:agentId is null or s.agentTraitant.id = :agentId)
            """;

    @EntityGraph(attributePaths = {"contrat.client.utilisateur", "agentTraitant"})
    @Query(value = "select s " + FILTRES_RECHERCHE + """
            order by case when s.statut = com.assurflow.model.StatutSinistre.DECLARE then 0 else 1 end,
                     s.dateDeclaration desc, s.id desc
            """, countQuery = "select count(s) " + FILTRES_RECHERCHE)
    Page<Sinistre> rechercher(@Param("texte") String texte, @Param("statut") StatutSinistre statut,
                             @Param("type") TypeSinistre type, @Param("agentId") Long agentId,
                             Pageable page);

    @EntityGraph(attributePaths = "contrat")
    List<Sinistre> findByContratClientIdOrderByDateDeclarationDescIdDesc(Long clientId);

    Optional<Sinistre> findByNumero(String numero);

    /** Sinistres d'un contrat, du plus récent au plus ancien, avec leur garantie et leurs pièces chargées. */
    @EntityGraph(attributePaths = {"garantie", "pieces"})
    List<Sinistre> findByContratIdOrderByDateDeclarationDesc(Long contratId);

    /** Fiche d'un sinistre : contrat, client, agent traitant, garantie et pièces justificatives chargés. */
    @Query("""
            select distinct s from Sinistre s
            join fetch s.contrat c
            join fetch c.client cl
            join fetch cl.utilisateur
            left join fetch s.agentTraitant
            join fetch s.garantie
            left join fetch s.pieces
            where s.id = :id""")
    Optional<Sinistre> findDetail(@Param("id") Long id);

    /** Sinistre verrouillé en écriture ({@code SELECT … FOR UPDATE}) avant de le faire évoluer. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sinistre s where s.id = :id")
    Optional<Sinistre> findPourModification(@Param("id") Long id);
}
