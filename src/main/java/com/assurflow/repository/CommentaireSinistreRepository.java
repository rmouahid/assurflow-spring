package com.assurflow.repository;

import com.assurflow.model.CommentaireSinistre;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentaireSinistreRepository extends JpaRepository<CommentaireSinistre, Long> {

    List<CommentaireSinistre> findBySinistreIdOrderByDateCreation(Long id);

    @EntityGraph(attributePaths = "auteur")
    List<CommentaireSinistre> findBySinistreIdAndVisibleClientTrueOrderByDateCreation(Long id);
}
