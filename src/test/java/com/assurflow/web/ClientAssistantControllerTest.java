package com.assurflow.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.assurflow.ai.AssistantService;
import com.assurflow.model.MessageIA;
import com.assurflow.model.Role;
import com.assurflow.security.ComptesDeTest;
import com.assurflow.web.form.AssistantForm;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ClientAssistantController.class)
@Import(ComptesDeTest.class)
class ClientAssistantControllerTest {

    private static final String CHEMIN = "/client/assistant";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AssistantService assistant;

    @Test
    void afficheLHistoriqueDuClientQuandLeFournisseurEstAbsent() throws Exception {
        List<MessageIA> historique = List.of(new MessageIA());
        when(assistant.historique(10L)).thenReturn(historique);

        mvc.perform(get(CHEMIN).with(user(ComptesDeTest.compte(Role.CLIENT))))
                .andExpect(view().name("client/assistant"))
                .andExpect(model().attribute("messages", historique))
                .andExpect(model().attribute("configure", false));
    }

    @Test
    void transmetLaQuestionPourLeClientConnecte() throws Exception {
        mvc.perform(post(CHEMIN).with(user(ComptesDeTest.compte(Role.CLIENT))).with(csrf())
                        .param("question", "Comment déclarer un sinistre ?").param("clientId", "99"))
                .andExpect(redirectedUrl(CHEMIN))
                .andExpect(flash().attributeCount(0));

        verify(assistant).repondre(10L, "Comment déclarer un sinistre ?");
    }

    @Test
    void uneQuestionVideAfficheLeMessageDuJ2ee() throws Exception {
        mvc.perform(post(CHEMIN).with(user(ComptesDeTest.compte(Role.CLIENT))).with(csrf())
                        .param("question", "   "))
                .andExpect(redirectedUrl(CHEMIN))
                .andExpect(flash().attribute("flash", new Flash("danger", "Écrivez votre question.")))
                .andExpect(flash().attributeExists("erreurs"));

        verifyNoInteractions(assistant);
    }

    @Test
    void uneQuestionTropLongueEstConserveePourLeReaffichage() throws Exception {
        String question = " " + "x".repeat(1001) + " ";
        var resultat = mvc.perform(post(CHEMIN).with(user(ComptesDeTest.compte(Role.CLIENT))).with(csrf())
                        .param("question", question))
                .andExpect(redirectedUrl(CHEMIN))
                .andExpect(flash().attribute("flash",
                        new Flash("danger", "La question ne doit pas dépasser 1000 caractères.")))
                .andReturn();

        AssistantForm valeurs = (AssistantForm) resultat.getFlashMap().get("valeurs");
        assertThat(valeurs.getQuestion()).isEqualTo(question);
        verifyNoInteractions(assistant);
    }
}
