package com.assurflow.web.form;

import com.assurflow.ai.AssistantService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Question saisie dans la conversation avec l'assistant. */
public class AssistantForm {

    private String question;

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    /** Valide le texte sans les espaces autour, en conservant la saisie pour le réaffichage. */
    @NotBlank(message = AssistantService.QUESTION_VIDE)
    @Size(max = AssistantService.QUESTION_MAX, message = AssistantService.QUESTION_TROP_LONGUE)
    public String getQuestionNormalisee() {
        return question == null ? null : question.strip();
    }
}
