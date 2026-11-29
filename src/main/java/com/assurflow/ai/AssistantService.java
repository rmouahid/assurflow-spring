package com.assurflow.ai;

import com.assurflow.model.Client;
import com.assurflow.model.MessageIA;
import com.assurflow.model.RoleMessage;
import com.assurflow.repository.ClientRepository;
import com.assurflow.repository.MessageIARepository;
import com.assurflow.service.ContratService;
import com.assurflow.service.IntrouvableException;
import com.assurflow.service.RegleMetierException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Assistant du client (document de conception, section 8) : reçoit une question, laisse le
 * modèle appeler les outils de {@link OutilsAssistant} pour le client de la session, puis
 * enregistre la question et la réponse dans l'historique ({@link MessageIA}).
 *
 * <p>Coût maîtrisé : 20 questions par client et par heure, contexte limité aux 10 derniers
 * messages (question comprise), 5 tours d'outils au plus par question.
 */
@Service
public class AssistantService {

    public static final int LIMITE_PAR_HEURE = 20;
    public static final int MESSAGES_CONTEXTE = 10;
    public static final int TOURS_OUTILS_MAX = 5;
    public static final int QUESTION_MAX = 1000;
    /** Messages affichés sur la page de discussion. */
    public static final int HISTORIQUE_AFFICHE = 50;

    static final String LIMITE_ATTEINTE = "Vous avez atteint la limite de 20 messages par heure.";
    public static final String QUESTION_VIDE = "Écrivez votre question.";
    public static final String QUESTION_TROP_LONGUE = "La question ne doit pas dépasser 1000 caractères.";
    static final String SANS_REPONSE =
            "Je n'ai pas pu formuler de réponse. Pouvez-vous reformuler votre question ?";

    private static final String RESSOURCE_CONSIGNE = "/ai/consigne-systeme.txt";

    private final LlmClient llm;
    private final MessageIARepository messages;
    private final ClientRepository clients;
    private final OutilsAssistant outils;
    private final TransactionTemplate lecture;
    private final TransactionTemplate ecriture;
    private final ConcurrentHashMap<Long, VerrouClient> verrous = new ConcurrentHashMap<>();
    private final Clock horloge;
    private final String consigne;

    public AssistantService(LlmClient llm, MessageIARepository messages, ClientRepository clients,
                            OutilsAssistant outils, PlatformTransactionManager transactions) {
        this.llm = llm;
        this.messages = messages;
        this.clients = clients;
        this.outils = outils;
        this.lecture = new TransactionTemplate(transactions);
        this.lecture.setReadOnly(true);
        this.ecriture = new TransactionTemplate(transactions);
        this.horloge = Clock.systemDefaultZone();
        this.consigne = consigneSysteme();
    }

    /** Faux quand {@code AI_API_KEY} ou {@code AI_MODEL} manque : la page l'annonce dès l'affichage. */
    public boolean estConfigure() {
        return !(llm instanceof LlmNonConfigure);
    }

    /** Les 50 derniers messages du client, du plus ancien au plus récent. */
    @Transactional(readOnly = true)
    public List<MessageIA> historique(Long clientId) {
        return derniers(Objects.requireNonNull(clientId), HISTORIQUE_AFFICHE);
    }

    /**
     * Répond à la question du client {@code clientId} et enregistre l'échange. Rien n'est
     * enregistré si la question est refusée ou si le modèle ne répond pas : une question
     * sans réponse ne reste pas dans l'historique et ne compte pas dans la limite.
     *
     * <p>Le déploiement sur une seule instance permet de sérialiser les envois par client avec
     * un verrou en mémoire, partagé par les requêtes en cours ou en attente. Les transactions
     * de lecture et d'écriture sont courtes et le fournisseur est appelé en dehors de celles-ci.
     *
     * @param clientId client de la session, jamais une valeur venue de la requête
     * @return le texte de la réponse
     * @throws RegleMetierException     question vide, trop longue, ou limite horaire atteinte
     * @throws LlmIndisponibleException assistant non configuré ou fournisseur injoignable
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public String repondre(Long clientId, String question) {
        Objects.requireNonNull(clientId);
        String texte = verifierQuestion(question);
        VerrouClient verrou = verrous.compute(clientId, (id, courant) -> {
            VerrouClient utilise = courant == null ? new VerrouClient() : courant;
            utilise.utilisations++;
            return utilise;
        });
        verrou.exclusion.lock();
        try {
            LocalDateTime posee = LocalDateTime.now(horloge);
            List<LlmMessage> conversation = lecture.execute(statut -> {
                trouverClient(clientId);
                verifierQuota(clientId, posee);
                return conversation(clientId, texte);
            });

            String reponse = dialoguer(clientId, conversation);
            ecriture.executeWithoutResult(statut -> {
                LocalDateTime maintenant = LocalDateTime.now(horloge);
                verifierQuota(clientId, maintenant);
                Client client = trouverClient(clientId);
                messages.saveAll(List.of(message(client, RoleMessage.UTILISATEUR, texte, posee),
                        message(client, RoleMessage.ASSISTANT, reponse, maintenant)));
            });
            return reponse;
        } finally {
            verrou.exclusion.unlock();
            verrous.computeIfPresent(clientId, (id, courant) -> --courant.utilisations == 0 ? null : courant);
        }
    }

    private Client trouverClient(Long clientId) {
        return clients.findById(clientId)
                .orElseThrow(() -> new IntrouvableException(ContratService.CLIENT_INTROUVABLE));
    }

    private void verifierQuota(Long clientId, LocalDateTime maintenant) {
        if (messages.countByClientIdAndRoleAndDateCreationGreaterThanEqual(
                clientId, RoleMessage.UTILISATEUR, maintenant.minusHours(1)) >= LIMITE_PAR_HEURE) {
            throw new RegleMetierException(LIMITE_ATTEINTE);
        }
    }

    private List<LlmMessage> conversation(Long clientId, String texte) {
        List<LlmMessage> conversation = new ArrayList<>();
        for (MessageIA message : derniers(clientId, MESSAGES_CONTEXTE - 1)) {
            conversation.add(message.getRole() == RoleMessage.UTILISATEUR
                    ? LlmMessage.utilisateur(message.getContenu())
                    : LlmMessage.assistant(message.getContenu(), List.of()));
        }
        conversation.add(LlmMessage.utilisateur(texte));

        return conversation;
    }

    private static final class VerrouClient {
        private final ReentrantLock exclusion = new ReentrantLock();
        // Accès sous compute pour compter ensemble les détenteurs et les requêtes en attente.
        private int utilisations;
    }

    /** Envoie la conversation, exécute les outils demandés (5 tours au plus), renvoie le texte final. */
    private String dialoguer(Long clientId, List<LlmMessage> conversation) {
        List<OutilDefinition> definitions = outils.definitions();
        LlmReponse reponse = llm.envoyer(consigne, List.copyOf(conversation), definitions);
        int tours = 0;
        while (reponse.demandeDesOutils() && tours < TOURS_OUTILS_MAX) {
            tours++;
            conversation.add(LlmMessage.assistant(reponse.texte(), reponse.appels()));
            for (AppelOutil appel : reponse.appels()) {
                conversation.add(LlmMessage.resultatOutil(appel.id(), outils.executer(clientId, appel)));
            }
            reponse = llm.envoyer(consigne, List.copyOf(conversation), definitions);
        }
        String texte = reponse.texte();
        return texte == null || texte.isBlank() ? SANS_REPONSE : texte.strip();
    }

    private List<MessageIA> derniers(Long clientId, int nombre) {
        return messages.findByClientIdOrderByDateCreationDescIdDesc(clientId, PageRequest.ofSize(nombre))
                .reversed();
    }

    private static MessageIA message(Client client, RoleMessage role, String contenu, LocalDateTime date) {
        MessageIA message = new MessageIA();
        message.setClient(client);
        message.setRole(role);
        message.setContenu(contenu);
        message.setDateCreation(date);
        return message;
    }

    /** Question sans espaces autour, de 1 à 1000 caractères. */
    static String verifierQuestion(String question) {
        String texte = question == null ? "" : question.strip();
        if (texte.isEmpty()) {
            throw new RegleMetierException(QUESTION_VIDE);
        }
        if (texte.length() > QUESTION_MAX) {
            throw new RegleMetierException(QUESTION_TROP_LONGUE);
        }
        return texte;
    }

    /** Consigne système, lue une fois dans {@code ai/consigne-systeme.txt}. */
    static String consigneSysteme() {
        try (InputStream flux = AssistantService.class.getResourceAsStream(RESSOURCE_CONSIGNE)) {
            if (flux == null) {
                throw new IllegalStateException("Ressource introuvable : " + RESSOURCE_CONSIGNE);
            }
            return new String(flux.readAllBytes(), StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
