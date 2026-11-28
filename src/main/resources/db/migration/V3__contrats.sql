-- Contrats et échéances de paiement. Document de conception, sections 6, 7.2 et 7.5.
-- contrat_origine_id UNIQUE : un contrat n'est renouvelé qu'une fois.

CREATE SEQUENCE seq_numero_contrat;
CREATE SEQUENCE seq_reference_paiement;

CREATE TABLE contrat (
    id                 BIGSERIAL PRIMARY KEY,
    numero             VARCHAR(20)    NOT NULL UNIQUE,
    client_id          BIGINT         NOT NULL REFERENCES client (id),
    type_assurance_id  BIGINT         NOT NULL REFERENCES type_assurance (id),
    agent_id           BIGINT         REFERENCES utilisateur (id),
    contrat_origine_id BIGINT         UNIQUE REFERENCES contrat (id),
    date_debut         DATE           NOT NULL,
    date_fin           DATE           NOT NULL,
    prime              NUMERIC(12, 2) NOT NULL CHECK (prime >= 0),
    frequence_paiement VARCHAR(15)    NOT NULL CHECK (frequence_paiement IN ('MENSUELLE', 'TRIMESTRIELLE', 'ANNUELLE')),
    statut             VARCHAR(15)    NOT NULL CHECK (statut IN ('EN_ATTENTE', 'ACTIF', 'SUSPENDU', 'EXPIRE', 'RESILIE')),
    motif_statut       VARCHAR(500),
    date_creation      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (date_fin > date_debut)
);

CREATE TABLE contrat_garantie (
    contrat_id  BIGINT NOT NULL REFERENCES contrat (id),
    garantie_id BIGINT NOT NULL REFERENCES garantie (id),
    PRIMARY KEY (contrat_id, garantie_id)
);

CREATE TABLE paiement (
    id            BIGSERIAL PRIMARY KEY,
    reference     VARCHAR(20)    NOT NULL UNIQUE,
    contrat_id    BIGINT         NOT NULL REFERENCES contrat (id),
    montant       NUMERIC(12, 2) NOT NULL CHECK (montant > 0),
    date_echeance DATE           NOT NULL,
    date_paiement DATE,
    mode_paiement VARCHAR(15)    CHECK (mode_paiement IN ('CARTE', 'VIREMENT', 'PRELEVEMENT', 'CHEQUE', 'ESPECES')),
    statut        VARCHAR(10)    NOT NULL CHECK (statut IN ('EN_ATTENTE', 'PAYE', 'ANNULE')),
    CHECK (statut <> 'PAYE' OR (date_paiement IS NOT NULL AND mode_paiement IS NOT NULL))
);

CREATE INDEX idx_contrat_client ON contrat (client_id);
CREATE INDEX idx_contrat_statut ON contrat (statut);
CREATE INDEX idx_paiement_contrat ON paiement (contrat_id);
