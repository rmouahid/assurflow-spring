package com.assurflow.web;

import com.assurflow.model.Contrat;
import com.assurflow.model.Garantie;
import com.assurflow.model.TypeAssurance;
import com.assurflow.security.CompteUtilisateur;
import com.assurflow.service.CatalogueService;
import com.assurflow.service.ContratService;
import com.assurflow.service.IntrouvableException;
import com.assurflow.service.PrimeAConfirmerException;
import com.assurflow.service.RegleMetierException;
import com.assurflow.web.form.DemandeContratForm;
import com.assurflow.web.form.Regles;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Contrats du client : liste, fiche et demande de souscription en deux étapes (type d'assurance, puis
 * garanties, date et fréquence, avec la prime estimée avant confirmation). Le client est toujours celui
 * du compte connecté ; le contrat d'un autre client donne la page 404.
 */
@Controller
@RequestMapping("/client/contrats")
public class ClientContratController {

    private static final String VUE_LISTE = "client/contrats";
    private static final String VUE_FICHE = "client/contrat";
    private static final String VUE_TYPE = "client/contrat-type";
    private static final String VUE_FORMULAIRE = "client/contrat-form";
    private static final String DEMANDE = "/demande";

    /** Messages d'une valeur impossible à convertir, par champ. */
    private static final Map<String, String> CONVERSION = Map.of(
            "garanties", ContratService.GARANTIE_INDISPONIBLE,
            "dateDebut", ContratService.DATE_DEBUT_INVALIDE,
            "frequencePaiement", ContratService.FREQUENCE_OBLIGATOIRE);

    private final ContratService contrats;
    private final CatalogueService catalogue;

    public ClientContratController(ContratService contrats, CatalogueService catalogue) {
        this.contrats = contrats;
        this.catalogue = catalogue;
    }

    /** Seuls les champs de la demande sont lus ; tout autre paramètre envoyé est ignoré. */
    @InitBinder("valeurs")
    void champsSaisis(WebDataBinder binder) {
        binder.setAllowedFields("type", "garanties", "dateDebut", "frequencePaiement");
    }

    @GetMapping
    public String liste(@AuthenticationPrincipal CompteUtilisateur compte, Model model) {
        Long clientId = clientId(compte);
        model.addAttribute("contrats", contrats.contratsDuClient(clientId));
        model.addAttribute("renouvelables", contrats.contratsRenouvelables(clientId));
        model.addAttribute("formatDate", AgentContratController.FORMAT_DATE);
        return VUE_LISTE;
    }

    @GetMapping("/{id:\\d{1,18}}")
    public String fiche(@PathVariable Long id, @AuthenticationPrincipal CompteUtilisateur compte, Model model) {
        Long clientId = clientId(compte);
        Contrat contrat = contrats.trouverPourClient(id, clientId);
        model.addAttribute("contrat", contrat);
        model.addAttribute("garanties", parNom(contrat.getGaranties().stream().toList()));
        model.addAttribute("echeances", contrats.echeances(contrat.getId()));
        model.addAttribute("renouvelable", contrats.contratsRenouvelables(clientId).contains(contrat.getId()));
        model.addAttribute("formatDate", AgentContratController.FORMAT_DATE);
        return VUE_FICHE;
    }

    /** Étape 1 (choix du type) ou 2 ({@code ?type={id}}). */
    @GetMapping(DEMANDE)
    public String demande(@RequestParam(required = false) String type, Model model) {
        if (type == null) {
            model.addAttribute("types", catalogue.typesProposes());
            return VUE_TYPE;
        }
        TypeAssurance choisi = typePropose(type.matches("\\d{1,18}") ? Long.valueOf(type) : null)
                .orElseThrow(() -> new IntrouvableException(CatalogueService.TYPE_INTROUVABLE));
        DemandeContratForm form = new DemandeContratForm();
        form.setDateDebut(LocalDate.now());
        return formulaire(model, form, choisi, Map.of());
    }

    /**
     * Affiche la prime estimée ; {@code action=confirmer} envoie la demande si {@code primeAffichee},
     * la prime que le client avait sous les yeux, est bien celle de la demande. Sinon le formulaire est
     * réaffiché avec la nouvelle estimation.
     */
    @PostMapping(DEMANDE)
    public String envoyer(@Valid @ModelAttribute("valeurs") DemandeContratForm form, BindingResult resultat,
                          @RequestParam(required = false) String action,
                          @RequestParam(required = false) String primeAffichee,
                          @AuthenticationPrincipal CompteUtilisateur compte, Model model,
                          RedirectAttributes redirect) {
        Long clientId = clientId(compte);
        Optional<TypeAssurance> type = typePropose(form.getType());
        if (type.isEmpty()) {
            redirect.addFlashAttribute("flash", new Flash("danger", Regles.TYPE_ASSURANCE));
            return "redirect:/client/contrats" + DEMANDE;
        }
        Map<String, String> erreurs = erreurs(form, resultat);
        if (erreurs.isEmpty()) {
            try {
                if ("confirmer".equals(action)) {
                    try {
                        Contrat contrat = contrats.demander(clientId, form.getType(), form.getGaranties(),
                                form.getDateDebut(), form.getFrequencePaiement(), montant(primeAffichee));
                        redirect.addFlashAttribute("flash", new Flash("success", "Votre demande "
                                + contrat.getNumero() + " a été envoyée. Un agent va l'étudier."));
                        return "redirect:/client/contrats/" + contrat.getId();
                    } catch (PrimeAConfirmerException e) {
                        erreurs.put("formulaire", e.getMessage());
                    }
                }
                model.addAttribute("primeEstimee",
                        contrats.estimerPrime(null, form.getType(), form.getGaranties()));
            } catch (RegleMetierException e) {
                erreurs.put("formulaire", e.getMessage());
            }
        }
        return formulaire(model, form, type.get(), erreurs);
    }

    private Map<String, String> erreurs(DemandeContratForm form, BindingResult resultat) {
        Map<String, String> erreurs = FormErreurs.versMap(resultat);
        resultat.getFieldErrors().stream()
                .filter(FieldError::isBindingFailure)
                .forEach(e -> erreurs.computeIfPresent(e.getField(),
                        (champ, message) -> CONVERSION.getOrDefault(champ, message)));
        if (!erreurs.containsKey("dateDebut")) {
            try {
                contrats.verifierDebutDemande(form.getDateDebut());
            } catch (RegleMetierException e) {
                erreurs.put("dateDebut", e.getMessage());
            }
        }
        return erreurs;
    }

    private String formulaire(Model model, DemandeContratForm form, TypeAssurance type,
                              Map<String, String> erreurs) {
        model.addAttribute("valeurs", form);
        model.addAttribute("selection", form.getGaranties());
        model.addAttribute("type", type);
        model.addAttribute("garanties",
                parNom(type.getGarantiesDisponibles().stream().filter(Garantie::isActif).toList()));
        model.addAttribute("aujourdhui", LocalDate.now().toString());
        model.addAttribute(FormErreurs.ATTRIBUT, erreurs);
        return VUE_FORMULAIRE;
    }

    /** Type actif, avec ses garanties chargées. */
    private Optional<TypeAssurance> typePropose(Long id) {
        return catalogue.tousLesTypes().stream()
                .filter(t -> t.isActif() && t.getId().equals(id))
                .findFirst();
    }

    /** Montant tel que le formulaire le renvoie ({@code 380.00}), ou {@code null} s'il est absent ou illisible. */
    private static BigDecimal montant(String brut) {
        return brut != null && brut.matches("\\d{1,12}(\\.\\d{1,2})?") ? new BigDecimal(brut) : null;
    }

    /** Client du compte connecté ; un compte sans profil client n'a pas de contrats. */
    private static Long clientId(CompteUtilisateur compte) {
        if (compte.getClientId() == null) {
            throw new IntrouvableException(ContratService.CLIENT_INTROUVABLE);
        }
        return compte.getClientId();
    }

    private static List<Garantie> parNom(List<Garantie> garanties) {
        return garanties.stream().sorted(Comparator.comparing(Garantie::getNom)).toList();
    }
}
