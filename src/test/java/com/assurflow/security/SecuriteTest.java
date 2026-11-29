package com.assurflow.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.assurflow.model.Role;
import com.assurflow.web.ConnexionController;
import com.assurflow.web.EspacesController;
import com.assurflow.web.Flash;
import com.assurflow.web.UtilisateurSession;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.SessionFlashMapManager;

/**
 * Contrôle d'accès et connexion. {@code @WebMvcTest} avec la vraie {@code SecurityConfig} et des comptes
 * en mémoire : la CI n'a pas de base PostgreSQL.
 */
@WebMvcTest({EspacesController.class, ConnexionController.class})
@Import(ComptesDeTest.class)
class SecuriteTest {

    private static final String FLASH_MAPS = SessionFlashMapManager.class.getName() + ".FLASH_MAPS";

    @Autowired
    private MockMvc mvc;

    @ParameterizedTest(name = "{0} sur {1} → {2}")
    @CsvSource({
            "CLIENT, /client/accueil, 200",
            "CLIENT, /agent/accueil, 403",
            "CLIENT, /admin/accueil, 403",
            "AGENT, /client/accueil, 403",
            "AGENT, /agent/accueil, 200",
            "AGENT, /admin/accueil, 403",
            "ADMIN, /client/accueil, 403",
            "ADMIN, /agent/accueil, 200",
            "ADMIN, /admin/accueil, 200"
    })
    void chaqueRoleNOuvreQueSesEspaces(Role role, String url, int statut) throws Exception {
        mvc.perform(get(url).with(user(ComptesDeTest.compte(role)))).andExpect(status().is(statut));
    }

    @Test
    void unAnonymeEstRenvoyeVersLaConnexion() throws Exception {
        mvc.perform(get("/agent/contrats")).andExpect(redirectedUrl("http://localhost/connexion"));
    }

    @Test
    void lesPagesPubliquesSontOuvertesAuxAnonymes() throws Exception {
        mvc.perform(get("/connexion")).andExpect(status().isOk());
    }

    @Test
    void connexionRefuseeSansJetonCsrf() throws Exception {
        mvc.perform(post("/connexion").param("email", "client@test.fr").param("motDePasse", ComptesDeTest.MOT_DE_PASSE))
                .andExpect(status().isForbidden());
    }

    @Test
    void connexionReussieVersLAccueilDuRoleAvecUtilisateurEnSession() throws Exception {
        MvcResult r = mvc.perform(connexion("CLIENT@test.fr", ComptesDeTest.MOT_DE_PASSE))
                .andExpect(redirectedUrl("/client/accueil")).andReturn();
        UtilisateurSession u = (UtilisateurSession) r.getRequest().getSession().getAttribute("utilisateur");
        assertThat(u.role()).isEqualTo(Role.CLIENT);
        assertThat(u.clientId()).isEqualTo(10L);
    }

    @Test
    void retourSurLaPageDemandeeApresConnexion() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/agent/contrats").session(session));
        mvc.perform(connexion("agent@test.fr", ComptesDeTest.MOT_DE_PASSE).session(session))
                .andExpect(redirectedUrl("http://localhost/agent/contrats"));
    }

    @Test
    void lIdentifiantDeSessionChangeALaConnexion() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String avant = session.getId();
        MvcResult r = mvc.perform(connexion("agent@test.fr", ComptesDeTest.MOT_DE_PASSE).session(session)).andReturn();
        assertThat(r.getRequest().getSession().getId()).isNotEqualTo(avant);
    }

    @Test
    void mauvaisMotDePasse() throws Exception {
        assertThat(messageApresEchec("agent@test.fr", "faux")).isEqualTo("E-mail ou mot de passe incorrect.");
    }

    @Test
    void emailInconnuMemeMessage() throws Exception {
        assertThat(messageApresEchec("personne@test.fr", "faux")).isEqualTo("E-mail ou mot de passe incorrect.");
    }

    @Test
    void compteDesactiveAvecLeBonMotDePasse() throws Exception {
        assertThat(messageApresEchec("inactif@test.fr", ComptesDeTest.MOT_DE_PASSE)).isEqualTo("Ce compte est désactivé.");
    }

    @Test
    void compteDesactiveAvecUnMauvaisMotDePasse() throws Exception {
        assertThat(messageApresEchec("inactif@test.fr", "faux")).isEqualTo("E-mail ou mot de passe incorrect.");
    }

    @Test
    void deconnexionVersLaConnexionEtPagesNonMisesEnCache() throws Exception {
        mvc.perform(post("/deconnexion").with(csrf()).with(user(ComptesDeTest.compte(Role.AGENT))))
                .andExpect(redirectedUrl("/connexion?deconnecte"));
        mvc.perform(get("/agent/accueil").with(user(ComptesDeTest.compte(Role.AGENT))))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
    }

    @Test
    void unConnecteQuiOuvreLaConnexionVaSurSonAccueil() throws Exception {
        mvc.perform(get("/connexion").with(user(ComptesDeTest.compte(Role.ADMIN))))
                .andExpect(redirectedUrl("/admin/accueil"));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder connexion(String email, String mdp) {
        return post("/connexion").with(csrf()).param("email", email).param("motDePasse", mdp);
    }

    @SuppressWarnings("unchecked")
    private String messageApresEchec(String email, String mdp) throws Exception {
        MvcResult r = mvc.perform(connexion(email, mdp)).andExpect(redirectedUrl("/connexion")).andReturn();
        List<FlashMap> maps = (List<FlashMap>) r.getRequest().getSession().getAttribute(FLASH_MAPS);
        assertThat(((java.util.Map<String, String>) maps.get(0).get("valeurs")).get("email")).isEqualTo(email);
        return ((Flash) maps.get(0).get("flash")).message();
    }
}
