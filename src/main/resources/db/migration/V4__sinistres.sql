-- Sinistres, leurs pièces, commentaires, historique de statut, et le référentiel des documents à fournir.
-- Document de conception, sections 6 et 7.4.
-- ancien_statut est NULL pour la ligne créée à la déclaration ;
-- date_decision sert au délai moyen de traitement.

CREATE SEQUENCE seq_numero_sinistre;

CREATE TABLE sinistre (
    id                    BIGSERIAL PRIMARY KEY,
    numero                VARCHAR(20)    NOT NULL UNIQUE,
    contrat_id            BIGINT         NOT NULL REFERENCES contrat (id),
    garantie_id           BIGINT         NOT NULL REFERENCES garantie (id),
    agent_traitant_id     BIGINT         REFERENCES utilisateur (id),
    type_sinistre         VARCHAR(25)    NOT NULL CHECK (type_sinistre IN ('ACCIDENT', 'VOL', 'INCENDIE', 'DEGAT_DES_EAUX', 'BRIS_DE_GLACE', 'CATASTROPHE_NATURELLE', 'MALADIE', 'ANNULATION_VOYAGE', 'AUTRE')),
    date_survenance       DATE           NOT NULL,
    date_declaration      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    description           TEXT           NOT NULL,
    montant_estime        NUMERIC(12, 2) NOT NULL CHECK (montant_estime > 0),
    statut                VARCHAR(15)    NOT NULL CHECK (statut IN ('DECLARE', 'EN_ANALYSE', 'ACCEPTE', 'REFUSE', 'INDEMNISE')),
    montant_indemnisation NUMERIC(12, 2) CHECK (montant_indemnisation > 0),
    motif_refus           VARCHAR(500),
    date_decision         TIMESTAMP
);

CREATE TABLE piece_justificative (
    id              BIGSERIAL PRIMARY KEY,
    sinistre_id     BIGINT       NOT NULL REFERENCES sinistre (id),
    nom_original    VARCHAR(255) NOT NULL,
    chemin_stockage VARCHAR(255) NOT NULL UNIQUE,
    type_mime       VARCHAR(50)  NOT NULL,
    taille          BIGINT       NOT NULL,
    date_depot      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE commentaire_sinistre (
    id             BIGSERIAL PRIMARY KEY,
    sinistre_id    BIGINT    NOT NULL REFERENCES sinistre (id),
    auteur_id      BIGINT    NOT NULL REFERENCES utilisateur (id),
    contenu        TEXT      NOT NULL,
    visible_client BOOLEAN   NOT NULL DEFAULT FALSE,
    date_creation  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE historique_statut_sinistre (
    id              BIGSERIAL PRIMARY KEY,
    sinistre_id     BIGINT      NOT NULL REFERENCES sinistre (id),
    ancien_statut   VARCHAR(15),
    nouveau_statut  VARCHAR(15) NOT NULL,
    auteur_id       BIGINT      NOT NULL REFERENCES utilisateur (id),
    date_changement TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    commentaire     VARCHAR(500)
);

CREATE TABLE piece_requise (
    id            BIGSERIAL PRIMARY KEY,
    type_sinistre VARCHAR(25)  NOT NULL,
    libelle       VARCHAR(255) NOT NULL
);

CREATE INDEX idx_sinistre_contrat ON sinistre (contrat_id);
CREATE INDEX idx_sinistre_statut ON sinistre (statut);
