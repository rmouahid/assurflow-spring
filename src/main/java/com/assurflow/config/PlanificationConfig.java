package com.assurflow.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Active les tâches planifiées ({@code @Scheduled}) : aujourd'hui, l'expiration des contrats échus
 * (document de conception, section 7.2).
 */
@Configuration
@EnableScheduling
public class PlanificationConfig {
}
