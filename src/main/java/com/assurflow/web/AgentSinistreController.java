package com.assurflow.web;

import com.assurflow.model.Garantie;
import com.assurflow.model.PieceJustificative;
import com.assurflow.model.Sinistre;
import com.assurflow.model.StatutSinistre;
import com.assurflow.model.TypeSinistre;
import com.assurflow.security.CompteUtilisateur;
import com.assurflow.service.IntrouvableException;
import com.assurflow.service.RegleMetierException;
import com.assurflow.service.SinistreService;
import com.assurflow.util.Montants;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Recherche et traitement des sinistres par les agents et les administrateurs. */
@Controller
@RequestMapping("/agent/sinistres")
public class AgentSinistreController {

    private static final String RACINE = "/agent/sinistres";
    private static final String ID = "/{id:\\d{1,18}}";
    private static final DateTimeFormatter FORMAT_DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    private final SinistreService sinistres;

    public AgentSinistreController(SinistreService sinistres) {
        this.sinistres = sinistres;
    }

    @GetMapping
    public String liste(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String statut,
                        @RequestParam(defaultValue = "") String type, @RequestParam(defaultValue = "") String mes,
                        @RequestParam(defaultValue = "0") String page,
                        @AuthenticationPrincipal CompteUtilisateur compte, Model model) {
        StatutSinistre filtreStatut = valeurEnum(StatutSinistre.class, statut);
        TypeSinistre filtreType = valeurEnum(TypeSinistre.class, type);
        boolean mesDossiers = "1".equals(mes);

        Map<String, String> valeurs = new LinkedHashMap<>();
        valeurs.put("q", q.trim());
        valeurs.put("statut", filtreStatut == null ? "" : filtreStatut.name());
        valeurs.put("type", filtreType == null ? "" : filtreType.name());
        valeurs.put("mes", mesDossiers ? "1" : "");

        model.addAttribute("page", sinistres.rechercher(valeurs.get("q"), filtreStatut, filtreType,
                mesDossiers ? compte.getId() : null, AdminUtilisateurController.numeroPage(page)));
        model.addAttribute("valeurs", valeurs);
        model.addAttribute("filtresUrl", AdminUtilisateurController.filtresUrl(valeurs));
        model.addAttribute("statuts", StatutSinistre.values());
        model.addAttribute("types", TypeSinistre.values());
        model.addAttribute("formatDate", AgentContratController.FORMAT_DATE);
        return "agent/sinistres";
    }

    @GetMapping(ID)
    public String fiche(@PathVariable Long id, Model model) {
        Sinistre sinistre = sinistres.trouverPourAgent(id);
        Garantie garantie = sinistre.getGarantie();
        model.addAttribute("sinistre", sinistre);
        model.addAttribute("pieces", sinistre.getPieces().stream()
                .sorted(Comparator.comparing(PieceJustificative::getDateDepot).thenComparing(PieceJustificative::getId))
                .toList());
        model.addAttribute("piecesRequises", sinistres.piecesRequises(sinistre.getTypeSinistre()));
        model.addAttribute("historique", sinistres.historique(id));
        model.addAttribute("commentaires", sinistres.commentairesPourAgent(id));
        model.addAttribute("actions", sinistres.actionsPossibles(sinistre));
        model.addAttribute("maxIndemnisation", garantie.getPlafond().subtract(garantie.getFranchise()));
        model.addAttribute("formatDate", AgentContratController.FORMAT_DATE);
        model.addAttribute("formatDateHeure", FORMAT_DATE_HEURE);
        return "agent/sinistre";
    }

    @PostMapping(ID + "/{action:prendre|accepter|refuser|indemniser|commenter}")
    public String traiter(@PathVariable Long id, @PathVariable String action,
                          @AuthenticationPrincipal CompteUtilisateur compte,
                          @RequestParam(required = false) String motif, @RequestParam(required = false) String montant,
                          @RequestParam(required = false) String contenu,
                          @RequestParam(defaultValue = "") String visibleClient, RedirectAttributes redirection) {
        Flash flash;
        try {
            flash = new Flash("success", executer(action, id, compte.getId(), motif, montant, contenu,
                    "1".equals(visibleClient)));
        } catch (RegleMetierException e) {
            flash = new Flash("danger", e.getMessage());
        }
        redirection.addFlashAttribute("flash", flash);
        return "redirect:" + RACINE + "/" + id;
    }

    private String executer(String action, Long id, Long agentId, String motif, String montant, String contenu,
                            boolean visibleClient) {
        return switch (action) {
            case "prendre" -> {
                sinistres.prendreEnCharge(id, agentId);
                yield "Vous traitez maintenant ce sinistre.";
            }
            case "accepter" -> {
                sinistres.accepter(id, agentId);
                yield "Sinistre accepté. Il reste à saisir l'indemnisation.";
            }
            case "refuser" -> {
                sinistres.refuser(id, agentId, motif);
                yield "Sinistre refusé. Le client verra le motif.";
            }
            case "indemniser" -> {
                sinistres.indemniser(id, agentId, Montants.lire(montant));
                yield "Indemnisation enregistrée.";
            }
            case "commenter" -> {
                sinistres.commenter(id, agentId, contenu, visibleClient);
                yield visibleClient ? "Commentaire ajouté, le client le verra." : "Commentaire interne ajouté.";
            }
            default -> throw new IllegalArgumentException("Action inconnue : " + action);
        };
    }

    private static <E extends Enum<E>> E valeurEnum(Class<E> classe, String brut) {
        try {
            return Enum.valueOf(classe, brut.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @ExceptionHandler(IntrouvableException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String introuvable() {
        return "common/erreur-404";
    }
}
