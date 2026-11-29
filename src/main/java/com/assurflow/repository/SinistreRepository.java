package com.assurflow.repository;

import com.assurflow.model.Sinistre;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SinistreRepository extends JpaRepository<Sinistre, Long> {

    @EntityGraph(attributePaths = "contrat")
    List<Sinistre> findByContratClientIdOrderByDateDeclarationDesc(Long clientId);

    Optional<Sinistre> findByNumero(String numero);

    /** Sinistres d'un contrat, du plus récent au plus ancien, avec leur garantie et leurs pièces chargées. */
    @EntityGraph(attributePaths = {"garantie", "pieces"})
    List<Sinistre> findByContratIdOrderByDateDeclarationDesc(Long contratId);

    /** Fiche d'un sinistre : contrat, garantie et pièces justificatives chargés. */
    @Query("""
            select distinct s from Sinistre s
            join fetch s.contrat
            join fetch s.garantie
            left join fetch s.pieces
            where s.id = :id""")
    Optional<Sinistre> findDetail(@Param("id") Long id);

    /** Sinistre verrouillé en écriture ({@code SELECT … FOR UPDATE}) avant de le faire évoluer. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sinistre s where s.id = :id")
    Optional<Sinistre> findPourModification(@Param("id") Long id);
}
