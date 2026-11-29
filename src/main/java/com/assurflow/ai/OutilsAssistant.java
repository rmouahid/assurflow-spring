package com.assurflow.ai;

import com.assurflow.model.Contrat;
import com.assurflow.model.Garantie;
import com.assurflow.model.Sinistre;
import com.assurflow.model.StatutContrat;
import com.assurflow.model.TypeAssurance;
import com.assurflow.model.TypeSinistre;
import com.assurflow.service.CatalogueService;
import com.assurflow.service.ContratService;
import com.assurflow.service.SinistreService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/** Outils de consultation liés au client de la session. */
@Component
public class OutilsAssistant {

    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY);
    private static final List<OutilDefinition> DEFINITIONS = Arrays.stream(Outil.values())
            .map(outil -> outil.definition)
            .toList();
    private static final Map<String, Outil> OUTILS = Arrays.stream(Outil.values())
            .collect(Collectors.toUnmodifiableMap(outil -> outil.definition.nom(), Function.identity()));

    private final ContratService contrats;
    private final SinistreService sinistres;
    private final CatalogueService catalogue;

    public OutilsAssistant(ContratService contrats, SinistreService sinistres, CatalogueService catalogue) {
        this.contrats = contrats;
        this.sinistres = sinistres;
        this.catalogue = catalogue;
    }

    public List<OutilDefinition> definitions() {
        return DEFINITIONS;
    }

    public String executer(Long clientId, AppelOutil appel) {
        return executerJson(Objects.requireNonNull(clientId), appel).toString();
    }

    private JsonNode executerJson(Long clientId, AppelOutil appel) {
        if (appel == null || appel.nom() == null) {
            return erreur("outil inconnu");
        }
        Outil outil = OUTILS.get(appel.nom());
        if (outil == null) {
            return erreur("outil inconnu");
        }
        if (appel.argumentsJson() == null) {
            return erreur("arguments invalides");
        }

        JsonNode arguments;
        try {
            arguments = JSON.readTree(appel.argumentsJson());
        } catch (JsonProcessingException e) {
            return erreur("arguments invalides");
        }
        if (arguments == null || !arguments.isObject()) {
            return erreur("arguments invalides");
        }

        JsonNode valeur = outil.argument == null ? null : arguments.get(outil.argument);
        if (arguments.size() > (valeur == null ? 0 : 1)) {
            return erreur("argument inconnu");
        }
        String texte = null;
        if (valeur != null) {
            if (!valeur.isTextual()) {
                return erreur("argument invalide : " + outil.argument);
            }
            texte = valeur.textValue().strip();
            if (texte.isEmpty() || (!outil.valeurs.isEmpty() && !outil.valeurs.contains(texte))) {
                return erreur("argument invalide : " + outil.argument);
            }
        } else if (outil.obligatoire) {
            return erreur("argument manquant : " + outil.argument);
        }

        return switch (outil) {
            case MES_CONTRATS -> mesContrats(clientId, texte);
            case GARANTIES_DU_CONTRAT -> garantiesDuContrat(clientId, texte);
            case CATALOGUE_GARANTIES -> catalogue();
            case MES_SINISTRES -> mesSinistres(clientId);
            case STATUT_SINISTRE -> statutSinistre(clientId, texte);
            case PIECES_REQUISES -> piecesRequises(TypeSinistre.valueOf(texte));
        };
    }

    private ArrayNode mesContrats(Long clientId, String statut) {
        ArrayNode resultat = JSON.createArrayNode();
        for (Contrat contrat : contrats.contratsDuClient(clientId)) {
            if (statut == null || contrat.getStatut().name().equals(statut)) {
                resultat.addObject()
                        .put("numero", contrat.getNumero())
                        .put("typeAssurance", contrat.getTypeAssurance().getNom())
                        .put("statut", contrat.getStatut().name())
                        .put("dateDebut", contrat.getDateDebut().toString())
                        .put("dateFin", contrat.getDateFin().toString());
            }
        }
        return resultat;
    }

    private ObjectNode garantiesDuContrat(Long clientId, String numero) {
        return contrats.trouverParNumeroPourClient(numero, clientId)
                .map(contrat -> {
                    ObjectNode resultat = JSON.createObjectNode().put("numero", contrat.getNumero());
                    resultat.set("garanties", garanties(contrat.getGaranties().stream()
                            .sorted(Comparator.comparing(Garantie::getNom).thenComparing(Garantie::getCode))));
                    return resultat;
                })
                .orElseGet(() -> erreur("introuvable"));
    }

    /**
     * Garanties actives, chacune avec les types d'assurance actifs qui la proposent : le modèle
     * peut ainsi répondre à « quelles garanties pour l'assurance auto ? » sans contrat du client.
     */
    private ArrayNode catalogue() {
        List<TypeAssurance> types = catalogue.tousLesTypes().stream()
                .filter(TypeAssurance::isActif)
                .toList();
        ArrayNode resultat = garanties(catalogue.garantiesProposees().stream());
        resultat.forEach(noeud -> {
            ArrayNode proposeePar = ((ObjectNode) noeud).putArray("typesAssurance");
            String code = noeud.get("code").asText();
            types.stream()
                    .filter(type -> type.getGarantiesDisponibles().stream()
                            .anyMatch(garantie -> code.equals(garantie.getCode())))
                    .forEach(type -> proposeePar.add(type.getNom()));
        });
        return resultat;
    }

    private static ArrayNode garanties(Stream<Garantie> garanties) {
        ArrayNode resultat = JSON.createArrayNode();
        garanties.forEach(garantie -> resultat.addObject()
                .put("code", garantie.getCode())
                .put("nom", garantie.getNom())
                .put("description", garantie.getDescription())
                .put("plafond", garantie.getPlafond())
                .put("franchise", garantie.getFranchise())
                .put("tarifAnnuel", garantie.getTarifAnnuel()));
        return resultat;
    }

    private ArrayNode mesSinistres(Long clientId) {
        ArrayNode resultat = JSON.createArrayNode();
        sinistres.sinistresDuClient(clientId).forEach(sinistre -> resultat.add(ligneSinistre(sinistre)));
        return resultat;
    }

    private ObjectNode statutSinistre(Long clientId, String numero) {
        // Le service renvoie les sinistres du plus récemment déclaré au plus ancien.
        return sinistres.sinistresDuClient(clientId).stream()
                .filter(sinistre -> numero == null || numero.equals(sinistre.getNumero()))
                .findFirst()
                .map(OutilsAssistant::ligneSinistre)
                .orElseGet(() -> erreur("introuvable"));
    }

    private static ObjectNode ligneSinistre(Sinistre sinistre) {
        return JSON.createObjectNode()
                .put("numero", sinistre.getNumero())
                .put("contrat", sinistre.getContrat().getNumero())
                .put("typeSinistre", sinistre.getTypeSinistre().name())
                .put("statut", sinistre.getStatut().name())
                .put("dateDeclaration", sinistre.getDateDeclaration().toString())
                .put("dateSurvenance", sinistre.getDateSurvenance().toString())
                .put("montantIndemnisation", sinistre.getMontantIndemnisation());
    }

    private ArrayNode piecesRequises(TypeSinistre type) {
        ArrayNode resultat = JSON.createArrayNode();
        sinistres.piecesRequises(type).forEach(piece -> resultat.add(piece.getLibelle()));
        return resultat;
    }

    private static ObjectNode erreur(String message) {
        return JSON.createObjectNode().put("erreur", message);
    }

    /** Déclare les mêmes arguments pour le schéma du modèle et la validation serveur. */
    private enum Outil {
        MES_CONTRATS("mes_contrats", "Liste les contrats du client connecté, éventuellement filtrés par statut.",
                "statut", false, StatutContrat.values()),
        GARANTIES_DU_CONTRAT("garanties_du_contrat", "Liste les garanties souscrites pour un contrat du client.",
                "numero", true),
        CATALOGUE_GARANTIES("catalogue_garanties",
                "Liste les garanties actives, ce qu'elles couvrent et les types d'assurance qui les proposent.",
                null, false),
        MES_SINISTRES("mes_sinistres", "Liste les sinistres du client connecté, du plus récent au plus ancien.",
                null, false),
        STATUT_SINISTRE("statut_sinistre", "Donne l'état d'un sinistre du client, le dernier si le numéro est omis.",
                "numero", false),
        PIECES_REQUISES("pieces_requises", "Liste les documents à fournir pour un type de sinistre.",
                "typeSinistre", true, TypeSinistre.values());

        private final String argument;
        private final boolean obligatoire;
        private final List<String> valeurs;
        private final OutilDefinition definition;

        Outil(String nom, String description, String argument, boolean obligatoire, Enum<?>... valeurs) {
            this.argument = argument;
            this.obligatoire = obligatoire;
            this.valeurs = Arrays.stream(valeurs).map(Enum::name).toList();

            ObjectNode schema = JSON.createObjectNode().put("type", "object").put("additionalProperties", false);
            ObjectNode proprietes = schema.putObject("properties");
            ArrayNode requis = schema.putArray("required");
            if (argument != null) {
                ObjectNode propriete = proprietes.putObject(argument).put("type", "string");
                if (!this.valeurs.isEmpty()) {
                    ArrayNode valeursAutorisees = propriete.putArray("enum");
                    this.valeurs.forEach(valeursAutorisees::add);
                }
                if (obligatoire) {
                    requis.add(argument);
                }
            }
            this.definition = new OutilDefinition(nom, description, schema.toString());
        }
    }
}
