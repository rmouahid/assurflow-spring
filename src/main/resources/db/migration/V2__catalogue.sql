-- Catalogue : types d'assurance et garanties, reliés par les « garanties disponibles ».
-- Un type est une donnée, pas une classe. Document de conception, sections 6 et 7.3.

CREATE TABLE type_assurance (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(30)    NOT NULL UNIQUE,
    nom         VARCHAR(100)   NOT NULL,
    description TEXT           NOT NULL,
    prix_base   NUMERIC(12, 2) NOT NULL CHECK (prix_base >= 0),
    actif       BOOLEAN        NOT NULL DEFAULT TRUE
);

CREATE TABLE garantie (
    id           BIGSERIAL PRIMARY KEY,
    code         VARCHAR(30)    NOT NULL UNIQUE,
    nom          VARCHAR(100)   NOT NULL,
    description  TEXT           NOT NULL,
    plafond      NUMERIC(12, 2) NOT NULL CHECK (plafond > 0),
    franchise    NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (franchise >= 0),
    tarif_annuel NUMERIC(12, 2) NOT NULL CHECK (tarif_annuel >= 0),
    actif        BOOLEAN        NOT NULL DEFAULT TRUE
);

CREATE TABLE type_assurance_garantie (
    type_assurance_id BIGINT NOT NULL REFERENCES type_assurance (id),
    garantie_id       BIGINT NOT NULL REFERENCES garantie (id),
    PRIMARY KEY (type_assurance_id, garantie_id)
);
