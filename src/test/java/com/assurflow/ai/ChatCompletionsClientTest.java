package com.assurflow.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import org.junit.jupiter.api.Test;

class ChatCompletionsClientTest {

    private record Requete(String methode, String autorisation, String type, JsonNode corps) {
    }

    @Test
    void leResultatDeLOutilEstRenvoyeAuFournisseurAvecSonIdentifiant() throws Exception {
        ObjectMapper json = new ObjectMapper();
        var requetes = new LinkedBlockingQueue<Requete>();
        HttpServer serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serveur.createContext("/openai/v1/chat/completions", echange -> {
            try (echange) {
                JsonNode corps = json.readTree(echange.getRequestBody());
                requetes.add(new Requete(echange.getRequestMethod(),
                        echange.getRequestHeaders().getFirst("Authorization"),
                        echange.getRequestHeaders().getFirst("Content-Type"), corps));
                String reponse = corps.path("messages").size() == 2 ? """
                        {"choices":[{"message":{"content":null,"tool_calls":[
                          {"id":"appel-1","type":"function","function":{"name":"mes_contrats","arguments":"{}"}}
                        ]}}]}
                        """ : """
                        {"choices":[{"message":{"content":"Vous avez un contrat actif."}}]}
                        """;
                byte[] octets = reponse.getBytes(StandardCharsets.UTF_8);
                echange.getResponseHeaders().set("Content-Type", "application/json");
                echange.sendResponseHeaders(200, octets.length);
                echange.getResponseBody().write(octets);
            }
        });
        serveur.start();
        try {
            String adresse = "http://127.0.0.1:" + serveur.getAddress().getPort() + "/openai/v1/";
            LlmClient client = new ChatCompletionsClient(adresse, "cle-factice", "modele-test");
            String consigne = "Répondez en français.";
            LlmMessage question = LlmMessage.utilisateur("Quels sont mes contrats ?");
            List<OutilDefinition> outils = List.of(new OutilDefinition("mes_contrats", "Liste les contrats",
                    "{\"type\":\"object\",\"properties\":{}}"));

            LlmReponse appel = client.envoyer(consigne, List.of(question), outils);
            assertThat(appel.appels()).containsExactly(new AppelOutil("appel-1", "mes_contrats", "{}"));

            String resultat = "[{\"numero\":\"CTR-001\",\"statut\":\"ACTIF\"}]";
            LlmReponse reponse = client.envoyer(consigne, List.of(question,
                    LlmMessage.assistant(appel.texte(), appel.appels()),
                    LlmMessage.resultatOutil("appel-1", resultat)), outils);
            assertThat(reponse.texte()).isEqualTo("Vous avez un contrat actif.");
            assertThat(reponse.appels()).isEmpty();

            assertThat(requetes).hasSize(2);
            Requete initiale = requetes.remove();
            assertThat(initiale.methode()).isEqualTo("POST");
            assertThat(initiale.autorisation()).isEqualTo("Bearer cle-factice");
            assertThat(initiale.type()).isEqualTo("application/json");
            assertThat(initiale.corps().toString()).doesNotContain("cle-factice");
            assertThat(initiale.corps().at("/model").asText()).isEqualTo("modele-test");
            assertThat(initiale.corps().at("/messages/0/role").asText()).isEqualTo("system");
            assertThat(initiale.corps().at("/messages/0/content").asText()).isEqualTo(consigne);
            assertThat(initiale.corps().at("/messages/1/role").asText()).isEqualTo("user");
            assertThat(initiale.corps().at("/messages/1/content").asText()).isEqualTo(question.contenu());
            assertThat(initiale.corps().at("/tools/0/function/name").asText()).isEqualTo("mes_contrats");
            assertThat(initiale.corps().at("/tools/0/function/parameters").isObject()).isTrue();

            JsonNode suite = requetes.remove().corps().path("messages");
            assertThat(suite.size()).isEqualTo(4);
            assertThat(suite.at("/2/role").asText()).isEqualTo("assistant");
            assertThat(suite.at("/2/tool_calls/0/id").asText()).isEqualTo("appel-1");
            assertThat(suite.at("/2/tool_calls/0/function/arguments").asText()).isEqualTo("{}");
            assertThat(suite.at("/3/role").asText()).isEqualTo("tool");
            assertThat(suite.at("/3/tool_call_id").asText()).isEqualTo("appel-1");
            assertThat(suite.at("/3/content").asText()).isEqualTo(resultat);
        } finally {
            serveur.stop(0);
        }
    }
}
