-- Référentiel : les 5 types d'assurance et les 6 garanties du sujet, leurs liaisons,
-- et les documents à fournir par type de sinistre. Document de conception, sections 6 et 7.4.
-- Les descriptions sont lues par l'assistant IA pour expliquer les garanties.
-- Aucun identifiant n'est écrit en dur : les liaisons passent par les codes.

INSERT INTO type_assurance (code, nom, description, prix_base) VALUES
    ('AUTO', 'Assurance automobile',
     'Protège votre véhicule et vous protège en tant que conducteur. Elle propose la responsabilité civile, le vol, l''incendie, l''accident et l''assistance.',
     300.00),
    ('HABITATION', 'Assurance habitation',
     'Protège votre logement et son contenu. Elle propose la responsabilité civile, le vol, l''incendie, les dégâts des eaux et l''assistance.',
     150.00),
    ('SANTE', 'Assurance santé',
     'Vous aide face aux conséquences d''un accident ou d''un imprévu de santé. Elle propose la garantie accident et l''assistance.',
     400.00),
    ('VOYAGE', 'Assurance voyage',
     'Vous protège pendant vos déplacements. Elle propose la responsabilité civile, le vol, l''accident et l''assistance.',
     50.00),
    ('PRO', 'Assurance professionnelle',
     'Protège l''activité et les locaux d''un professionnel. Elle propose la responsabilité civile, le vol, l''incendie, les dégâts des eaux et l''accident.',
     500.00);

INSERT INTO garantie (code, nom, description, plafond, franchise, tarif_annuel) VALUES
    ('RC', 'Responsabilité civile',
     'Prend en charge les dommages corporels ou matériels que vous causez involontairement à une autre personne.',
     1000000.00, 0.00, 80.00),
    ('VOL', 'Vol',
     'Rembourse les biens volés ou détériorés lors d''un vol ou d''une tentative de vol.',
     20000.00, 150.00, 60.00),
    ('INCENDIE', 'Incendie',
     'Couvre les dommages causés par un incendie.',
     200000.00, 300.00, 70.00),
    ('ACCIDENT', 'Accident',
     'Prend en charge les conséquences d''un accident : dommages à vos biens et blessures corporelles dont vous êtes victime.',
     50000.00, 200.00, 90.00),
    ('DEGATS_EAUX', 'Dégâts des eaux',
     'Couvre les dommages causés par une fuite, une rupture de canalisation ou une infiltration d''eau.',
     30000.00, 150.00, 50.00),
    ('ASSISTANCE', 'Assistance',
     'Apporte une aide en cas d''imprévu : dépannage, transport ou hébergement temporaire, selon la situation.',
     5000.00, 0.00, 30.00);

-- Garanties disponibles par type (21 liaisons).
INSERT INTO type_assurance_garantie (type_assurance_id, garantie_id)
SELECT t.id, g.id
FROM type_assurance t
JOIN garantie g ON (t.code, g.code) IN (
    ('AUTO', 'RC'), ('AUTO', 'VOL'), ('AUTO', 'INCENDIE'), ('AUTO', 'ACCIDENT'), ('AUTO', 'ASSISTANCE'),
    ('HABITATION', 'RC'), ('HABITATION', 'VOL'), ('HABITATION', 'INCENDIE'), ('HABITATION', 'DEGATS_EAUX'), ('HABITATION', 'ASSISTANCE'),
    ('SANTE', 'ACCIDENT'), ('SANTE', 'ASSISTANCE'),
    ('VOYAGE', 'RC'), ('VOYAGE', 'VOL'), ('VOYAGE', 'ACCIDENT'), ('VOYAGE', 'ASSISTANCE'),
    ('PRO', 'RC'), ('PRO', 'VOL'), ('PRO', 'INCENDIE'), ('PRO', 'DEGATS_EAUX'), ('PRO', 'ACCIDENT')
);

-- Documents à fournir par type de sinistre (20 lignes). type_sinistre = nom de l'enum TypeSinistre.
INSERT INTO piece_requise (type_sinistre, libelle) VALUES
    ('ACCIDENT', 'Constat amiable'),
    ('ACCIDENT', 'Photos des dommages'),
    ('ACCIDENT', 'Devis ou facture de réparation'),
    ('VOL', 'Récépissé de dépôt de plainte'),
    ('VOL', 'Factures des biens volés'),
    ('INCENDIE', 'Attestation des pompiers'),
    ('INCENDIE', 'Photos des dommages'),
    ('INCENDIE', 'Liste des biens endommagés avec factures'),
    ('DEGAT_DES_EAUX', 'Constat de dégât des eaux'),
    ('DEGAT_DES_EAUX', 'Photos des dommages'),
    ('DEGAT_DES_EAUX', 'Devis ou facture de réparation'),
    ('BRIS_DE_GLACE', 'Photos des dommages'),
    ('BRIS_DE_GLACE', 'Facture de remplacement'),
    ('CATASTROPHE_NATURELLE', 'Photos des dommages'),
    ('CATASTROPHE_NATURELLE', 'Liste des biens endommagés avec factures'),
    ('MALADIE', 'Ordonnance'),
    ('MALADIE', 'Feuille de soins ou facture médicale'),
    ('ANNULATION_VOYAGE', 'Justificatif de réservation'),
    ('ANNULATION_VOYAGE', 'Justificatif du motif d''annulation'),
    ('AUTRE', 'Tout document décrivant le sinistre');
