-- =========================================================
-- image-service : métadonnées des images (PostgreSQL)
-- Les fichiers eux-mêmes sont dans MinIO :
--   photos-brutes/{etablissementId}/{eleveId}/{imageId}.jpg
--   photos-traitees/{etablissementId}/{eleveId}/{imageId}.png
-- Emplacement : src/main/resources/db/migration/V1__init.sql
-- =========================================================

CREATE TABLE image (
    id               UUID          PRIMARY KEY,
    eleve_id         UUID          NOT NULL,
    seance_id        UUID,
    etablissement_id UUID          NOT NULL,
    cle_brute        VARCHAR(300)  NOT NULL,
    cle_traitee      VARCHAR(300),
    statut           VARCHAR(20)   NOT NULL DEFAULT 'RECU',
    largeur          INT           CHECK (largeur > 0),
    hauteur          INT           CHECK (hauteur > 0),
    score_qualite    NUMERIC(4, 3) CHECK (score_qualite BETWEEN 0 AND 1),
    erreur           VARCHAR(300),
    nb_tentatives    INT           NOT NULL DEFAULT 0,
    recu_le          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    traite_le        TIMESTAMPTZ,
    CONSTRAINT ck_image_statut CHECK (statut IN ('RECU', 'EN_COURS', 'TRAITE', 'ECHEC')),
    CONSTRAINT ck_image_traitee CHECK (statut <> 'TRAITE' OR cle_traitee IS NOT NULL)
);
CREATE INDEX idx_image_eleve ON image (eleve_id, recu_le DESC);
CREATE INDEX idx_image_statut ON image (statut);

-- Outbox : photo.chargee, photo.traitee
CREATE TABLE outbox (
    id          UUID         PRIMARY KEY,
    topic       VARCHAR(100) NOT NULL,
    cle         VARCHAR(100) NOT NULL,
    payload     JSONB        NOT NULL,
    cree_le     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    publie_le   TIMESTAMPTZ
);
CREATE INDEX idx_outbox_a_publier ON outbox (cree_le) WHERE publie_le IS NULL;
