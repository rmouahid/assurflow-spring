package com.assurflow.repository;

import com.assurflow.model.HistoriqueStatutSinistre;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoriqueStatutSinistreRepository extends JpaRepository<HistoriqueStatutSinistre, Long> {

    @EntityGraph(attributePaths = "auteur")
    List<HistoriqueStatutSinistre> findBySinistreIdOrderByDateChangementAscIdAsc(Long id);
}
