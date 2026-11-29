package com.assurflow.repository;

import com.assurflow.model.Paiement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaiementRepository extends JpaRepository<Paiement, Long> {

    List<Paiement> findByContratIdOrderByDateEcheance(Long contratId);

    List<Paiement> findByContratClientIdOrderByDateEcheance(Long clientId);
}
