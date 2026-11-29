package com.assurflow.ai;

import java.util.List;

/**
 * Accès à un modèle de langage (document de conception, section 8). Changer de fournisseur
 * revient à écrire une nouvelle implémentation ; la configuration Spring
 * choisit celle à utiliser.
 */
public interface LlmClient {

    /**
     * Envoie la conversation au modèle et renvoie sa réponse.
     *
     * @param consigneSysteme rôle et règles de l'assistant
     * @param messages        conversation, du plus ancien au plus récent
     * @param outils          outils que le modèle peut appeler (liste vide : aucun)
     * @throws LlmIndisponibleException si le modèle ne peut pas répondre
     */
    LlmReponse envoyer(String consigneSysteme, List<LlmMessage> messages, List<OutilDefinition> outils);
}
