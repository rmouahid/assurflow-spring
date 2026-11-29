package com.assurflow.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client HTTP d'une API « Chat Completions » au format OpenAI, en {@link HttpClient} + Jackson.
 *
 * <p>Ce format est celui de la plupart des offres gratuites ou à crédits étudiants (Groq par
 * défaut, Mistral, Google Gemini, OpenRouter, ou un Ollama local) : changer de fournisseur ne
 * demande que {@code AI_BASE_URL}, {@code AI_API_KEY} et {@code AI_MODEL}, sans code.
 *
 * <p>La clé n'est envoyée que dans l'en-tête {@code Authorization} et n'apparaît dans aucun
 * journal ni message d'erreur.
 */
public class ChatCompletionsClient implements LlmClient {

    private static final Logger LOG = LoggerFactory.getLogger(ChatCompletionsClient.class);

    /** Délai maximal d'une réponse du fournisseur. */
    static final Duration DELAI = Duration.ofSeconds(30);

    static final String INJOIGNABLE = "L'assistant est injoignable pour le moment. Réessayez dans quelques minutes.";
    static final String DELAI_DEPASSE = "L'assistant met trop de temps à répondre. Réessayez dans quelques minutes.";
    static final String CLE_REFUSEE = "L'assistant est mal configuré (clé refusée par le fournisseur).";
    static final String TROP_DE_DEMANDES = "L'assistant reçoit trop de demandes. Réessayez dans une minute.";
    static final String REPONSE_ILLISIBLE = "L'assistant a renvoyé une réponse illisible. Réessayez.";

    private static final ObjectMapper JSON = new ObjectMapper();

    private final URI url;
    private final String cle;
    private final String modele;
    private final HttpClient http;

    /**
     * @param urlDeBase adresse de l'API sans {@code /chat/completions},
     *                  par exemple {@code https://api.groq.com/openai/v1}
     */
    public ChatCompletionsClient(String urlDeBase, String cle, String modele) {
        this(urlDeBase, cle, modele, HttpClient.newBuilder().connectTimeout(DELAI).build());
    }

    ChatCompletionsClient(String urlDeBase, String cle, String modele, HttpClient http) {
        String base = urlDeBase.endsWith("/") ? urlDeBase.substring(0, urlDeBase.length() - 1) : urlDeBase;
        this.url = URI.create(base + "/chat/completions");
        this.cle = cle;
        this.modele = modele;
        this.http = http;
    }

    @Override
    public LlmReponse envoyer(String consigneSysteme, List<LlmMessage> messages, List<OutilDefinition> outils) {
        String corps = corpsRequete(modele, consigneSysteme, messages, outils);
        HttpRequest requete = HttpRequest.newBuilder(url)
                .timeout(DELAI)
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + cle)
                .POST(HttpRequest.BodyPublishers.ofString(corps, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> reponse;
        try {
            reponse = http.send(requete, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            LOG.warn("Assistant : pas de réponse de {} en {} s", url.getHost(), DELAI.toSeconds());
            throw new LlmIndisponibleException(DELAI_DEPASSE, e);
        } catch (IOException e) {
            LOG.warn("Assistant : {} injoignable ({})", url.getHost(), e.getClass().getSimpleName());
            throw new LlmIndisponibleException(INJOIGNABLE, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmIndisponibleException(INJOIGNABLE, e);
        }
        verifierStatut(reponse.statusCode(), url.getHost());
        return lireReponse(reponse.body());
    }

    /** Transforme un statut HTTP d'erreur en {@link LlmIndisponibleException} au message lisible. */
    static void verifierStatut(int statut, String hote) {
        if (statut >= 200 && statut < 300) {
            return;
        }
        // seuls l'hôte et le statut sont journalisés : jamais la clé ni le contenu de la conversation
        LOG.warn("Assistant : {} a répondu HTTP {}", hote, statut);
        if (statut == 401 || statut == 403) {
            throw new LlmIndisponibleException(CLE_REFUSEE);
        }
        if (statut == 429) {
            throw new LlmIndisponibleException(TROP_DE_DEMANDES);
        }
        throw new LlmIndisponibleException(INJOIGNABLE);
    }

    /** Corps JSON de la requête : modèle, consigne en message {@code system}, conversation, outils. */
    static String corpsRequete(String modele, String consigneSysteme, List<LlmMessage> messages,
                               List<OutilDefinition> outils) {
        ObjectNode corps = JSON.createObjectNode();
        corps.put("model", modele);
        ArrayNode liste = corps.putArray("messages");
        if (consigneSysteme != null && !consigneSysteme.isBlank()) {
            liste.addObject().put("role", "system").put("content", consigneSysteme);
        }
        for (LlmMessage m : messages) {
            liste.add(message(m));
        }
        if (outils != null && !outils.isEmpty()) {
            ArrayNode tools = corps.putArray("tools");
            for (OutilDefinition o : outils) {
                ObjectNode fonction = tools.addObject().put("type", "function").putObject("function");
                fonction.put("name", o.nom());
                fonction.put("description", o.description());
                fonction.set("parameters", lireJson(o.schemaJson(), "schéma de l'outil " + o.nom()));
            }
        }
        return corps.toString();
    }

    private static ObjectNode message(LlmMessage m) {
        ObjectNode noeud = JSON.createObjectNode();
        switch (m.role()) {
            case UTILISATEUR -> noeud.put("role", "user").put("content", m.contenu());
            case OUTIL -> noeud.put("role", "tool").put("tool_call_id", m.idAppel()).put("content", m.contenu());
            case ASSISTANT -> {
                noeud.put("role", "assistant");
                if (m.contenu() == null) {
                    noeud.putNull("content");
                } else {
                    noeud.put("content", m.contenu());
                }
                if (!m.appelsOutil().isEmpty()) {
                    ArrayNode appels = noeud.putArray("tool_calls");
                    for (AppelOutil a : m.appelsOutil()) {
                        ObjectNode appel = appels.addObject().put("id", a.id()).put("type", "function");
                        appel.putObject("function").put("name", a.nom()).put("arguments", a.argumentsJson());
                    }
                }
            }
        }
        return noeud;
    }

    /** Lit {@code choices[0].message} : son texte et ses appels d'outils. */
    static LlmReponse lireReponse(String corps) {
        JsonNode message = lireJsonReponse(corps).path("choices").path(0).path("message");
        if (message.isMissingNode()) {
            throw new LlmIndisponibleException(REPONSE_ILLISIBLE);
        }
        JsonNode contenu = message.path("content");
        String texte = contenu.isTextual() && !contenu.asText().isBlank() ? contenu.asText() : null;
        List<AppelOutil> appels = new ArrayList<>();
        for (JsonNode appel : message.path("tool_calls")) {
            JsonNode fonction = appel.path("function");
            JsonNode arguments = fonction.path("arguments");
            // certains fournisseurs renvoient les arguments en objet plutôt qu'en chaîne JSON
            String argumentsJson = arguments.isTextual() ? arguments.asText()
                    : arguments.isMissingNode() || arguments.isNull() ? "{}" : arguments.toString();
            appels.add(new AppelOutil(appel.path("id").asText(), fonction.path("name").asText(), argumentsJson));
        }
        if (texte == null && appels.isEmpty()) {
            throw new LlmIndisponibleException(REPONSE_ILLISIBLE);
        }
        return new LlmReponse(texte, appels);
    }

    private static JsonNode lireJsonReponse(String corps) {
        try {
            return JSON.readTree(corps == null ? "" : corps);
        } catch (JsonProcessingException e) {
            throw new LlmIndisponibleException(REPONSE_ILLISIBLE, e);
        }
    }

    private static JsonNode lireJson(String json, String quoi) {
        try {
            return JSON.readTree(json);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON invalide pour le " + quoi, e);
        }
    }
}
