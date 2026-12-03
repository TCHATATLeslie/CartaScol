-- Le nom de l'établissement est imprimé sur chaque carte : il est donné à la demande du lot.
ALTER TABLE lot ADD COLUMN nom_etablissement VARCHAR(200) NOT NULL DEFAULT '';
ALTER TABLE lot ALTER COLUMN nom_etablissement DROP DEFAULT;
-- Copie locale de l'id de la photo et de l'établissement de l'élève, pour retrouver la photo au moment du rendu.
ALTER TABLE carte ADD COLUMN etablissement_id UUID;
ALTER TABLE carte ADD COLUMN image_id UUID;
