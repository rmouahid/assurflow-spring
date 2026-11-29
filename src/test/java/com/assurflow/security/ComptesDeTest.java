package com.assurflow.security;

import com.assurflow.config.SecurityConfig;
import com.assurflow.model.Role;
import java.util.Map;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Configuration de sécurité pour les tests {@code @WebMvcTest} : la vraie {@link SecurityConfig}
 * avec un {@link UserDetailsService} en mémoire, sans base de données.
 */
@TestConfiguration
@Import(SecurityConfig.class)
public class ComptesDeTest {

    public static final String MOT_DE_PASSE = "Secret123";

    public static CompteUtilisateur compte(Role role) {
        return new CompteUtilisateur(id(role), "Prénom", "Nom", role,
                role == Role.CLIENT ? 10L : null, role.name().toLowerCase() + "@test.fr", HASH, true);
    }

    private static final String HASH = new BCryptPasswordEncoder(4).encode(MOT_DE_PASSE);

    private static long id(Role role) {
        return role.ordinal() + 1L;
    }

    @Bean
    public UserDetailsService comptesEnMemoire() {
        CompteUtilisateur desactive = new CompteUtilisateur(9L, "Inactif", "Nom", Role.AGENT, null,
                "inactif@test.fr", HASH, false);
        Map<String, CompteUtilisateur> comptes = Map.of(
                "client@test.fr", compte(Role.CLIENT),
                "agent@test.fr", compte(Role.AGENT),
                "admin@test.fr", compte(Role.ADMIN),
                "inactif@test.fr", desactive);
        return email -> {
            CompteUtilisateur c = comptes.get(email.toLowerCase());
            if (c == null) {
                throw new UsernameNotFoundException("inconnu");
            }
            return c;
        };
    }
}
