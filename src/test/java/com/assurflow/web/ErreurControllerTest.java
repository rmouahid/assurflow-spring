package com.assurflow.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.assurflow.config.SecurityConfig;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ErreurController.class)
@Import(SecurityConfig.class)
class ErreurControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private void verifier(int statut, String vue) throws Exception {
        mockMvc.perform(get("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, statut))
                .andExpect(view().name(vue));
    }

    @Test
    void statut403VersLaPage403() throws Exception {
        verifier(403, "common/erreur-403");
    }

    @Test
    void statut404VersLaPage404() throws Exception {
        verifier(404, "common/erreur-404");
    }

    @Test
    void autreStatutVersLaPage500() throws Exception {
        verifier(500, "common/erreur-500");
        verifier(405, "common/erreur-500");
    }
}
