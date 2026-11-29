package com.assurflow.config;

import com.assurflow.security.ConnexionEchecHandler;
import com.assurflow.security.CsrfDepotPieces;
import com.assurflow.security.RoleSuccessHandler;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;

/**
 * Authentification par formulaire et contrôle d'accès par espace, avec le comportement des filtres
 * de la version J2EE : {@code /client/**} pour les clients, {@code /agent/**} pour les agents et
 * les administrateurs, {@code /admin/**} pour les administrateurs.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        // Coût 10 : celui des hashs jBCrypt des comptes de démo.
        return new BCryptPasswordEncoder(10);
    }

    /**
     * Contrôles d'état après le mot de passe : un compte désactivé avec un mauvais mot de passe
     * reçoit « E-mail ou mot de passe incorrect. », comme en J2EE.
     */
    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService comptes, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(comptes);
        provider.setPasswordEncoder(encoder);
        provider.setPreAuthenticationChecks(compte -> { });
        provider.setPostAuthenticationChecks(new AccountStatusUserDetailsChecker());
        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AuthenticationManager authenticationManager)
            throws Exception {
        HttpSessionRequestCache requestCache = new HttpSessionRequestCache();
        // Retour sur l'URL demandée telle quelle, sans le paramètre « ?continue ».
        requestCache.setMatchingRequestParameterName(null);

        http.authenticationManager(authenticationManager)
                .csrf(csrf -> csrf.csrfTokenRequestHandler(new CsrfDepotPieces()))
                .requestCache(cache -> cache.requestCache(requestCache))
                .authorizeHttpRequests(auth -> auth
                        // Rendu des JSP (forward) et pages d'erreur : déjà contrôlés à la requête d'origine.
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.INCLUDE,
                                DispatcherType.ERROR).permitAll()
                        .requestMatchers("/", "/connexion", "/inscription", "/assets/**", "/error").permitAll()
                        .requestMatchers("/client/**").hasRole("CLIENT")
                        .requestMatchers("/agent/**").hasAnyRole("AGENT", "ADMIN")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/connexion")
                        .loginProcessingUrl("/connexion")
                        .usernameParameter("email")
                        .passwordParameter("motDePasse")
                        .successHandler(new RoleSuccessHandler(requestCache))
                        .failureHandler(new ConnexionEchecHandler()))
                .logout(logout -> logout
                        .logoutUrl("/deconnexion")
                        .logoutSuccessUrl("/connexion?deconnecte"));
        return http.build();
    }
}
