package com.assurflow.repository;

import com.assurflow.model.Paiement;
import jakarta.persistence.LockModeType;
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

public interface PaiementRepository extends JpaRepository<Paiement, Long>, JpaSpecificationExecutor<Paiement> {

    List<Paiement> findByContratIdOrderByDateEcheance(Long contratId);

    List<Paiement> findByContratClientIdOrderByDateEcheance(Long clientId);

    /** Recherche paginée de l'agent : contrat, client et utilisateur du client chargés pour la liste. */
    @Override
    @EntityGraph(attributePaths = {"contrat", "contrat.client", "contrat.client.utilisateur"})
    Page<Paiement> findAll(Specification<Paiement> filtre, Pageable page);

    /** Échéances de tous les contrats du client, par date d'échéance, avec leur contrat chargé. */
    @Query("""
            select p from Paiement p
            join fetch p.contrat c
            where c.client.id = :clientId
            order by p.dateEcheance, p.id""")
    List<Paiement> findDuClient(@Param("clientId") Long clientId);

    /** Échéance verrouillée ({@code SELECT … FOR UPDATE}) avec son contrat, avant d'enregistrer son règlement. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Paiement p join fetch p.contrat where p.id = :id")
    Optional<Paiement> findPourEnregistrement(@Param("id") Long id);
}
