package com.assurflow.service.dto;

import com.assurflow.model.StatutContrat;
import java.time.LocalDate;

/**
 * Critères de recherche des contrats ; un critère {@code null} est ignoré.
 *
 * @param texte   cherché dans le numéro du contrat, le numéro client, le nom et le prénom du client
 * @param typeId  type d'assurance
 * @param statut  statut du contrat
 * @param debutDu date de début au plus tôt (incluse)
 * @param debutAu date de début au plus tard (incluse)
 */
public record ContratFiltre(String texte, Long typeId, StatutContrat statut, LocalDate debutDu, LocalDate debutAu) {
}
