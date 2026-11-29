package com.assurflow.repository;

import com.assurflow.model.Client;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByUtilisateurId(Long id);

    Optional<Client> findByNumeroClient(String numero);
}
