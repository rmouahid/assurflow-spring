package com.assurflow.securite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Une URL par contrôleur des trois espaces, essayée en anonyme et avec chaque rôle (comptes de
 * démo réels). Attendu : 200 si le rôle a accès, 403 sinon, et pour un anonyme une redirection
 * vers {@code /connexion} sur une page protégée. Le dernier test vérifie que chaque contrôleur de
 * {@code com.assurflow.web} figure dans le tableau.
 */
@SpringBootTest(properties = {
        "assurflow.planification.active=false",
        "assurflow.upload-dir=${java.io.tmpdir}/assurflow-tests-securite",
        "assurflow.ai.api-key="})
@AutoConfigureMockMvc
@Import(BaseDeTest.class)
@Testcontainers(disabledWithoutDocker = true)
class RolesTest {

    /** Redirection vers la page de connexion. */
    private static final int CNX = 302;
    /** Connecté, la page de connexion ou d'inscription renvoie vers l'accueil de son espace. */
    private static final int ACCUEIL = 303;
    private static final int OK = 200;
    private static final int INTERDIT = 403;
    private static final int ABSENT = 404;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserDetailsService comptes;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping routes;

    /** URL, puis le statut attendu pour : anonyme, client, agent, admin. */
    static Stream<Arguments> tableau() {
        return Stream.of(
                // public
                ligne("/", OK, OK, OK, OK),
                ligne("/connexion", OK, ACCUEIL, ACCUEIL, ACCUEIL),
                ligne("/inscription", OK, ACCUEIL, ACCUEIL, ACCUEIL),
                // espace client
                ligne("/client/accueil", CNX, OK, INTERDIT, INTERDIT),
                ligne("/client/profil", CNX, OK, INTERDIT, INTERDIT),
                ligne("/client/contrats", CNX, OK, INTERDIT, INTERDIT),
                ligne("/client/paiements", CNX, OK, INTERDIT, INTERDIT),
                ligne("/client/sinistres", CNX, OK, INTERDIT, INTERDIT),
                ligne("/client/demandes", CNX, OK, INTERDIT, INTERDIT),
                ligne("/client/assistant", CNX, OK, INTERDIT, INTERDIT),
                // espace agent (les admins y ont accès)
                ligne("/agent/accueil", CNX, INTERDIT, OK, OK),
                ligne("/agent/clients", CNX, INTERDIT, OK, OK),
                ligne("/agent/contrats", CNX, INTERDIT, OK, OK),
                ligne("/agent/garanties", CNX, INTERDIT, OK, OK),
                ligne("/agent/paiements", CNX, INTERDIT, OK, OK),
                ligne("/agent/sinistres", CNX, INTERDIT, OK, OK),
                ligne("/agent/statistiques", CNX, INTERDIT, OK, OK),
                // espace admin
                ligne("/admin/accueil", CNX, INTERDIT, INTERDIT, OK),
                ligne("/admin/utilisateurs", CNX, INTERDIT, INTERDIT, OK),
                ligne("/admin/types-assurance", CNX, INTERDIT, INTERDIT, OK),
                ligne("/admin/statistiques", CNX, INTERDIT, INTERDIT, OK),
                // pièce inexistante : connecté, chacun reçoit 404 ; la propriété est testée par ProprieteTest
                ligne("/fichiers/999999", CNX, ABSENT, ABSENT, ABSENT));
    }

    private static final String[] COMPTES = {null, "client1@assurflow.fr", "agent1@assurflow.fr", "admin@assurflow.fr"};

    private static Arguments ligne(String url, int anonyme, int client, int agent, int admin) {
        return Arguments.of(url, new int[] {anonyme, client, agent, admin});
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("tableau")
    void acces_selon_le_role(String url, int[] attendus) throws Exception {
        for (int i = 0; i < COMPTES.length; i++) {
            MockHttpServletRequestBuilder requete = get(url);
            if (COMPTES[i] != null) {
                requete.with(user(comptes.loadUserByUsername(COMPTES[i])));
            }
            MvcResult r = mvc.perform(requete).andReturn();
            String qui = COMPTES[i] == null ? "anonyme" : COMPTES[i];
            int attendu = attendus[i] == ACCUEIL ? 302 : attendus[i];
            assertThat(r.getResponse().getStatus()).as(url + " pour " + qui).isEqualTo(attendu);
            if (attendus[i] == CNX) {
                assertThat(r.getResponse().getRedirectedUrl()).as(url + " pour " + qui).endsWith("/connexion");
            } else if (attendus[i] == ACCUEIL) {
                assertThat(r.getResponse().getRedirectedUrl()).as(url + " pour " + qui).endsWith("/accueil");
            }
        }
    }

    @Test
    void la_page_d_erreur_repond_a_tous() throws Exception {
        for (String compte : COMPTES) {
            MockHttpServletRequestBuilder requete = get("/error");
            if (compte != null) {
                requete.with(user(comptes.loadUserByUsername(compte)));
            }
            assertThat(mvc.perform(requete).andReturn().getResponse().getStatus()).as("/error pour " + compte)
                    .isNotIn(CNX, INTERDIT);
        }
    }

    @Test
    void chaque_controleur_figure_dans_le_tableau() throws Exception {
        Set<String> controleurs = routes.getHandlerMethods().values().stream()
                .map(h -> h.getBeanType())
                .filter(type -> type.getPackageName().equals("com.assurflow.web"))
                .map(Class::getSimpleName)
                .collect(Collectors.toCollection(TreeSet::new));

        Set<String> couverts = new TreeSet<>();
        couverts.add(controleurDe("/error"));
        for (Arguments a : tableau().toList()) {
            couverts.add(controleurDe((String) a.get()[0]));
        }

        assertThat(controleurs).isNotEmpty();
        assertThat(couverts).as("contrôleurs couverts").containsAll(controleurs);
    }

    private String controleurDe(String url) throws Exception {
        MockHttpServletRequest requete = new MockHttpServletRequest("GET", url);
        HandlerExecutionChain chaine = routes.getHandler(requete);
        assertThat(chaine).as("route " + url).isNotNull();
        return ((HandlerMethod) chaine.getHandler()).getBeanType().getSimpleName();
    }

}
