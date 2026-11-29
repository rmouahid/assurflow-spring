package com.assurflow.securite;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Une action métier envoyée sans jeton CSRF est refusée (403) et ne change rien en base. */
@SpringBootTest(properties = {
        "assurflow.planification.active=false",
        "assurflow.upload-dir=${java.io.tmpdir}/assurflow-tests-securite",
        "assurflow.ai.api-key="})
@AutoConfigureMockMvc
@Import(BaseDeTest.class)
@Testcontainers(disabledWithoutDocker = true)
class CsrfTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @WithUserDetails("agent1@assurflow.fr")
    void suspendre_un_contrat_sans_jeton_403() throws Exception {
        long id = jdbc.queryForObject("select min(id) from contrat where statut = 'ACTIF'", Long.class);

        mvc.perform(post("/agent/contrats/" + id + "/suspendre").param("motif", "Impayés"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/agent/contrats/" + id + "/suspendre").param("motif", "Impayés").with(csrf().useInvalidToken()))
                .andExpect(status().isForbidden());

        Assertions.assertThat(jdbc.queryForObject("select statut from contrat where id = ?", String.class, id))
                .isEqualTo("ACTIF");
    }

    @Test
    @WithUserDetails("client1@assurflow.fr")
    void modifier_son_profil_sans_jeton_403() throws Exception {
        mvc.perform(post("/client/profil").param("nom", "Pirate")).andExpect(status().isForbidden());
    }

    @Test
    void connexion_sans_jeton_403() throws Exception {
        mvc.perform(post("/connexion").param("email", "admin@assurflow.fr").param("motDePasse", "Admin123!"))
                .andExpect(status().isForbidden());
    }
}
