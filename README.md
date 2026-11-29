# AssurFlow — version Spring Boot

[![CI](https://github.com/rmouahid/assurflow-spring/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/rmouahid/assurflow-spring/actions/workflows/ci.yml)

Plateforme web de gestion d'assurance : clients, contrats, garanties,
sinistres, paiements, assistant IA et tableau de bord.
Projet J2EE (ING2 GSI, 2026-2027), seconde version réalisée avec Spring Boot.

Stack : Java 21, Spring Boot 3 (Spring MVC, Spring Data JPA, Spring Security,
Bean Validation), PostgreSQL 16, Flyway, JSP, Bootstrap 5, Chart.js.

Le schéma (migrations Flyway et entités JPA) est celui de la version J2EE au tag
[`v1.0.0`](https://github.com/rmouahid/assurflow-j2ee/releases/tag/v1.0.0) ;
toute évolution est reportée dans les deux dépôts.

La version J2EE et la documentation de conception vivent dans le dépôt
[assurflow-j2ee](https://github.com/rmouahid/assurflow-j2ee).

> **Projet en construction.** Cette version reprend la version J2EE fonctionnalité par
> fonctionnalité. Disponibles : comptes (inscription, connexion, profil, gestion des
> utilisateurs), catalogue (types d'assurance, garanties), côté agent, contrats et fiches
> clients et, côté client, contrats et demandes de souscription.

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
- [Règles de contribution](CONTRIBUTING.md)
