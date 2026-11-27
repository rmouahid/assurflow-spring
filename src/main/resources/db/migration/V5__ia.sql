-- Historique des conversations du client avec l'assistant.
-- Document de conception, sections 6 et 8.

CREATE TABLE message_ia (
    id            BIGSERIAL PRIMARY KEY,
    client_id     BIGINT      NOT NULL REFERENCES client (id),
    role          VARCHAR(12) NOT NULL CHECK (role IN ('UTILISATEUR', 'ASSISTANT')),
    contenu       TEXT        NOT NULL,
    date_creation TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_message_ia_client_date ON message_ia (client_id, date_creation);
