-- =========================================================
-- shooting-service : schéma initial (PostgreSQL)
-- Emplacement : src/main/resources/db/migration/V1__init.sql
-- eleve_id, image_id, etablissement_id, classe_id, photographe_id :
-- identifiants d'autres services, donc SANS clé étrangère.
-- =========================================================

CREATE TABLE seance (
    id               UUID        PRIMARY KEY,
    etablissement_id UUID        NOT NULL,
    classe_id        UUID        NOT NULL,
    photographe_id   UUID        NOT NULL,              -- id utilisateur Keycloak
    date_prevue      DATE        NOT NULL,
    statut           VARCHAR(20) NOT NULL DEFAULT 'PLANIFIEE',
    cree_le          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_seance_statut CHECK (statut IN ('PLANIFIEE', 'EN_COURS', 'TERMINEE', 'ANNULEE'))
);
CREATE INDEX idx_seance_photographe ON seance (photographe_id, date_prevue);
CREATE INDEX idx_seance_classe ON seance (classe_id);

CREATE TABLE prise_photo (
    id           UUID         PRIMARY KEY,
    seance_id    UUID         REFERENCES seance (id) ON DELETE SET NULL,
    eleve_id     UUID         NOT NULL UNIQUE,          -- une prise courante par élève
    classe_id    UUID         NOT NULL,
    nom_eleve    VARCHAR(210) NOT NULL,                 -- copie locale pour l'affichage
    image_id     UUID,
    statut       VARCHAR(20)  NOT NULL DEFAULT 'EN_ATTENTE',
    motif_rejet  VARCHAR(300),
    valide_par   UUID,
    valide_le    TIMESTAMPTZ,
    modifie_le   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version      INT          NOT NULL DEFAULT 0,       -- verrouillage optimiste (@Version)
    CONSTRAINT ck_prise_statut CHECK (statut IN ('EN_ATTENTE', 'CHARGEE', 'A_VALIDER', 'VALIDEE', 'REJETEE')),
    CONSTRAINT ck_prise_rejet CHECK (statut <> 'REJETEE' OR motif_rejet IS NOT NULL),
    CONSTRAINT ck_prise_validation CHECK (statut <> 'VALIDEE' OR (valide_par IS NOT NULL AND valide_le IS NOT NULL))
);
CREATE INDEX idx_prise_statut ON prise_photo (statut);
CREATE INDEX idx_prise_seance ON prise_photo (seance_id);
CREATE INDEX idx_prise_classe ON prise_photo (classe_id, statut);

-- Événements Kafka déjà traités (idempotence des consommateurs)
CREATE TABLE evenement_traite (
    event_id    UUID        PRIMARY KEY,
    type        VARCHAR(50) NOT NULL,
    traite_le   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Outbox : photo.validee
CREATE TABLE outbox (
    id          UUID         PRIMARY KEY,
    topic       VARCHAR(100) NOT NULL,
    cle         VARCHAR(100) NOT NULL,
    payload     JSONB        NOT NULL,
    cree_le     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    publie_le   TIMESTAMPTZ
);
CREATE INDEX idx_outbox_a_publier ON outbox (cree_le) WHERE publie_le IS NULL;
