-- Comptes : un utilisateur a un rôle ; un client a en plus un profil.
-- Document de conception, sections 6 et 7.1.

CREATE SEQUENCE seq_numero_client;

CREATE TABLE utilisateur (
    id                BIGSERIAL PRIMARY KEY,
    email             VARCHAR(255) NOT NULL UNIQUE,
    mot_de_passe_hash VARCHAR(60)  NOT NULL,
    nom               VARCHAR(100) NOT NULL,
    prenom            VARCHAR(100) NOT NULL,
    telephone         VARCHAR(20),
    role              VARCHAR(10)  NOT NULL CHECK (role IN ('CLIENT', 'AGENT', 'ADMIN')),
    actif             BOOLEAN      NOT NULL DEFAULT TRUE,
    date_creation     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE client (
    id             BIGSERIAL PRIMARY KEY,
    utilisateur_id BIGINT       NOT NULL UNIQUE REFERENCES utilisateur (id),
    numero_client  VARCHAR(10)  NOT NULL UNIQUE,
    adresse        VARCHAR(255) NOT NULL,
    code_postal    VARCHAR(10)  NOT NULL,
    ville          VARCHAR(100) NOT NULL,
    date_naissance DATE         NOT NULL
);
