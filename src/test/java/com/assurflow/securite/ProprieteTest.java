package com.assurflow.securite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.assurflow.model.Paiement;
import com.assurflow.service.PaiementService;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Anti-objectif du projet : aucune page ne révèle les données d'un autre client (conception,
 * sections 2 et 5.3). Connecté comme client A ({@code client1}), le contrat, le sinistre, les
 * paiements et la pièce justificative du client B ({@code client2}) donnent 404, exactement comme
 * un élément inexistant ; ses propres données donnent 200.
 *
 * <p>Comptes réels des données de démo, chargés par le vrai {@code CompteUserDetailsService}.
 */
@SpringBootTest(properties = {
        "assurflow.planification.active=false",
        "assurflow.upload-dir=${java.io.tmpdir}/assurflow-tests-securite",
        "assurflow.ai.api-key="})
@AutoConfigureMockMvc
@Import(BaseDeTest.class)
@Testcontainers(disabledWithoutDocker = true)
@WithUserDetails("client1@assurflow.fr")
class ProprieteTest {

    private static final String CLIENT_A = "client1@assurflow.fr";
    private static final String CLIENT_B = "client2@assurflow.fr";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Value("${assurflow.upload-dir}")
    private Path dossierPieces;

    private Donnees a;
    private Donnees b;

    /** Premier contrat, sinistre, échéance et pièce d'un client. */
    private record Donnees(long contrat, long sinistre, long paiement, long piece) {
    }

    @BeforeEach
    void donnees() throws Exception {
        a = donneesDe(CLIENT_A);
        b = donneesDe(CLIENT_B);
    }

    @Test
    void contrat_d_un_autre_client_404() throws Exception {
        mvc.perform(get("/client/contrats/" + b.contrat())).andExpect(status().isNotFound());
        mvc.perform(get("/client/contrats/" + a.contrat())).andExpect(status().isOk());
    }

    @Test
    void sinistre_d_un_autre_client_404() throws Exception {
        mvc.perform(get("/client/sinistres/" + b.sinistre())).andExpect(status().isNotFound());
        mvc.perform(get("/client/sinistres/" + a.sinistre())).andExpect(status().isOk());
    }

    @Test
    void paiements_du_contrat_d_un_autre_client_404() throws Exception {
        mvc.perform(get("/client/paiements").param("contrat", String.valueOf(b.contrat())))
                .andExpect(status().isNotFound());
        mvc.perform(get("/client/paiements").param("contrat", String.valueOf(a.contrat())))
                .andExpect(status().isOk());
    }

    @Test
    void la_liste_des_paiements_ne_montre_que_ceux_du_client() throws Exception {
        PaiementService.ResumeClient resume = (PaiementService.ResumeClient) mvc.perform(get("/client/paiements"))
                .andExpect(status().isOk()).andReturn().getModelAndView().getModel().get("resume");
        assertThat(resume.historique()).extracting(Paiement::getId).contains(a.paiement()).doesNotContain(b.paiement());
        assertThat(resume.historique()).allSatisfy(p -> assertThat(p.getContrat().getClient().getId())
                .isEqualTo(clientId(CLIENT_A)));
    }

    @Test
    void piece_d_un_autre_client_404() throws Exception {
        mvc.perform(get("/fichiers/" + b.piece())).andExpect(status().isNotFound());
        mvc.perform(get("/pieces/" + b.piece())).andExpect(status().isNotFound());
        mvc.perform(get("/fichiers/" + a.piece())).andExpect(status().isOk());
    }

    @Test
    void element_inexistant_meme_reponse_404() throws Exception {
        mvc.perform(get("/client/contrats/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/client/sinistres/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/fichiers/999999")).andExpect(status().isNotFound());
    }

    private long clientId(String email) {
        return jdbc.queryForObject("select cl.id from client cl join utilisateur u on u.id = cl.utilisateur_id"
                + " where u.email = ?", Long.class, email);
    }

    private Donnees donneesDe(String email) throws Exception {
        long client = clientId(email);
        long contrat = jdbc.queryForObject("select min(id) from contrat where client_id = ?", Long.class, client);
        long sinistre = jdbc.queryForObject("select min(s.id) from sinistre s join contrat c on c.id = s.contrat_id"
                + " where c.client_id = ?", Long.class, client);
        long paiement = jdbc.queryForObject("select min(p.id) from paiement p join contrat c on c.id = p.contrat_id"
                + " where c.client_id = ?", Long.class, client);
        return new Donnees(contrat, sinistre, paiement, piece(sinistre, email));
    }

    /** Pièce PDF déposée sur le sinistre (les données de démo n'en ont pas), créée une seule fois. */
    private long piece(long sinistre, String email) throws Exception {
        String nom = "test-" + email.substring(0, email.indexOf('@'));
        Long existante = jdbc.query("select id from piece_justificative where chemin_stockage = ?",
                rs -> rs.next() ? rs.getLong(1) : null, nom);
        if (existante != null) {
            return existante;
        }
        Files.createDirectories(dossierPieces);
        Files.write(dossierPieces.resolve(nom), "%PDF-1.4 test".getBytes());
        return jdbc.queryForObject("insert into piece_justificative (sinistre_id, nom_original, chemin_stockage,"
                + " type_mime, taille) values (?, ?, ?, 'application/pdf', 13) returning id", Long.class,
                sinistre, nom + ".pdf", nom);
    }
}
