// =========================================================
// template-service : initialisation MongoDB
// Exécution : mongosh "mongodb://localhost:27017/cartascol_template" init-mongo.js
// ou montage dans /docker-entrypoint-initdb.d/ du conteneur mongo
// =========================================================

db = db.getSiblingDB('cartascol_template');

db.createCollection('templates', {
  validator: {
    $jsonSchema: {
      bsonType: 'object',
      required: ['_id', 'nom', 'version', 'format', 'champs', 'actif'],
      properties: {
        _id:             { bsonType: 'string' },
        etablissementId: { bsonType: ['string', 'null'], description: 'null = template commun' },
        nom:             { bsonType: 'string', minLength: 1 },
        version:         { bsonType: 'int', minimum: 1 },
        format: {
          bsonType: 'object',
          required: ['largeurMm', 'hauteurMm', 'dpi'],
          properties: {
            largeurMm: { bsonType: ['double', 'int'] },
            hauteurMm: { bsonType: ['double', 'int'] },
            dpi:       { bsonType: 'int' }
          }
        },
        fond:  { bsonType: ['string', 'null'] },
        champs: {
          bsonType: 'array',
          minItems: 2,
          items: {
            bsonType: 'object',
            required: ['cle', 'type', 'x', 'y'],
            properties: {
              cle:     { bsonType: 'string' },
              type:    { enum: ['IMAGE', 'TEXTE', 'QRCODE', 'LOGO'] },
              x:       { bsonType: ['double', 'int'] },
              y:       { bsonType: ['double', 'int'] },
              largeur: { bsonType: ['double', 'int'] },
              hauteur: { bsonType: ['double', 'int'] },
              police:  { bsonType: 'string' },
              taille:  { bsonType: 'int' }
            }
          }
        },
        actif:  { bsonType: 'bool' },
        creeLe: { bsonType: 'date' }
      }
    }
  }
});

db.templates.createIndex({ etablissementId: 1, actif: 1 });
db.templates.createIndex({ nom: 1, version: -1 });

// Template par défaut (format carte bancaire ISO 85,6 x 54 mm)
db.templates.insertOne({
  _id: 'tpl-defaut',
  etablissementId: null,
  nom: 'Carte scolaire standard',
  version: NumberInt(1),
  format: { largeurMm: 85.6, hauteurMm: 54.0, dpi: NumberInt(300) },
  fond: null,
  champs: [
    { cle: 'logo',           type: 'LOGO',   x: 4,  y: 3,  largeur: 12, hauteur: 12 },
    { cle: 'etablissement',  type: 'TEXTE',  x: 18, y: 6,  police: 'Roboto', taille: NumberInt(8) },
    { cle: 'photo',          type: 'IMAGE',  x: 4,  y: 17, largeur: 22, hauteur: 28 },
    { cle: 'nom',            type: 'TEXTE',  x: 30, y: 20, police: 'Roboto', taille: NumberInt(9) },
    { cle: 'prenom',         type: 'TEXTE',  x: 30, y: 26, police: 'Roboto', taille: NumberInt(9) },
    { cle: 'classe',         type: 'TEXTE',  x: 30, y: 32, police: 'Roboto', taille: NumberInt(8) },
    { cle: 'anneeScolaire',  type: 'TEXTE',  x: 30, y: 38, police: 'Roboto', taille: NumberInt(8) },
    { cle: 'matricule',      type: 'QRCODE', x: 66, y: 34, largeur: 16, hauteur: 16 }
  ],
  actif: true,
  creeLe: new Date()
});
