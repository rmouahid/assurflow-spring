package com.assurflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.assurflow.model.Client;
import com.assurflow.model.Role;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.ClientRepository;
import com.assurflow.repository.UtilisateurRepository;
import com.assurflow.web.form.InscriptionForm;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class CompteServiceTest {

    private UtilisateurRepository utilisateurs;
    private ClientRepository clients;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private CompteService service;

    @BeforeEach
    void preparer() {
        utilisateurs = mock(UtilisateurRepository.class);
        clients = mock(ClientRepository.class);
        NumerotationService numerotation = mock(NumerotationService.class);
        when(numerotation.prochainNumeroClient()).thenReturn("CLI-000042");
        when(utilisateurs.save(any())).thenAnswer(i -> i.getArgument(0));
        when(clients.save(any())).thenAnswer(i -> i.getArgument(0));
        service = new CompteService(utilisateurs, clients, encoder, numerotation);
    }

    private static InscriptionForm form() {
        InscriptionForm f = new InscriptionForm();
        f.setEmail("  Lea.MARTIN@Exemple.fr ");
        f.setMotDePasse("Secret123");
        f.setConfirmation("Secret123");
        f.setNom(" Martin ");
        f.setPrenom("Léa");
        f.setTelephone("  ");
        f.setAdresse("3 rue des Écoles");
        f.setCodePostal("95000");
        f.setVille("Cergy");
        f.setDateNaissance(LocalDate.of(1995, 4, 2));
        return f;
    }

    @Test
    void inscriptionNormaliseLEmailEtHacheLeMotDePasse() {
        Client client = service.inscrireClient(form());

        ArgumentCaptor<Utilisateur> u = ArgumentCaptor.forClass(Utilisateur.class);
        verify(utilisateurs).save(u.capture());
        assertThat(u.getValue().getEmail()).isEqualTo("lea.martin@exemple.fr");
        assertThat(u.getValue().getMotDePasseHash()).isNotEqualTo("Secret123").startsWith("$2a$");
        assertThat(encoder.matches("Secret123", u.getValue().getMotDePasseHash())).isTrue();
        assertThat(u.getValue().getRole()).isEqualTo(Role.CLIENT);
        assertThat(u.getValue().isActif()).isTrue();
        assertThat(u.getValue().getNom()).isEqualTo("Martin");
        assertThat(u.getValue().getTelephone()).isNull();
        assertThat(client.getNumeroClient()).isEqualTo("CLI-000042");
        assertThat(client.getUtilisateur()).isSameAs(u.getValue());
    }

    @Test
    void emailDejaPrisMemeEnMajuscules() {
        when(utilisateurs.existsByEmailIgnoreCase("lea.martin@exemple.fr")).thenReturn(true);

        assertThat(service.emailExiste("LEA.MARTIN@exemple.fr")).isTrue();
        assertThatThrownBy(() -> service.inscrireClient(form()))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Un compte existe déjà avec cet e-mail.");
        verify(utilisateurs, never()).save(any());
    }
}
