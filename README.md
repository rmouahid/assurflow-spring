# AssurFlow — version Spring Boot

[![CI](https://github.com/rmouahid/assurflow-spring/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/rmouahid/assurflow-spring/actions/workflows/ci.yml)

AssurFlow est une plateforme web de gestion d'assurance. Les clients y souscrivent des contrats,
déclarent et suivent leurs sinistres. Les agents traitent les demandes, les paiements et les
indemnisations, et l'administrateur pilote l'activité avec des statistiques et une synthèse IA.

![Traitement d'un sinistre par un agent](docs/captures/07-agent-traitement-sinistre.png)

Projet J2EE (ING2 GSI, 2026-2027), seconde version réalisée avec **Spring Boot**, lançable en une
commande :

```bash
git clone https://github.com/rmouahid/assurflow-spring.git && cd assurflow-spring
cp .env.example .env && docker compose up --build
```

Puis ouvrir <http://localhost:8080/> et se connecter avec un des [comptes de démo](#comptes-de-démo).
La version J2EE (servlets, JSP, Hibernate) et le document de conception vivent dans le dépôt
[assurflow-j2ee](https://github.com/rmouahid/assurflow-j2ee).

## Fonctionnalités

Les mêmes que la version J2EE : mêmes écrans, mêmes URL, mêmes règles métier.

| Rôle | Ce qu'il peut faire |
|---|---|
| **Visiteur** | Créer un compte client (numéro `CLI-…` attribué, saisies validées côté serveur). |
| **Client** | Modifier son profil et son mot de passe ; demander un contrat en choisissant ses garanties, avec estimation de la prime ; consulter ses contrats, ses paiements et ses échéances ; déclarer un sinistre, déposer les pièces justificatives (PDF, JPG, PNG) et suivre son traitement ; retrouver toutes ses demandes ; interroger l'assistant IA sur ses propres données. |
| **Agent** | Rechercher les clients et consulter leur fiche ; créer, valider, suspendre, résilier et renouveler les contrats ; enregistrer les paiements ; traiter les sinistres (prise en charge, acceptation, refus motivé, indemnisation plafonnée, commentaires internes ou visibles du client) ; gérer les garanties ; tableau de bord statistique. |
| **Administrateur** | Gérer les comptes et les rôles (création, désactivation) ; créer des types d'assurance et leurs garanties sans écrire de code ; statistiques globales, indicateurs financiers et de performance ; synthèse IA de l'activité. |

## Captures d'écran

Prises sur une base fraîche, avec les seules données de démonstration.

| | |
|---|---|
| ![Accueil](docs/captures/01-accueil.png) **Accueil** | ![Demande de contrat](docs/captures/03-souscription.png) **Client** : demande de contrat et estimation de la prime |
| ![Déclaration de sinistre](docs/captures/06-declaration-sinistre.png) **Client** : déclaration d'un sinistre | ![Suivi du sinistre](docs/captures/02-client-suivi-sinistre.png) **Client** : suivi du sinistre et de son historique |
| ![Assistant](docs/captures/08-assistant.png) **Client** : assistant IA (ici sans clé API) | ![Liste des sinistres](docs/captures/04-agent-sinistres.png) **Agent** : sinistres à traiter |
| ![Fiche contrat](docs/captures/05-agent-fiche-contrat.png) **Agent** : détail d'un contrat et ses échéances | ![Statistiques agent](docs/captures/09-agent-statistiques.png) **Agent** : tableau de bord |
| ![Utilisateurs](docs/captures/10-admin-utilisateurs.png) **Admin** : comptes et rôles | ![Statistiques globales](docs/captures/11-admin-statistiques.png) **Admin** : tableau de bord global |

## Architecture

Application Spring Boot en couches, packagée en WAR exécutable (Tomcat embarqué) :

```text
navigateur ─► Spring Security   connexion par formulaire, rôles par URL, CSRF, BCrypt
           ─► web               @Controller : lisent la requête, valident (@Valid), appellent un service, choisissent la vue
           ─► service           règles métier, transitions de statut, @Transactional
           ─► repository        Spring Data JPA (JpaRepository) ; StatistiqueRepository en JdbcTemplate
           ─► PostgreSQL 16, schéma versionné par Flyway (mêmes migrations que la version J2EE)
vues : JSP sous WEB-INF/views/{common,client,agent,admin} (copiées du J2EE), Bootstrap 5, Chart.js
ai   : client « Chat Completions » (Groq par défaut), outils limités au client connecté
```

Stack : Java 21, Spring Boot 3.5 (Spring MVC, Spring Data JPA, Spring Security, Bean Validation,
`@Scheduled`), PostgreSQL 16, Flyway, JSP, Bootstrap 5, Chart.js ; tests JUnit 5, Mockito,
MockMvc et Testcontainers.

### De la version J2EE à Spring Boot

Même schéma de base, mêmes migrations Flyway (reprises du tag
[`v1.0.0`](https://github.com/rmouahid/assurflow-j2ee/releases/tag/v1.0.0) du J2EE), mêmes URL,
mêmes JSP, mêmes règles métier (document de conception, section 10). Correspondance des couches :

| J2EE | Spring Boot |
|---|---|
| Servlets + `BaseServlet` | `@Controller` |
| DAO Hibernate | Spring Data JPA (`JpaRepository`) |
| `StatistiqueDao` JDBC | `JdbcTemplate` (`StatistiqueRepository`) |
| Validateurs maison | Bean Validation (`@Valid`, `BindingResult`) |
| Filtres auth/rôle/CSRF | Spring Security |
| Helper de transaction | `@Transactional` |
| `ScheduledExecutorService` | `@Scheduled` |

Les tests des règles métier sont réécrits côté Spring sur les services ; les tests de sécurité
(`ProprieteTest`, `RolesTest`, `CsrfTest`) tournent sur une vraie base PostgreSQL.

## Lancer avec Docker

Seul Docker est nécessaire (Docker Desktop, ou Docker Engine avec le plugin Compose v2) :
ni Java, ni Maven, ni PostgreSQL à installer. Le port 8080 doit être libre.

```bash
git clone https://github.com/rmouahid/assurflow-spring.git
cd assurflow-spring
cp .env.example .env
docker compose up --build
```

Sous Windows (invite de commandes), remplacer `cp .env.example .env` par `copy .env.example .env`.

Le premier lancement télécharge les images et compile l'application : comptez quelques minutes.
Quand les logs indiquent `Started AssurflowApplication`, ouvrir <http://localhost:8080/> et se
connecter avec un [compte de démo](#comptes-de-démo).

Dans Docker, l'application parle à la base `db` (et non `localhost`) et range les pièces
justificatives dans le volume `uploads` : `docker-compose.yml` écrase pour cela `DB_URL` et
`UPLOAD_DIR` du `.env`. `DB_USER` et `DB_PASSWORD` doivent rester ceux de la base (`assurflow`).

### Arrêter, relancer, remettre à zéro

| Commande | Effet |
|---|---|
| `docker compose down` | Arrête et supprime les conteneurs ; la base et les fichiers déposés sont conservés. |
| `docker compose up` | Relance l'application avec les données conservées. |
| `docker compose up --build` | Reconstruit l'application après une modification du code. |
| `docker compose down -v` | Supprime aussi la base et les fichiers déposés : au prochain `up`, tout repart de zéro, avec les comptes de démo. |

## Lancer sans Docker

Il n'y a pas de Tomcat à installer : Spring Boot embarque le sien.

### Prérequis

| Outil | Version | Téléchargement |
|---|---|---|
| JDK | 21 | <https://adoptium.net/temurin/releases/?version=21> |
| Maven | 3.9 | <https://maven.apache.org/download.cgi> |
| PostgreSQL | 16 | <https://www.postgresql.org/download/> |

Pour vérifier les versions installées :

```bash
java -version
mvn -version
psql --version
```

### Base de données

La base est la même que celle de la version J2EE : même nom, même utilisateur. Si elle existe
déjà (voir le [README J2EE](https://github.com/rmouahid/assurflow-j2ee#base-de-données)), il n'y a
rien à faire.

Sinon, ouvrir `psql` avec le compte administrateur de PostgreSQL :

| Système | Commande |
|---|---|
| Linux | `sudo -u postgres psql` |
| macOS (Homebrew) | `psql postgres` |
| Windows | « SQL Shell (psql) » du menu Démarrer, ou `psql -U postgres` |

Puis créer l'utilisateur et la base, dont il est propriétaire :

```sql
CREATE USER assurflow WITH PASSWORD 'assurflow';
CREATE DATABASE assurflow OWNER assurflow;
```

Quitter avec `\q`. Les tables et les données de démo sont créées par Flyway au premier démarrage.
PostgreSQL doit écouter sur `localhost`, port `5432` (réglage par défaut).

### Configuration

L'application lit sa configuration dans des variables d'environnement
(voir `src/main/resources/application.properties`) :

| Variable | Rôle | Valeur par défaut |
|---|---|---|
| `DB_URL` | Adresse de la base | `jdbc:postgresql://localhost:5432/assurflow` |
| `DB_USER` | Utilisateur de la base | `assurflow` |
| `DB_PASSWORD` | Mot de passe de la base | `assurflow` |
| `UPLOAD_DIR` | Dossier des pièces justificatives (chemin absolu conseillé) | `./uploads` |
| `AI_API_KEY` | Clé du fournisseur d'IA ; sans clé, l'assistant affiche « non configuré » | vide |
| `AI_MODEL` | Modèle d'IA utilisé | vide |

Avec la base créée comme ci-dessus, les valeurs par défaut suffisent. Pour en changer une :

- **dans un terminal** (Linux, macOS, Git Bash), sur la même ligne que la commande :

  ```bash
  DB_PASSWORD=monMotDePasse mvn spring-boot:run
  ```

  Sous PowerShell :

  ```powershell
  $env:DB_PASSWORD = "monMotDePasse"; mvn spring-boot:run
  ```

- **dans IntelliJ IDEA** : *Run › Edit Configurations…*, configuration `AssurflowApplication`
  (ou Maven `spring-boot:run`), champ *Environment variables* :
  `DB_PASSWORD=monMotDePasse;AI_API_KEY=…`.

Le fichier `.env.example` liste les mêmes variables ; il sert de modèle et n'est pas lu par
`mvn spring-boot:run`. Ne jamais commiter de `.env` rempli.

### Lancer

Depuis la racine du dépôt :

```bash
mvn spring-boot:run
```

Ouvrir <http://localhost:8080/> et se connecter avec un [compte de démo](#comptes-de-démo).

Variante avec l'archive construite :

```bash
mvn -DskipTests package
java -jar target/assurflow.war
```

Arrêter avec `Ctrl+C`. Les tests se lancent avec `mvn verify`. Ils n'ont pas besoin de la base
de l'application ; les tests de sécurité (`ProprieteTest`, `RolesTest`, `CsrfTest`) démarrent leur
propre PostgreSQL dans Docker avec Testcontainers, et sont ignorés si Docker n'est pas disponible.

## Assistant IA

L'assistant appelle une API « Chat Completions » au format OpenAI. Le fournisseur retenu est
**Groq**, dont l'offre gratuite suffit pour le projet : créer une clé sur
<https://console.groq.com/keys> et la mettre dans `AI_API_KEY` (fichier `.env` avec Docker).

Sans clé, l'application démarre et tout fonctionne ; seul l'assistant affiche « L'assistant n'est
pas configuré. » et le bouton « Analyser » des statistiques est désactivé. La clé n'est jamais
écrite dans les journaux.

Le même format est proposé par d'autres fournisseurs : il suffit de changer `AI_BASE_URL` et
`AI_MODEL`, sans toucher au code.

| Fournisseur | `AI_BASE_URL` | Exemple de `AI_MODEL` |
|---|---|---|
| Groq (par défaut) | `https://api.groq.com/openai/v1` | `llama-3.3-70b-versatile` |
| Mistral | `https://api.mistral.ai/v1` | `mistral-small-latest` |
| Google Gemini | `https://generativelanguage.googleapis.com/v1beta/openai` | un modèle Gemini de la documentation du fournisseur |
| Ollama (local, sans clé réelle : mettre n'importe quelle valeur) | `http://localhost:11434/v1` | `llama3.1` |

## Comptes de démo

Ils sont créés automatiquement au premier démarrage, sur une base vide
(migrations `V7__demo_comptes.sql` et `V8__demo_donnees.sql`, identiques à la version J2EE).

| E-mail | Mot de passe | Rôle | Prénom Nom |
|---|---|---|---|
| `admin@assurflow.fr` | `Admin123!` | Administrateur | Alice Martin |
| `agent1@assurflow.fr` | `Agent123!` | Agent | Bruno Leroy |
| `agent2@assurflow.fr` | `Agent123!` | Agent | Chloé Petit |
| `client1@assurflow.fr` | `Client123!` | Client | David Moreau |
| `client2@assurflow.fr` | `Client123!` | Client | Emma Garcia |
| `client3@assurflow.fr` | `Client123!` | Client | Farid Benali |
| `client4@assurflow.fr` … `client15@assurflow.fr` | `Client123!` | Client | voir le [README J2EE](https://github.com/rmouahid/assurflow-j2ee#comptes-de-démo) |

## Problèmes fréquents

### `Connection to localhost:5432 refused` au démarrage

L'application s'arrête aussitôt et les logs contiennent

```text
org.postgresql.util.PSQLException: Connection to localhost:5432 refused.
```

ou `password authentication failed for user "assurflow"`. La base est injoignable : vérifier que
PostgreSQL est démarré, que l'utilisateur et la base existent (voir [Base de données](#base-de-données))
et que `DB_URL`, `DB_USER` et `DB_PASSWORD` correspondent. Corriger, puis relancer.

### Le port 8080 est déjà utilisé

C'est le cas si la version J2EE tourne déjà (Tomcat ou Docker). Les logs contiennent

```text
Web server failed to start. Port 8080 was already in use.
```

Lancer la version Spring sur un autre port :

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
```

ou `java -jar target/assurflow.war --server.port=8081`, puis ouvrir <http://localhost:8081/>.

### `Validate failed: Migrations have failed validation`

La base a été créée par une version plus ancienne du schéma. Sur une base de démonstration, la
remettre à zéro (cela efface toutes les données) :

```sql
DROP DATABASE assurflow;
CREATE DATABASE assurflow OWNER assurflow;
```

## Documentation

- [Document de conception et d'organisation](https://github.com/rmouahid/assurflow-j2ee/blob/develop/docs/conception/2026-10-23-design.md)
- [Journal des modifications](CHANGELOG.md)
- [Règles de contribution](CONTRIBUTING.md)

## Équipe

| Membre | GitHub |
|---|---|
| Rayân Mouahid (chef de projet) | [rmouahid](https://github.com/rmouahid) |
| Ayman Hafid | [Amon0515](https://github.com/Amon0515) |
| Sofiane Hoummass | [sofianehms](https://github.com/sofianehms) |
| Hicham Tougri | [HichamTougri](https://github.com/HichamTougri) |
| cryyterium | [cryyterium](https://github.com/cryyterium) |
