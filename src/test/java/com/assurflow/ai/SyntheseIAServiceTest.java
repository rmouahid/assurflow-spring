package com.assurflow.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.assurflow.model.StatutContrat;
import com.assurflow.service.stats.PointMensuel;
import com.assurflow.service.stats.TableauAdmin;
import com.assurflow.service.stats.TableauAgent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;

class SyntheseIAServiceTest {

    @Test
    void envoie_et_journalise_uniquement_des_agregats_sans_donnees_personnelles() {
        String libellePrive = "Alice Martin alice@example.fr CLI-1 CTR-2 SIN-3 PAY-4";
        TableauAdmin tableau = tableau(Map.of(libellePrive, 2L));
        LlmClient client = mock(LlmClient.class);
        when(client.envoyer(anyString(), anyList(), anyList()))
                .thenReturn(new LlmReponse("  Les revenus progressent.  ", List.of()));

        Logger journal = (Logger) LoggerFactory.getLogger(SyntheseIAService.class);
        Level niveauInitial = journal.getLevel();
        ListAppender<ILoggingEvent> messages = new ListAppender<>();
        messages.start();
        journal.addAppender(messages);
        journal.setLevel(Level.DEBUG);
        try {
            assertThat(new SyntheseIAService(client).analyser(tableau)).isEqualTo("Les revenus progressent.");

            ArgumentCaptor<String> consigne = ArgumentCaptor.forClass(String.class);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<LlmMessage>> conversation = ArgumentCaptor.forClass(List.class);
            verify(client).envoyer(consigne.capture(), conversation.capture(), eq(List.of()));
            assertThat(conversation.getValue()).hasSize(1);
            LlmMessage message = conversation.getValue().getFirst();
            assertThat(message.role()).isEqualTo(LlmMessage.Role.UTILISATEUR);
            assertThat(message.contenu()).contains("01/01/2026", "31/01/2026", "ACTIF 3",
                    "janvier 2026", "100,00 €", "25,0 %", "non calculable");
            assertThat(consigne.getValue()).contains("en français", "3 à 5 paragraphes", "points d'attention");
            assertThat(messages.list).singleElement().satisfies(evenement -> {
                assertThat(evenement.getLevel()).isEqualTo(Level.DEBUG);
                assertThat(evenement.getFormattedMessage()).contains(consigne.getValue(), message.contenu())
                        .doesNotContain("Alice Martin", "@", "CLI-", "CTR-", "SIN-", "PAY-");
            });
        } finally {
            journal.detachAppender(messages);
            journal.setLevel(niveauInitial);
            messages.stop();
        }
    }

    @Test
    void configuration_et_reponse_vide() {
        assertThat(new SyntheseIAService(new LlmNonConfigure()).estConfigure()).isFalse();
        SyntheseIAService syntheses = new SyntheseIAService(
                (consigne, messages, outils) -> new LlmReponse(" ", List.of()));
        assertThat(syntheses.estConfigure()).isTrue();
        assertThat(syntheses.analyser(tableau(Map.of()))).isEqualTo(SyntheseIAService.SANS_REPONSE);
    }

    private static TableauAdmin tableau(Map<String, Long> clientsParType) {
        var point = new PointMensuel(YearMonth.of(2026, 1), new BigDecimal("100.00"));
        var activite = new TableauAgent(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31),
                5, 1, 3, 0, Map.of(StatutContrat.ACTIF, 3L), List.of(), Map.of(), Map.of(), clientsParType);
        return new TableauAdmin(activite, point.valeur(), BigDecimal.TEN, BigDecimal.ZERO,
                List.of(point), BigDecimal.ZERO, new BigDecimal("0.250"), null, null, null);
    }
}
