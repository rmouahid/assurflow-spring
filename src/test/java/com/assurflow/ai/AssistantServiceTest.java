package com.assurflow.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.assurflow.model.Client;
import com.assurflow.model.Contrat;
import com.assurflow.model.MessageIA;
import com.assurflow.model.RoleMessage;
import com.assurflow.repository.ClientRepository;
import com.assurflow.repository.ContratRepository;
import com.assurflow.repository.MessageIARepository;
import com.assurflow.service.CatalogueService;
import com.assurflow.service.ContratService;
import com.assurflow.service.RegleMetierException;
import com.assurflow.service.SinistreService;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class AssistantServiceTest {

    private static final Long CLIENT = 10L;
    private static final Long AUTRE_CLIENT = 20L;
    private static final PageRequest CONTEXTE = PageRequest.ofSize(9);

    private final LlmClient llm = mock(LlmClient.class);
    private final MessageIARepository messages = mock(MessageIARepository.class);
    private final ClientRepository clients = mock(ClientRepository.class);
    private final ContratRepository contrats = mock(ContratRepository.class);
    private final OutilsAssistant outils = new OutilsAssistant(
            new ContratService(contrats, null, clients, null, null, null, null),
            mock(SinistreService.class), mock(CatalogueService.class));
    private final AssistantService assistant = new AssistantService(llm, messages, clients, outils, new TransactionsDeTest());

    @BeforeEach
    void clientConnecte() {
        Client client = new Client();
        client.setId(CLIENT);
        when(clients.findById(CLIENT)).thenAnswer(invocation -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isTrue();
            return Optional.of(client);
        });
    }

    @Test
    void leContratDUnAutreClientEstIntrouvable() {
        Contrat contratExterne = new Contrat();
        contratExterne.setNumero("CTR-EXTERNE");
        when(contrats.findByNumeroAndClientId("CTR-EXTERNE", AUTRE_CLIENT)).thenReturn(Optional.of(contratExterne));

        AppelOutil appel = new AppelOutil("appel-1", "garanties_du_contrat", "{\"numero\":\"CTR-EXTERNE\"}");
        when(llm.envoyer(any(), anyList(), anyList()))
                .thenAnswer(invocation -> {
                    assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
                    return new LlmReponse(null, List.of(appel));
                })
                .thenAnswer(invocation -> {
                    assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
                    List<LlmMessage> conversation = invocation.getArgument(1);
                    assertThat(conversation.getLast())
                            .isEqualTo(LlmMessage.resultatOutil("appel-1", "{\"erreur\":\"introuvable\"}"));
                    return new LlmReponse("Ce contrat est introuvable.", List.of());
                });

        assertThat(assistant.repondre(CLIENT, "Quelles sont les garanties de ce contrat ?"))
                .isEqualTo("Ce contrat est introuvable.");
        verify(contrats).findByNumeroAndClientId("CTR-EXTERNE", CLIENT);
    }

    @Test
    void laVingtiemeQuestionCompteeBloqueLeProchainEnvoi() {
        when(messages.countByClientIdAndRoleAndDateCreationGreaterThanEqual(eq(CLIENT),
                eq(RoleMessage.UTILISATEUR), any())).thenReturn(20L);

        assertThatThrownBy(() -> assistant.repondre(CLIENT, "Bonjour"))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Vous avez atteint la limite de 20 messages par heure.");
        verifyNoInteractions(llm);
        verify(messages).countByClientIdAndRoleAndDateCreationGreaterThanEqual(eq(CLIENT),
                eq(RoleMessage.UTILISATEUR), any());
        verifyNoMoreInteractions(messages);
    }

    @Test
    void leQuotaEstReverifieAvantEnregistrement() {
        when(messages.countByClientIdAndRoleAndDateCreationGreaterThanEqual(eq(CLIENT),
                eq(RoleMessage.UTILISATEUR), any())).thenReturn(19L, 20L);
        when(llm.envoyer(any(), anyList(), anyList())).thenReturn(new LlmReponse("Réponse", List.of()));

        assertThatThrownBy(() -> assistant.repondre(CLIENT, "Bonjour"))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage(AssistantService.LIMITE_ATTEINTE);
        verify(llm).envoyer(any(), anyList(), anyList());
        verify(messages, times(2)).countByClientIdAndRoleAndDateCreationGreaterThanEqual(eq(CLIENT),
                eq(RoleMessage.UTILISATEUR), any());
        verify(messages, never()).saveAll(anyList());
    }

    @Test
    void unEchecDuFournisseurNeLaisseAucunMessage() {
        when(llm.envoyer(any(), anyList(), anyList())).thenThrow(new LlmIndisponibleException("Indisponible"));

        assertThatThrownBy(() -> assistant.repondre(CLIENT, "Bonjour"))
                .isInstanceOf(LlmIndisponibleException.class);
        verify(messages, never()).saveAll(anyList());

        doReturn(new LlmReponse("Réponse", List.of())).when(llm).envoyer(any(), anyList(), anyList());
        assertThat(assistant.repondre(CLIENT, "Nouvel essai")).isEqualTo("Réponse");
    }

    @Test
    void seulsLesNeufDerniersMessagesEtLaQuestionSontTransmisDansLOrdre() {
        List<MessageIA> historique = IntStream.iterate(14, i -> i - 1).limit(14)
                .mapToObj(i -> {
                    MessageIA message = new MessageIA();
                    message.setRole(i % 2 == 0 ? RoleMessage.ASSISTANT : RoleMessage.UTILISATEUR);
                    message.setContenu("Message " + i);
                    return message;
                }).toList();
        when(messages.findByClientIdOrderByDateCreationDescIdDesc(eq(CLIENT), any()))
                .thenAnswer(invocation -> {
                    assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isTrue();
                    assertThat(TransactionSynchronizationManager.isCurrentTransactionReadOnly()).isTrue();
                    PageRequest page = invocation.getArgument(1);
                    return historique.subList(0, page.getPageSize());
                });
        when(llm.envoyer(any(), anyList(), anyList())).thenAnswer(invocation -> {
            String consigne = invocation.getArgument(0);
            assertThat(consigne).contains("Comment déclarer un sinistre");
            List<LlmMessage> conversation = invocation.getArgument(1);
            assertThat(conversation).extracting(LlmMessage::contenu).containsExactly(
                    "Message 6", "Message 7", "Message 8", "Message 9", "Message 10",
                    "Message 11", "Message 12", "Message 13", "Message 14", "Nouvelle question");
            List<OutilDefinition> definitions = invocation.getArgument(2);
            assertThat(definitions).extracting(OutilDefinition::nom).containsExactly(
                    "mes_contrats", "garanties_du_contrat", "catalogue_garanties",
                    "mes_sinistres", "statut_sinistre", "pieces_requises");
            return new LlmReponse("Réponse", List.of());
        });

        when(messages.saveAll(anyList())).thenAnswer(invocation -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isTrue();
            assertThat(TransactionSynchronizationManager.isCurrentTransactionReadOnly()).isFalse();
            return invocation.getArgument(0);
        });

        assertThat(assistant.repondre(CLIENT, "Nouvelle question")).isEqualTo("Réponse");
        verify(messages).findByClientIdOrderByDateCreationDescIdDesc(CLIENT, CONTEXTE);
        verify(messages).saveAll(org.mockito.ArgumentMatchers.<List<MessageIA>>argThat(echange ->
                echange.size() == 2
                        && echange.getFirst().getRole() == RoleMessage.UTILISATEUR
                        && echange.getFirst().getContenu().equals("Nouvelle question")
                        && echange.getLast().getRole() == RoleMessage.ASSISTANT
                        && echange.getLast().getContenu().equals("Réponse")
                        && echange.stream().allMatch(message -> message.getClient().getId().equals(CLIENT))));
    }

    /** Reproduit les frontières transactionnelles Spring sans accès à une base. */
    private static final class TransactionsDeTest extends AbstractPlatformTransactionManager {
        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
        }

        @Override
        protected void doCommit(DefaultTransactionStatus statut) {
        }

        @Override
        protected void doRollback(DefaultTransactionStatus statut) {
        }
    }
}
