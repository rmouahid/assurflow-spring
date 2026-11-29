package com.assurflow.repository;

import com.assurflow.model.TypeAssurance;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TypeAssuranceRepository extends JpaRepository<TypeAssurance, Long> {

    List<TypeAssurance> findByActifTrueOrderByNom();

    Optional<TypeAssurance> findByCode(String code);

    /** Type d'assurance avec ses garanties disponibles chargées en une requête. */
    @Query("select distinct t from TypeAssurance t left join fetch t.garantiesDisponibles where t.id = :id")
    Optional<TypeAssurance> findAvecGaranties(@Param("id") Long id);

    /** Tous les types, triés par nom, avec leurs garanties disponibles chargées. */
    @Query("select distinct t from TypeAssurance t left join fetch t.garantiesDisponibles order by t.nom")
    List<TypeAssurance> findAllAvecGaranties();

    boolean existsByCode(String code);
}
