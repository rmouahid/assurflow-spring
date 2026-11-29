package com.assurflow.web;

import com.assurflow.ai.AssistantService;
import com.assurflow.ai.LlmIndisponibleException;
import com.assurflow.security.CompteUtilisateur;
import com.assurflow.service.ContratService;
import com.assurflow.service.IntrouvableException;
import com.assurflow.service.RegleMetierException;
import com.assurflow.web.form.AssistantForm;
import jakarta.validation.Valid;
import java.time.format.DateTimeFormatter;
import java.util.List;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Conversation avec l'assistant dans l'espace du client connecté. */
@Controller
@RequestMapping("/client/assistant")
public class ClientAssistantController {

    private static final String VUE = "client/assistant";
    private static final String REDIRECTION = "redirect:/client/assistant";
    private static final DateTimeFormatter FORMAT_HORODATAGE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final List<String> SUGGESTIONS = List.of(
            "Quels sont mes contrats actifs ?",
            "Quelles garanties propose l'assurance auto ?",
            "Comment déclarer un sinistre ?",
            "Quels documents fournir pour un vol ?",
            "Quelle différence entre la garantie vol et la garantie incendie ?",
            "Où en est mon dernier sinistre ?");

    private final AssistantService assistant;

    public ClientAssistantController(AssistantService assistant) {
        this.assistant = assistant;
    }

    @InitBinder("valeurs")
    void champsSaisis(WebDataBinder binder) {
        binder.setAllowedFields("question");
    }

    @GetMapping
    public String conversation(@AuthenticationPrincipal CompteUtilisateur compte, Model model) {
        model.addAttribute("messages", assistant.historique(clientId(compte)));
        model.addAttribute("configure", assistant.estConfigure());
        model.addAttribute("suggestions", SUGGESTIONS);
        model.addAttribute("questionMax", AssistantService.QUESTION_MAX);
        model.addAttribute("formatHorodatage", FORMAT_HORODATAGE);
        if (!model.containsAttribute("valeurs")) {
            model.addAttribute("valeurs", new AssistantForm());
        }
        return VUE;
    }

    @PostMapping
    public String envoyer(@Valid @ModelAttribute("valeurs") AssistantForm form, BindingResult resultat,
                          @AuthenticationPrincipal CompteUtilisateur compte, RedirectAttributes redirect) {
        Long clientId = clientId(compte);
        if (resultat.hasErrors()) {
            var erreurs = FormErreurs.versMap(resultat);
            redirect.addFlashAttribute(FormErreurs.ATTRIBUT, erreurs);
            refuser(form, erreurs.get("questionNormalisee"), redirect);
            return REDIRECTION;
        }
        try {
            assistant.repondre(clientId, form.getQuestion());
        } catch (RegleMetierException | LlmIndisponibleException e) {
            refuser(form, e.getMessage(), redirect);
        }
        return REDIRECTION;
    }

    private static void refuser(AssistantForm form, String message, RedirectAttributes redirect) {
        redirect.addFlashAttribute("flash", new Flash("danger", message));
        if (form.getQuestion() != null && !form.getQuestion().isBlank()) {
            redirect.addFlashAttribute("valeurs", form);
        }
    }

    private static Long clientId(CompteUtilisateur compte) {
        if (compte == null || compte.getClientId() == null) {
            throw new IntrouvableException(ContratService.CLIENT_INTROUVABLE);
        }
        return compte.getClientId();
    }

    @ExceptionHandler(IntrouvableException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String introuvable() {
        return "common/erreur-404";
    }
}
