package com.assurflow.repository;

import com.assurflow.model.PieceRequise;
import com.assurflow.model.TypeSinistre;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PieceRequiseRepository extends JpaRepository<PieceRequise, Long> {

    List<PieceRequise> findByTypeSinistre(TypeSinistre type);
}
