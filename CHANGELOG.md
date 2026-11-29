# Journal des modifications

Format inspiré de [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/), versions selon le
[versionnage sémantique](https://semver.org/lang/fr/).

## [1.0.0] — 2026-11-30

Première version complète d'AssurFlow en Spring Boot. Elle reprend la version J2EE
[`v1.0.0`](https://github.com/rmouahid/assurflow-j2ee/releases/tag/v1.0.0) : mêmes écrans, mêmes
URL, mêmes règles métier et même schéma de base.

### Socle

- Spring Boot 3.5, Java 21, war exécutable avec Tomcat embarqué ; vues JSP reprises du J2EE.
- Spring Data JPA pour le CRUD, `JdbcTemplate` pour les statistiques, `@Transactional` dans les services.
- Schéma versionné par Flyway (`V1` à `V8`, repris du J2EE), comptes et données de démonstration.
- Spring Security : connexion par formulaire, rôles par URL, jeton CSRF, mots de passe BCrypt.
- Mise en page commune, messages flash, pages d'erreur 403, 404 et 500 ; nombres et montants en français.
- Lancement en une commande avec Docker Compose (PostgreSQL 16 + application), intégration continue GitHub Actions.

### Comptes

- Visiteur : création d'un compte client.
- Connexion, déconnexion ; le client modifie ses informations et son mot de passe.
- Administrateur : liste et recherche des utilisateurs, création d'un compte agent ou administrateur,
  changement de rôle, activation et désactivation.
- Agent : liste, recherche et fiche des clients.

### Contrats, garanties et paiements

- Calcul de la prime, demande de souscription par le client, création d'un contrat par l'agent.
- Recherche et fiche des contrats ; valider, refuser, modifier, suspendre, réactiver, résilier, renouveler.
- Expiration automatique des contrats échus (`@Scheduled`, chaque nuit et au démarrage).
- Agent : catalogue des garanties. Administrateur : types d'assurance et garanties proposées, sans code.
- Échéances calculées selon la fréquence ; l'agent enregistre les paiements ; le client suit ses
  échéances en retard, à venir et payées.

### Sinistres

- Client : déclaration d'un sinistre sur un contrat actif, dépôt de pièces justificatives (PDF, JPG
  ou PNG vérifiés sur leur contenu, 5 Mo et 5 fichiers au plus), suivi et historique de ses demandes.
- Agent : liste filtrable, prise en charge, acceptation, refus motivé, indemnisation plafonnée
  (plafond moins franchise), commentaires internes ou visibles du client, historique des statuts.

### Statistiques et IA

- Tableaux de bord de l'agent et de l'administrateur (Chart.js), indicateurs financiers et de
  performance, filtre de période.
- Assistant IA du client, compatible OpenAI (Groq par défaut), dont les outils ne lisent que les
  données du client connecté ; 20 messages par heure.
- Synthèse IA des statistiques pour l'administrateur, à partir des seuls indicateurs agrégés.

### Tests

- Tests des services (JUnit 5, Mockito) et des contrôleurs (MockMvc avec la vraie configuration de sécurité).
- Tests de sécurité sur une vraie base PostgreSQL (Testcontainers) : cloisonnement des clients,
  accès par rôle à chaque contrôleur, protection CSRF.
