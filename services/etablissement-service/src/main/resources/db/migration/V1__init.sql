-- =========================================================
-- etablissement-service : schéma initial (PostgreSQL)
-- Emplacement : src/main/resources/db/migration/V1__init.sql
-- =========================================================

CREATE TABLE etablissement (
    id          UUID         PRIMARY KEY,
    nom         VARCHAR(200) NOT NULL,
    code_uai    VARCHAR(20)  NOT NULL UNIQUE,
    adresse     VARCHAR(300),
    logo_url    VARCHAR(500),
    cree_le     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    modifie_le  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE classe (
    id               UUID         PRIMARY KEY,
    etablissement_id UUID         NOT NULL REFERENCES etablissement (id) ON DELETE CASCADE,
    libelle          VARCHAR(50)  NOT NULL,
    niveau           VARCHAR(50)  NOT NULL,
    annee_scolaire   VARCHAR(9)   NOT NULL,            -- ex. 2026-2027
    CONSTRAINT uk_classe UNIQUE (etablissement_id, libelle, annee_scolaire),
    CONSTRAINT ck_annee_scolaire CHECK (annee_scolaire ~ '^[0-9]{4}-[0-9]{4}$')
);
CREATE INDEX idx_classe_etablissement ON classe (etablissement_id);

CREATE TABLE eleve (
    id              UUID         PRIMARY KEY,
    classe_id       UUID         NOT NULL REFERENCES classe (id) ON DELETE CASCADE,
    matricule       VARCHAR(30)  NOT NULL UNIQUE,
    nom             VARCHAR(100) NOT NULL,
    prenom          VARCHAR(100) NOT NULL,
    date_naissance  DATE         NOT NULL,
    sexe            VARCHAR(1)   NOT NULL,
    cree_le         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    modifie_le      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_eleve_sexe CHECK (sexe IN ('M', 'F')),
    CONSTRAINT ck_eleve_naissance CHECK (date_naissance < CURRENT_DATE)
);
CREATE INDEX idx_eleve_classe ON eleve (classe_id);
CREATE INDEX idx_eleve_nom ON eleve (lower(nom), lower(prenom));

CREATE TABLE import_eleves (
    id               UUID         PRIMARY KEY,
    etablissement_id UUID         NOT NULL REFERENCES etablissement (id) ON DELETE CASCADE,
    fichier          VARCHAR(255) NOT NULL,
    nb_lignes        INT          NOT NULL DEFAULT 0 CHECK (nb_lignes >= 0),
    nb_erreurs       INT          NOT NULL DEFAULT 0 CHECK (nb_erreurs >= 0),
    statut           VARCHAR(20)  NOT NULL,
    cree_le          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_import_statut CHECK (statut IN ('EN_COURS', 'TERMINE', 'TERMINE_AVEC_ERREURS', 'ECHEC'))
);
CREATE INDEX idx_import_etablissement ON import_eleves (etablissement_id, cree_le DESC);

-- Détail des lignes refusées, pour le rapport d'import
CREATE TABLE import_erreur (
    id          BIGSERIAL    PRIMARY KEY,
    import_id   UUID         NOT NULL REFERENCES import_eleves (id) ON DELETE CASCADE,
    num_ligne   INT          NOT NULL,
    champ       VARCHAR(50),
    message     VARCHAR(300) NOT NULL
);
CREATE INDEX idx_import_erreur_import ON import_erreur (import_id);

-- Outbox : événements à publier dans Kafka (eleves.importes)
CREATE TABLE outbox (
    id          UUID         PRIMARY KEY,
    topic       VARCHAR(100) NOT NULL,
    cle         VARCHAR(100) NOT NULL,
    payload     JSONB        NOT NULL,
    cree_le     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    publie_le   TIMESTAMPTZ
);
CREATE INDEX idx_outbox_a_publier ON outbox (cree_le) WHERE publie_le IS NULL;
