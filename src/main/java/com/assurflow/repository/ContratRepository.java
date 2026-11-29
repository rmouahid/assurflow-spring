package com.assurflow.repository;

import com.assurflow.model.Contrat;
import com.assurflow.model.StatutContrat;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContratRepository extends JpaRepository<Contrat, Long>, JpaSpecificationExecutor<Contrat> {

    /** Recherche paginée : client, utilisateur du client et type chargés pour la liste. */
    @Override
    @EntityGraph(attributePaths = {"client", "client.utilisateur", "typeAssurance"})
    Page<Contrat> findAll(Specification<Contrat> filtre, Pageable page);

    @EntityGraph(attributePaths = "typeAssurance")
    List<Contrat> findByClientIdOrderByDateCreationDescIdDesc(Long clientId);

    /** Fiche vue par l'agent : comme {@link #findDetail}, plus l'agent et le contrat d'origine. */
    @Query("""
            select distinct c from Contrat c
            join fetch c.client cl
            join fetch cl.utilisateur
            join fetch c.typeAssurance
            left join fetch c.garanties
            left join fetch c.agent
            left join fetch c.contratOrigine
            where c.id = :id""")
    Optional<Contrat> findFiche(@Param("id") Long id);

    Optional<Contrat> findByContratOrigineId(Long contratId);

    Optional<Contrat> findByNumero(String numero);

    @EntityGraph(attributePaths = "garanties")
    Optional<Contrat> findByNumeroAndClientId(String numero, Long clientId);

    /** Fiche d'un contrat : client, utilisateur du client, type et garanties chargés. */
    @Query("""
            select distinct c from Contrat c
            join fetch c.client cl
            join fetch cl.utilisateur
            join fetch c.typeAssurance
            left join fetch c.garanties
            where c.id = :id""")
    Optional<Contrat> findDetail(@Param("id") Long id);

    /** Nombre de contrats par type d'assurance, quel que soit leur statut : lignes {@code [typeId, nombre]}. */
    @Query("select c.typeAssurance.id, count(c) from Contrat c group by c.typeAssurance.id")
    List<Object[]> compterParType();

    /** Contrat verrouillé en écriture ({@code SELECT … FOR UPDATE}) avant de le faire évoluer. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Contrat c where c.id = :id")
    Optional<Contrat> findPourModification(@Param("id") Long id);

    /** Contrats de l'un des statuts dont la date de fin est strictement avant {@code date}, verrouillés. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Contrat> findByStatutInAndDateFinBefore(Collection<StatutContrat> statuts, LocalDate date);

    /** Vrai si le contrat a déjà été renouvelé. */
    boolean existsByContratOrigineId(Long contratId);
}
