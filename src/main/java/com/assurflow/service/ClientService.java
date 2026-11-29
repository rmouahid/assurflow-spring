package com.assurflow.service;

import com.assurflow.model.Client;
import com.assurflow.model.Utilisateur;
import com.assurflow.repository.ClientRepository;
import com.assurflow.util.Page;
import jakarta.persistence.criteria.Join;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consultation des clients par les agents et les administrateurs. */
@Service
public class ClientService {

    public static final String CLIENT_INTROUVABLE = ContratService.CLIENT_INTROUVABLE;

    private static final Sort TRI = Sort.by("utilisateur.nom", "utilisateur.prenom", "id");

    private final ClientRepository clients;

    public ClientService(ClientRepository clients) {
        this.clients = clients;
    }

    /**
     * Clients triés par nom puis prénom, par pages de {@link Page#TAILLE}. Le texte, facultatif,
     * cherche dans le numéro client, le nom, le prénom et l'e-mail.
     */
    @Transactional(readOnly = true)
    public Page<Client> rechercher(String texte, int numero) {
        Specification<Client> filtre = (c, requete, cb) -> {
            if (texte == null || texte.isBlank()) {
                return cb.conjunction();
            }
            String motif = "%" + texte.trim().toLowerCase(Locale.ROOT) + "%";
            Join<Client, Utilisateur> u = c.join("utilisateur");
            return cb.or(cb.like(cb.lower(c.get("numeroClient")), motif),
                    cb.like(cb.lower(u.get("email")), motif),
                    cb.like(cb.lower(cb.concat(cb.concat(u.get("prenom"), " "), u.get("nom"))), motif),
                    cb.like(cb.lower(cb.concat(cb.concat(u.get("nom"), " "), u.get("prenom"))), motif));
        };
        var resultat = clients.findAll(filtre, PageRequest.of(numero, Page.TAILLE, TRI));
        return new Page<>(resultat.getContent(), numero, Page.TAILLE, resultat.getTotalElements());
    }

    /**
     * Client avec son utilisateur chargé.
     *
     * @throws IntrouvableException si le client n'existe pas
     */
    @Transactional(readOnly = true)
    public Client trouver(Long id) {
        return clients.findWithUtilisateurById(id)
                .orElseThrow(() -> new IntrouvableException(CLIENT_INTROUVABLE));
    }

    @Transactional(readOnly = true)
    public Optional<Client> parNumero(String numero) {
        return clients.findByNumeroClient(numero);
    }
}
