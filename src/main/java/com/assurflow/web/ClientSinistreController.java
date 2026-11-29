package com.assurflow.web;

import com.assurflow.model.Contrat;
import com.assurflow.model.Garantie;
import com.assurflow.model.PieceJustificative;
import com.assurflow.model.Sinistre;
import com.assurflow.model.StatutContrat;
import com.assurflow.model.TypeSinistre;
import com.assurflow.security.CompteUtilisateur;
import com.assurflow.service.ContratService;
import com.assurflow.service.IntrouvableException;
import com.assurflow.service.RegleMetierException;
import com.assurflow.service.SinistreService;
import com.assurflow.service.StockagePieces;
import com.assurflow.util.Montants;
import com.assurflow.web.form.SinistreForm;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.WebUtils;

/** Déclaration d'un sinistre et dépôt de pièces depuis sa fiche client. */
@Controller
@RequestMapping("/client/sinistres")
public class ClientSinistreController {

    private static final String RACINE = "/client/sinistres";
    private static final String VUE_FORMULAIRE = "client/sinistre-form";
    private static final String CONTRAT_OBLIGATOIRE = "Choisissez le contrat concerné.";
    private static final String GARANTIE_OBLIGATOIRE = "Choisissez la garantie concernée.";

    private final SinistreService sinistres;
    private final ContratService contrats;
    private final StockagePieces stockage;

    public ClientSinistreController(SinistreService sinistres, ContratService contrats, StockagePieces stockage) {
        this.sinistres = sinistres;
        this.contrats = contrats;
        this.stockage = stockage;
    }

    @InitBinder("valeurs")
    void champsSaisis(WebDataBinder binder) {
        binder.setAllowedFields("contrat", "garantie", "type", "dateSurvenance", "montantEstime", "description");
    }

    @GetMapping
    public String liste(@AuthenticationPrincipal CompteUtilisateur compte, Model model) {
        model.addAttribute("sinistres", sinistres.sinistresDuClient(clientId(compte)));
        model.addAttribute("formatDate", AgentContratController.FORMAT_DATE);
        return "client/sinistres";
    }

    @GetMapping({"/nouveau", "/declarer"})
    public String nouveau(@ModelAttribute("valeurs") SinistreForm form, BindingResult resultat,
                          @AuthenticationPrincipal CompteUtilisateur compte, Model model) {
        return formulaire(model, form, clientId(compte), Map.of());
    }

    @PostMapping({"/nouveau", "/declarer"})
    public String declarer(@ModelAttribute("valeurs") SinistreForm form, BindingResult resultat,
                           @AuthenticationPrincipal CompteUtilisateur compte, Model model,
                           RedirectAttributes redirect) {
        Long clientId = clientId(compte);
        Map<String, String> erreurs = erreurs(form, resultat);
        if (erreurs.isEmpty()) {
            try {
                Sinistre sinistre = sinistres.declarer(clientId, form);
                redirect.addFlashAttribute("flash", new Flash("success", "Sinistre " + sinistre.getNumero()
                        + " déclaré. Ajoutez maintenant vos pièces justificatives."));
                return "redirect:" + RACINE + "/" + sinistre.getId();
            } catch (RegleMetierException e) {
                erreurs.put("formulaire", e.getMessage());
            }
        }
        return formulaire(model, form, clientId, erreurs);
    }

    @GetMapping("/{id:\\d{1,18}}")
    public String fiche(@PathVariable Long id, @AuthenticationPrincipal CompteUtilisateur compte, Model model) {
        Sinistre sinistre = sinistres.trouverPourClient(id, clientId(compte));
        List<PieceJustificative> pieces = sinistre.getPieces().stream()
                .sorted(Comparator.comparing(PieceJustificative::getDateDepot)
                        .thenComparing(PieceJustificative::getId))
                .toList();
        int restantes = Math.max(0, StockagePieces.NOMBRE_MAX - pieces.size());
        model.addAttribute("sinistre", sinistre);
        model.addAttribute("historique", sinistres.historique(id));
        model.addAttribute("commentaires", sinistres.commentairesVisibles(id));
        model.addAttribute("pieces", pieces);
        model.addAttribute("piecesRequises", sinistres.piecesRequises(sinistre.getTypeSinistre()));
        model.addAttribute("ajoutPossible", StockagePieces.depotOuvert(sinistre.getStatut()) && restantes > 0);
        model.addAttribute("piecesRestantes", restantes);
        model.addAttribute("formatDate", AgentContratController.FORMAT_DATE);
        model.addAttribute("formatDateHeure", DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm"));
        return "client/sinistre";
    }

    @PostMapping(path = {"/pieces", "/{id:\\d{1,18}}/pieces"}, consumes = "multipart/form-data")
    public String ajouterPieces(@PathVariable(required = false) Long id,
                                @AuthenticationPrincipal CompteUtilisateur compte,
                                HttpServletRequest requete, RedirectAttributes redirect) {
        Long clientId = clientId(compte);
        Long sinistreId = id == null ? sinistreDansUrl(requete) : id;
        sinistres.trouverPourClient(sinistreId, clientId);
        List<String> erreurs = new ArrayList<>();
        int ajoutees = 0;
        MultipartHttpServletRequest multipart =
                WebUtils.getNativeRequest(requete, MultipartHttpServletRequest.class);
        for (var fichier : multipart.getFiles("fichiers")) {
            String nom = fichier.getOriginalFilename();
            if (nom == null || nom.isBlank()) {
                continue;
            }
            try {
                stockage.ajouter(clientId, sinistreId, fichier);
                ajoutees++;
            } catch (IntrouvableException e) {
                throw e;
            } catch (RegleMetierException e) {
                erreurs.add(nom + " : " + e.getMessage());
            }
        }
        if (ajoutees == 0 && erreurs.isEmpty()) {
            erreurs.add("Choisissez au moins un fichier.");
        }
        Flash flash = erreurs.isEmpty()
                ? new Flash("success", ajoutees == 1 ? "Pièce ajoutée." : ajoutees + " pièces ajoutées.")
                : new Flash("danger", String.join(" ", erreurs));
        redirect.addFlashAttribute("flash", flash);
        return "redirect:" + RACINE + "/" + sinistreId;
    }

    @ExceptionHandler(IntrouvableException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String introuvable() {
        return "common/erreur-404";
    }

    private String formulaire(Model model, SinistreForm form, Long clientId, Map<String, String> erreurs) {
        List<Contrat> actifs = contrats.contratsDuClient(clientId).stream()
                .filter(c -> c.getStatut() == StatutContrat.ACTIF)
                .toList();
        Long choix = actifs.stream()
                .map(Contrat::getId)
                .filter(id -> id.equals(form.getContrat()))
                .findFirst()
                .orElse(actifs.size() == 1 ? actifs.getFirst().getId() : null);
        Contrat choisi = choix == null ? null : contrats.trouverPourClient(choix, clientId);
        form.setContrat(choix);
        List<Garantie> garanties = choisi == null ? List.of() : choisi.getGaranties().stream()
                .sorted(Comparator.comparing(Garantie::getNom)).toList();
        model.addAttribute("contrats", actifs);
        model.addAttribute("contratChoisi", choisi);
        model.addAttribute("garanties", garanties);
        model.addAttribute("types", TypeSinistre.values());
        model.addAttribute("typeChoisi", form.getType());
        model.addAttribute("piecesRequises", form.getType() == null ? List.of() : sinistres.piecesRequises(form.getType()));
        model.addAttribute("aujourdhui", LocalDate.now().toString());
        model.addAttribute(FormErreurs.ATTRIBUT, erreurs);
        return VUE_FORMULAIRE;
    }

    private static Map<String, String> erreurs(SinistreForm form, BindingResult resultat) {
        Map<String, String> erreurs = FormErreurs.versMap(resultat);
        if (form.getContrat() == null) {
            erreurs.put("contrat", CONTRAT_OBLIGATOIRE);
        }
        if (form.getGarantie() == null) {
            erreurs.put("garantie", GARANTIE_OBLIGATOIRE);
        }
        erreurs.remove("type");
        if (form.getType() == null) {
            erreurs.put("typeSinistre", SinistreService.TYPE_OBLIGATOIRE);
        }
        if (form.getDateSurvenance() == null || form.getDateSurvenance().isAfter(LocalDate.now())) {
            erreurs.put("dateSurvenance", SinistreService.DATE_HORS_PERIODE);
        }
        var montant = Montants.lire(form.getMontantEstime());
        if (montant == null || montant.signum() <= 0) {
            erreurs.put("montantEstime", SinistreService.MONTANT_ESTIME_INVALIDE);
        }
        String description = form.getDescription() == null ? "" : form.getDescription().trim();
        if (description.length() < 20 || description.length() > 2000) {
            erreurs.put("description", SinistreService.DESCRIPTION_TROP_COURTE);
        }
        return erreurs;
    }

    static Long sinistreDansUrl(HttpServletRequest requete) {
        String id = UriComponentsBuilder.newInstance().query(requete.getQueryString())
                .build().getQueryParams().getFirst("sinistreId");
        if (id == null || !id.matches("\\d{1,18}")) {
            throw new IntrouvableException(SinistreService.SINISTRE_INTROUVABLE);
        }
        return Long.valueOf(id);
    }

    static Long clientId(CompteUtilisateur compte) {
        if (compte == null || compte.getClientId() == null) {
            throw new IntrouvableException(ContratService.CLIENT_INTROUVABLE);
        }
        return compte.getClientId();
    }
}
