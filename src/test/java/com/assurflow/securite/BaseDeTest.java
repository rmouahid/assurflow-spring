package com.assurflow.securite;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Vraie base PostgreSQL 16 pour les tests de sécurité, démarrée dans Docker le temps des tests :
 * Flyway y applique les migrations, données de démo comprises. Le contexte Spring, et donc le
 * conteneur, est partagé par toutes les classes qui importent cette configuration.
 *
 * <p>Sans Docker, ces classes sont ignorées ({@code @Testcontainers(disabledWithoutDocker = true)}) ;
 * la CI GitHub Actions dispose de Docker et les exécute.
 */
@TestConfiguration(proxyBeanMethods = false)
public class BaseDeTest {

    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgres() {
        return new PostgreSQLContainer<>("postgres:16-alpine");
    }
}
