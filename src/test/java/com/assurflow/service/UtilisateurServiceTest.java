package com.assurflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.assurflow.model.Role;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.UtilisateurRepository;
import com.assurflow.web.form.UtilisateurAdminForm;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class UtilisateurServiceTest {

    private static final long ADMIN = 1L;

    private UtilisateurRepository utilisateurs;
    private UtilisateurService service;

    @BeforeEach
    void preparer() {
        utilisateurs = mock(UtilisateurRepository.class);
        when(utilisateurs.save(any())).thenAnswer(i -> i.getArgument(0));
        service = new UtilisateurService(utilisateurs, new BCryptPasswordEncoder(4));
    }

    private Utilisateur compte(long id, Role role) {
        Utilisateur u = new Utilisateur();
        u.setId(id);
        u.setRole(role);
        u.setActif(true);
        when(utilisateurs.findById(id)).thenReturn(Optional.of(u));
        return u;
    }

    private static UtilisateurAdminForm form(String role) {
        UtilisateurAdminForm f = new UtilisateurAdminForm();
        f.setEmail(" Nouvel.Agent@AssurFlow.fr ");
        f.setNom("Durand");
        f.setPrenom("Paul");
        f.setRole(role);
        f.setMotDePasse("Agent1234");
        return f;
    }

    @Test
    void unAdminNePeutPasSeDesactiver() {
        Utilisateur moi = compte(ADMIN, Role.ADMIN);
        assertThatThrownBy(() -> service.desactiver(ADMIN, ADMIN))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Vous ne pouvez pas désactiver votre propre compte.");
        assertThat(moi.isActif()).isTrue();
    }

    @Test
    void unAdminNePeutPasSeRetirerLeRoleAdmin() {
        Utilisateur moi = compte(ADMIN, Role.ADMIN);
        assertThatThrownBy(() -> service.changerRole(ADMIN, ADMIN, Role.AGENT))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Vous ne pouvez pas modifier votre propre rôle.");
        assertThat(moi.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void desactiverEtChangerLeRoleDUnAutreCompte() {
        Utilisateur agent = compte(5L, Role.AGENT);
        service.desactiver(ADMIN, 5L);
        assertThat(agent.isActif()).isFalse();
        service.changerRole(ADMIN, 5L, Role.ADMIN);
        assertThat(agent.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void leRoleDUnClientNeChangePas() {
        compte(8L, Role.CLIENT);
        assertThatThrownBy(() -> service.changerRole(ADMIN, 8L, Role.AGENT))
                .hasMessage("Le rôle d'un client ne peut pas être modifié.");
    }

    @Test
    void creationDUnAgentActifAvecEmailNormalise() {
        Utilisateur u = service.creer(form("AGENT"));
        assertThat(u.getEmail()).isEqualTo("nouvel.agent@assurflow.fr");
        assertThat(u.getRole()).isEqualTo(Role.AGENT);
        assertThat(u.isActif()).isTrue();
        assertThat(u.getMotDePasseHash()).startsWith("$2a$");
    }

    @Test
    void pasDeCompteClientIci() {
        assertThatThrownBy(() -> service.creer(form("CLIENT"))).hasMessage("Le rôle choisi n'est pas valide.");
    }

    @Test
    void emailDejaUtilise() {
        when(utilisateurs.existsByEmailIgnoreCase("nouvel.agent@assurflow.fr")).thenReturn(true);
        assertThatThrownBy(() -> service.creer(form("AGENT")))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Un compte existe déjà avec cet e-mail.");
        verify(utilisateurs, never()).save(any());
    }
}
