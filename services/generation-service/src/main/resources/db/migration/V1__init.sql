-- =========================================================
-- generation-service : lots et cartes (PostgreSQL)
-- Les fichiers générés sont dans MinIO : cartes/{lotId}/...
-- Emplacement : src/main/resources/db/migration/V1__init.sql
-- =========================================================

CREATE TABLE lot (
    id                UUID         PRIMARY KEY,
    etablissement_id  UUID         NOT NULL,
    template_id       VARCHAR(100) NOT NULL,
    template_version  INT          NOT NULL,
    format            VARCHAR(10)  NOT NULL,
    nb_cartes         INT          NOT NULL CHECK (nb_cartes > 0),
    nb_taches_total   INT          NOT NULL CHECK (nb_taches_total > 0),
    nb_taches_finies  INT          NOT NULL DEFAULT 0,
    statut            VARCHAR(20)  NOT NULL DEFAULT 'EN_ATTENTE',
    cle_fichier       VARCHAR(300),
    demande_par       UUID         NOT NULL,
    cree_le           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    termine_le        TIMESTAMPTZ,
    CONSTRAINT ck_lot_format CHECK (format IN ('PDF', 'PNG')),
    CONSTRAINT ck_lot_statut CHECK (statut IN ('EN_ATTENTE', 'EN_COURS', 'GENERE', 'ECHEC')),
    CONSTRAINT ck_lot_taches CHECK (nb_taches_finies BETWEEN 0 AND nb_taches_total)
);
CREATE INDEX idx_lot_etablissement ON lot (etablissement_id, cree_le DESC);

-- Classes incluses dans un lot
CREATE TABLE lot_classe (
    lot_id     UUID NOT NULL REFERENCES lot (id) ON DELETE CASCADE,
    classe_id  UUID NOT NULL,
    PRIMARY KEY (lot_id, classe_id)
);

CREATE TABLE carte (
    id              UUID         PRIMARY KEY,
    lot_id          UUID         NOT NULL REFERENCES lot (id) ON DELETE CASCADE,
    eleve_id        UUID         NOT NULL,
    nom_complet     VARCHAR(210) NOT NULL,
    matricule       VARCHAR(30)  NOT NULL,
    annee_scolaire  VARCHAR(9)   NOT NULL,
    cle_fichier     VARCHAR(300),
    statut          VARCHAR(20)  NOT NULL DEFAULT 'A_GENERER',
    CONSTRAINT uk_carte_lot_eleve UNIQUE (lot_id, eleve_id),
    CONSTRAINT ck_carte_statut CHECK (statut IN ('A_GENERER', 'GENEREE', 'ECHEC'))
);
CREATE INDEX idx_carte_lot ON carte (lot_id);

-- Projection locale alimentée par Kafka (eleves.importes + photo.validee)
CREATE TABLE eleve_pret (
    eleve_id           UUID         PRIMARY KEY,
    etablissement_id   UUID         NOT NULL,
    classe_id          UUID         NOT NULL,
    matricule          VARCHAR(30)  NOT NULL,
    nom                VARCHAR(100) NOT NULL,
    prenom             VARCHAR(100) NOT NULL,
    image_traitee_id   UUID,                            -- NULL tant que la photo n'est pas validée
    modifie_le         TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_eleve_pret_classe ON eleve_pret (classe_id) WHERE image_traitee_id IS NOT NULL;

CREATE TABLE evenement_traite (
    event_id    UUID        PRIMARY KEY,
    type        VARCHAR(50) NOT NULL,
    traite_le   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Outbox : lot.genere
CREATE TABLE outbox (
    id          UUID         PRIMARY KEY,
    topic       VARCHAR(100) NOT NULL,
    cle         VARCHAR(100) NOT NULL,
    payload     JSONB        NOT NULL,
    cree_le     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    publie_le   TIMESTAMPTZ
);
CREATE INDEX idx_outbox_a_publier ON outbox (cree_le) WHERE publie_le IS NULL;
