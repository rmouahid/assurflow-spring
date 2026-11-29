package com.assurflow.repository;

import com.assurflow.model.Client;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ClientRepository extends JpaRepository<Client, Long>, JpaSpecificationExecutor<Client> {

    /** Recherche paginée, avec l'utilisateur chargé pour la liste. */
    @Override
    @EntityGraph(attributePaths = "utilisateur")
    Page<Client> findAll(Specification<Client> filtre, Pageable page);

    Optional<Client> findByUtilisateurId(Long id);

    Optional<Client> findByNumeroClient(String numero);

    /** Client avec son utilisateur chargé (e-mail, nom, prénom), pour les vues. */
    @EntityGraph(attributePaths = "utilisateur")
    Optional<Client> findWithUtilisateurById(Long id);
}
