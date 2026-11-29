package com.assurflow.repository;

import com.assurflow.model.PieceJustificative;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PieceJustificativeRepository extends JpaRepository<PieceJustificative, Long> {

    long countBySinistreId(Long sinistreId);
}
