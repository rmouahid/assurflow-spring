package com.assurflow.repository;

import com.assurflow.model.Client;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByUtilisateurId(Long id);

    Optional<Client> findByNumeroClient(String numero);

    /** Client avec son utilisateur chargé (e-mail, nom, prénom), pour les vues. */
    @EntityGraph(attributePaths = "utilisateur")
    Optional<Client> findWithUtilisateurById(Long id);
}
