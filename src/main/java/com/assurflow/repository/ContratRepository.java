package com.assurflow.repository;

import com.assurflow.model.Contrat;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContratRepository extends JpaRepository<Contrat, Long> {

    List<Contrat> findByClientIdOrderByDateCreationDesc(Long clientId);

    Optional<Contrat> findByNumero(String numero);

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
}
