-- =========================================================
-- impression-service : ordres d'impression (PostgreSQL)
-- Emplacement : src/main/resources/db/migration/V1__init.sql
-- =========================================================

CREATE TABLE ordre_impression (
    id               UUID         PRIMARY KEY,
    lot_id           UUID         NOT NULL UNIQUE,      -- un ordre par lot (idempotence de lot.genere)
    etablissement_id UUID         NOT NULL,
    nb_cartes        INT          NOT NULL CHECK (nb_cartes > 0),
    cle_fichier      VARCHAR(300) NOT NULL,
    imprimeur_id     UUID,
    statut           VARCHAR(20)  NOT NULL DEFAULT 'A_IMPRIMER',
    commentaire      VARCHAR(500),
    cree_le          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    modifie_le       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version          INT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_ordre_statut CHECK (statut IN ('A_IMPRIMER', 'EN_COURS', 'IMPRIME', 'LIVRE', 'ANOMALIE'))
);
CREATE INDEX idx_ordre_statut ON ordre_impression (statut, cree_le);

CREATE TABLE historique_statut (
    id         BIGSERIAL   PRIMARY KEY,
    ordre_id   UUID        NOT NULL REFERENCES ordre_impression (id) ON DELETE CASCADE,
    ancien     VARCHAR(20),
    nouveau    VARCHAR(20) NOT NULL,
    auteur     UUID        NOT NULL,
    date       TIMESTAMPTZ NOT NULL DEFAULT now(),
    commentaire VARCHAR(500)
);
CREATE INDEX idx_historique_ordre ON historique_statut (ordre_id, date);

CREATE TABLE evenement_traite (
    event_id    UUID        PRIMARY KEY,
    type        VARCHAR(50) NOT NULL,
    traite_le   TIMESTAMPTZ NOT NULL DEFAULT now()
);
