-- L'établissement de l'élève est nécessaire pour publier photo.validee (generation-service en a besoin).
-- Il arrive avec l'événement eleves.importes.
ALTER TABLE prise_photo ADD COLUMN etablissement_id UUID;
