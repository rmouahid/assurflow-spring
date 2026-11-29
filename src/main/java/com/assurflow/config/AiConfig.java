package com.assurflow.config;

import com.assurflow.ai.ChatCompletionsClient;
import com.assurflow.ai.LlmClient;
import com.assurflow.ai.LlmNonConfigure;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Fournisseur partagé par les services qui utilisent un modèle de langage. */
@Configuration
public class AiConfig {

    @Bean
    public LlmClient llmClient(@Value("${assurflow.ai.api-key}") String cle,
                               @Value("${assurflow.ai.model}") String modele,
                               @Value("${assurflow.ai.base-url}") String urlDeBase) {
        if (cle.isBlank() || modele.isBlank() || urlDeBase.isBlank()) {
            return new LlmNonConfigure();
        }
        return new ChatCompletionsClient(urlDeBase.strip(), cle.strip(), modele.strip());
    }
}
