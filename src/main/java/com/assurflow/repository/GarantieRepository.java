package com.assurflow.repository;

import com.assurflow.model.Garantie;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GarantieRepository extends JpaRepository<Garantie, Long> {

    List<Garantie> findByActifTrueOrderByNom();

    Optional<Garantie> findByCode(String code);

    /** Vrai si au moins un contrat porte cette garantie. */
    @Query("select count(c) > 0 from Contrat c join c.garanties g where g.id = :garantieId")
    boolean isUtilisee(@Param("garantieId") Long garantieId);

    /** Retire la garantie des types d'assurance qui la proposent, avant sa suppression. */
    @Modifying
    @Query(value = "DELETE FROM type_assurance_garantie WHERE garantie_id = :garantieId", nativeQuery = true)
    void retirerDesTypes(@Param("garantieId") Long garantieId);

    boolean existsByCode(String code);
}
