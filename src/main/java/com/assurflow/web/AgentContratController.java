package com.assurflow.web;

import com.assurflow.model.Contrat;
import com.assurflow.model.Garantie;
import com.assurflow.model.ModePaiement;
import com.assurflow.model.StatutContrat;
import com.assurflow.model.TypeAssurance;
import com.assurflow.security.CompteUtilisateur;
import com.assurflow.service.CatalogueService;
import com.assurflow.service.ClientService;
import com.assurflow.service.ContratService;
import com.assurflow.service.RegleMetierException;
import com.assurflow.service.SinistreService;
import com.assurflow.service.dto.ContratFiltre;
import com.assurflow.web.form.ContratForm;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Contrats côté agent et administrateur, aux mêmes URL que la version J2EE : recherche, création,
 * fiche, modification et changements de statut. Les règles sont celles de {@link ContratService} ;
 * son refus s'affiche en message flash. Un contrat inexistant donne la page 404.
 */
@Controller
@RequestMapping("/agent/contrats")
public class AgentContratController {

    private static final String VUE_LISTE = "agent/contrats";
    private static final String VUE_FICHE = "agent/contrat";
    private static final String VUE_FORMULAIRE = "agent/contrat-form";
    /** Identifiant numérique tenant dans un {@code Long} ; toute autre adresse donne la page 404. */
    private static final String ID = "/{id:\\d{1,18}}";

    static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ContratService contrats;
    private final ClientService clients;
    private final CatalogueService catalogue;
    private final SinistreService sinistres;

    public AgentContratController(ContratService contrats, ClientService clients, CatalogueService catalogue,
                                  SinistreService sinistres) {
        this.contrats = contrats;
        this.clients = clients;
        this.catalogue = catalogue;
        this.sinistres = sinistres;
    }

    // --- Recherche et fiche ---

    @GetMapping
    public String liste(@RequestParam(required = false) String q, @RequestParam(required = false) String type,
                        @RequestParam(required = false) String statut, @RequestParam(required = false) String du,
                        @RequestParam(required = false) String au,
                        @RequestParam(defaultValue = "0") String page, Model model) {
        // un critère illisible est ignoré, et n'est ni réaffiché ni repris dans la pagination
        ContratFiltre filtre = new ContratFiltre(q == null || q.isBlank() ? null : q.trim(),
                identifiant(type), statut(statut), date(du), date(au));
        Map<String, String> valeurs = new LinkedHashMap<>();
        valeurs.put("q", texte(filtre.texte()));
        valeurs.put("type", texte(filtre.typeId()));
        valeurs.put("statut", texte(filtre.statut()));
        valeurs.put("du", texte(filtre.debutDu()));
        valeurs.put("au", texte(filtre.debutAu()));

        model.addAttribute("page", contrats.rechercher(filtre, AdminUtilisateurController.numeroPage(page)));
        model.addAttribute("valeurs", valeurs);
        model.addAttribute("filtresUrl", AdminUtilisateurController.filtresUrl(valeurs));
        model.addAttribute("types", catalogue.tousLesTypes());
        model.addAttribute("statuts", StatutContrat.values());
        model.addAttribute("formatDate", FORMAT_DATE);
        return VUE_LISTE;
    }

    @GetMapping(ID)
    public String fiche(@PathVariable Long id, Model model) {
        Contrat contrat = contrats.trouver(id);
        model.addAttribute("contrat", contrat);
        model.addAttribute("garanties", parNom(contrat.getGaranties()));
        model.addAttribute("echeances", contrats.echeances(id));
        model.addAttribute("sinistres", sinistres.sinistresDuContrat(id));
        model.addAttribute("renouvellement", contrats.renouvellement(id).orElse(null));
        model.addAttribute("actions", contrats.actionsPossibles(contrat));
        model.addAttribute("modesPaiement", ModePaiement.values());
        model.addAttribute("aujourdhui", LocalDate.now());
        model.addAttribute("formatDate", FORMAT_DATE);
        return VUE_FICHE;
    }

    // --- Création ---

    /**
     * {@code ?client={id}} préremplit le numéro client ; {@code ?type={id}} affiche les garanties du
     * type choisi (la page se recharge, sans JavaScript).
     */
    @GetMapping("/nouveau")
    public String nouveau(@RequestParam(required = false) String client,
                          @RequestParam(required = false) String numeroClient,
                          @RequestParam(required = false) String type, Model model) {
        ContratForm form = new ContratForm();
        Long clientId = identifiant(client);
        if (numeroClient != null && !numeroClient.isBlank()) {
            form.setNumeroClient(numeroClient);
        } else if (clientId != null) {
            form.setNumeroClient(clients.trouver(clientId).getNumeroClient());
        }
        form.setType(identifiant(type));
        form.setDateDebut(LocalDate.now());
        return formulaireNouveau(model, form, Map.of());
    }

    @PostMapping("/nouveau")
    public String creer(@Valid @ModelAttribute("valeurs") ContratForm form, BindingResult resultat,
                        @AuthenticationPrincipal CompteUtilisateur agent, Model model, RedirectAttributes redirect) {
        Map<String, String> erreurs = FormErreurs.versMap(resultat);
        Long clientId = null;
        if (!erreurs.containsKey("numeroClient")) {
            clientId = clients.parNumero(form.getNumeroClient()).map(c -> c.getId()).orElse(null);
            if (clientId == null) {
                erreurs.put("numeroClient", ClientService.CLIENT_INTROUVABLE);
            }
        }
        if (erreurs.isEmpty()) {
            try {
                Contrat contrat = contrats.creer(clientId, form.getType(), form.getGaranties(), form.getDateDebut(),
                        form.getDateFin(), form.getFrequencePaiement(), agent.getId());
                succes(redirect, "Le contrat " + contrat.getNumero() + " a été créé. Il est en attente de validation.");
                return versFiche(contrat.getId());
            } catch (RegleMetierException e) {
                refus(model, e);
            }
        }
        return formulaireNouveau(model, form, erreurs);
    }

    /** Bouton « Calculer la prime » : réaffiche le formulaire avec la prime, sans rien enregistrer. */
    @PostMapping(value = "/nouveau", params = "apercu")
    public String apercu(@ModelAttribute("valeurs") ContratForm form, BindingResult resultat, Model model) {
        afficherPrime(model, () -> contrats.estimerPrime(null, form.getType(), form.getGaranties()));
        return formulaireNouveau(model, form, Map.of());
    }

    // --- Modification ---

    @GetMapping(ID + "/modifier")
    public String modifier(@PathVariable Long id, @RequestParam(required = false) String type, Model model,
                           RedirectAttributes redirect) {
        Contrat contrat = contrats.trouver(id);
        if (!contrats.actionsPossibles(contrat).contains("modifier")) {
            echec(redirect, ContratService.NON_MODIFIABLE);
            return versFiche(id);
        }
        ContratForm form = ContratForm.de(contrat);
        Long autreType = identifiant(type);
        if (contrat.getStatut() == StatutContrat.EN_ATTENTE && autreType != null && !autreType.equals(form.getType())) {
            form.setType(autreType);
            form.setGaranties(new LinkedHashSet<>());
        }
        model.addAttribute("prime", form.getType().equals(contrat.getTypeAssurance().getId())
                ? contrat.getPrime() : null);
        return formulaireModification(model, contrat, form, Map.of());
    }

    @PostMapping(ID + "/modifier")
    public String enregistrerModification(@PathVariable Long id,
                                          @Valid @ModelAttribute("valeurs") ContratForm form, BindingResult resultat,
                                          Model model, RedirectAttributes redirect) {
        Contrat contrat = contrats.trouver(id);
        if (!contrats.actionsPossibles(contrat).contains("modifier")) {
            echec(redirect, ContratService.NON_MODIFIABLE);
            return versFiche(id);
        }
        boolean actif = contrat.getStatut() == StatutContrat.ACTIF;
        Map<String, String> erreurs = FormErreurs.versMap(resultat);
        erreurs.remove("numeroClient"); // le client d'un contrat ne change pas
        if (actif) {
            erreurs.keySet().retainAll(Set.of("garanties")); // les autres champs sont désactivés
        }
        if (erreurs.isEmpty()) {
            try {
                contrats.modifier(id, form.getType(), form.getGaranties(), form.getDateDebut(), form.getDateFin(),
                        form.getFrequencePaiement());
                succes(redirect, actif
                        ? "Les garanties ont été enregistrées ; en cas de changement, la prime et les échéances "
                                + "en attente ont été recalculées."
                        : "Le contrat a été modifié.");
                return versFiche(id);
            } catch (RegleMetierException e) {
                refus(model, e);
            }
        }
        return formulaireModification(model, contrat, saisie(contrat, form), erreurs);
    }

    @PostMapping(value = ID + "/modifier", params = "apercu")
    public String apercuModification(@PathVariable Long id, @ModelAttribute("valeurs") ContratForm form,
                                     BindingResult resultat, Model model) {
        Contrat contrat = contrats.trouver(id);
        ContratForm saisie = saisie(contrat, form);
        afficherPrime(model, () -> contrats.estimerPrime(id, saisie.getType(), saisie.getGaranties()));
        return formulaireModification(model, contrat, saisie, Map.of());
    }

    // --- Changements de statut et renouvellement ---

    @PostMapping(ID + "/activer")
    public String activer(@PathVariable Long id, @AuthenticationPrincipal CompteUtilisateur agent,
                          RedirectAttributes redirect) {
        return agir(id, redirect, "Le contrat a été validé ; ses échéances ont été créées.",
                () -> contrats.activer(id, agent.getId()));
    }

    @PostMapping(ID + "/refuser")
    public String refuser(@PathVariable Long id, @RequestParam(required = false) String motif,
                          @AuthenticationPrincipal CompteUtilisateur agent, RedirectAttributes redirect) {
        return agir(id, redirect, "La demande a été refusée.",
                () -> contrats.refuserDemande(id, agent.getId(), motif));
    }

    @PostMapping(ID + "/suspendre")
    public String suspendre(@PathVariable Long id, @RequestParam(required = false) String motif,
                            RedirectAttributes redirect) {
        return agir(id, redirect, "Le contrat a été suspendu.", () -> contrats.suspendre(id, motif));
    }

    @PostMapping(ID + "/reactiver")
    public String reactiver(@PathVariable Long id, RedirectAttributes redirect) {
        return agir(id, redirect, "Le contrat a été réactivé.", () -> contrats.reactiver(id));
    }

    @PostMapping(ID + "/resilier")
    public String resilier(@PathVariable Long id, @RequestParam(required = false) String motif,
                           RedirectAttributes redirect) {
        return agir(id, redirect, "Le contrat a été résilié ; ses échéances non payées ont été annulées.",
                () -> contrats.resilier(id, motif));
    }

    /** Redirige vers le contrat créé ; en cas de refus, revient sur la fiche avec le message. */
    @PostMapping(ID + "/renouveler")
    public String renouveler(@PathVariable Long id, RedirectAttributes redirect) {
        contrats.trouver(id);
        try {
            Contrat nouveau = contrats.renouveler(id);
            succes(redirect, "Le contrat " + nouveau.getNumero()
                    + " a été créé en renouvellement. Il est en attente de validation.");
            return versFiche(nouveau.getId());
        } catch (RegleMetierException e) {
            echec(redirect, e.getMessage());
            return versFiche(id);
        }
    }

    // --- Outils ---

    private String agir(Long id, RedirectAttributes redirect, String message, Runnable action) {
        contrats.trouver(id); // contrat inexistant : page 404
        try {
            action.run();
            succes(redirect, message);
        } catch (RegleMetierException e) {
            echec(redirect, e.getMessage());
        }
        return versFiche(id);
    }

    private static String versFiche(Long id) {
        return "redirect:/agent/contrats/" + id;
    }

    private static void succes(RedirectAttributes redirect, String message) {
        redirect.addFlashAttribute("flash", new Flash("success", message));
    }

    private static void echec(RedirectAttributes redirect, String message) {
        redirect.addFlashAttribute("flash", new Flash("danger", message));
    }

    /** Refus du service sur un formulaire réaffiché sans redirection. */
    private static void refus(Model model, RegleMetierException e) {
        model.addAttribute("flash", new Flash("danger", e.getMessage()));
    }

    private static void afficherPrime(Model model, Supplier<Object> prime) {
        try {
            model.addAttribute("prime", prime.get());
        } catch (RegleMetierException e) {
            refus(model, e);
        }
    }

    /** Saisie à réafficher en modification : les champs non modifiables viennent du contrat. */
    private static ContratForm saisie(Contrat contrat, ContratForm form) {
        ContratForm actuel = ContratForm.de(contrat);
        form.setNumeroClient(actuel.getNumeroClient());
        if (contrat.getStatut() == StatutContrat.ACTIF) {
            actuel.setGaranties(form.getGaranties());
            return actuel;
        }
        return form;
    }

    private String formulaireNouveau(Model model, ContratForm form, Map<String, String> erreurs) {
        model.addAttribute("titreFormulaire", "Nouveau contrat");
        model.addAttribute("actionFormulaire", "/agent/contrats/nouveau");
        model.addAttribute("boutonFormulaire", "Créer le contrat");
        model.addAttribute("modification", false);
        model.addAttribute("garantiesSeules", false);
        TypeAssurance type = typeChoisi(form.getType(), null);
        return formulaire(model, form, type, type == null ? List.of() : proposees(type), erreurs);
    }

    private String formulaireModification(Model model, Contrat contrat, ContratForm form,
                                          Map<String, String> erreurs) {
        model.addAttribute("titreFormulaire", "Modifier le contrat " + contrat.getNumero());
        model.addAttribute("actionFormulaire", "/agent/contrats/" + contrat.getId() + "/modifier");
        model.addAttribute("boutonFormulaire", "Enregistrer les modifications");
        model.addAttribute("modification", true);
        model.addAttribute("garantiesSeules", contrat.getStatut() == StatutContrat.ACTIF);
        model.addAttribute("contrat", contrat);
        TypeAssurance type = typeChoisi(form.getType(), contrat);
        Set<Garantie> garanties = new LinkedHashSet<>();
        if (type != null) {
            garanties.addAll(proposees(type));
            if (type.getId().equals(contrat.getTypeAssurance().getId())) {
                // une garantie du contrat qui n'est plus proposée reste cochée : sans changement, rien ne bouge
                garanties.addAll(contrat.getGaranties());
            }
        }
        model.addAttribute("retirees", garanties.stream()
                .filter(g -> !proposees(type).contains(g))
                .map(Garantie::getId)
                .collect(Collectors.toSet()));
        return formulaire(model, form, type, parNom(garanties), erreurs);
    }

    private String formulaire(Model model, ContratForm form, TypeAssurance type, List<Garantie> garanties,
                              Map<String, String> erreurs) {
        model.addAttribute("valeurs", form);
        model.addAttribute("selection", form.getGaranties());
        model.addAttribute("types", catalogue.typesProposes());
        model.addAttribute("type", type);
        model.addAttribute("garanties", garanties);
        model.addAttribute(FormErreurs.ATTRIBUT, erreurs);
        return VUE_FORMULAIRE;
    }

    /** Type dont afficher les garanties : un type actif, ou celui du contrat modifié ; sinon {@code null}. */
    private TypeAssurance typeChoisi(Long id, Contrat contrat) {
        if (id == null) {
            return null;
        }
        return catalogue.tousLesTypes().stream()
                .filter(t -> t.getId().equals(id))
                .filter(t -> t.isActif() || contrat != null && id.equals(contrat.getTypeAssurance().getId()))
                .findFirst()
                .orElse(null);
    }

    private static List<Garantie> proposees(TypeAssurance type) {
        return parNom(type.getGarantiesDisponibles().stream().filter(Garantie::isActif).toList());
    }

    private static List<Garantie> parNom(Collection<Garantie> garanties) {
        return garanties.stream().sorted(Comparator.comparing(Garantie::getNom)).toList();
    }

    private static String texte(Object valeur) {
        return valeur == null ? "" : valeur.toString();
    }

    private static Long identifiant(String brut) {
        return brut != null && brut.matches("\\d{1,18}") ? Long.valueOf(brut) : null;
    }

    private static StatutContrat statut(String brut) {
        for (StatutContrat s : StatutContrat.values()) {
            if (s.name().equals(brut)) {
                return s;
            }
        }
        return null;
    }

    /** Date {@code AAAA-MM-JJ} d'un filtre, ou {@code null} si absente ou illisible. */
    private static LocalDate date(String brut) {
        if (brut == null || !brut.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return null;
        }
        try {
            return LocalDate.parse(brut);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
