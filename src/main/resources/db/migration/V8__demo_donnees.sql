-- Données de démonstration métier — dates relatives à la date d'exécution.
-- Document de conception, sections 11 et 15. Les comptes client4 à client15 ont le même mot
-- de passe de démo que ceux de V7 (documenté dans le README) ; seuls les hash sont ici.
--
-- Règles respectées (les mêmes que dans les services) :
--   * toutes les dates sont exprimées par rapport à CURRENT_DATE : la démo n'est jamais « expirée » ;
--   * numéros (CLI-, CTR-, PAY-, SIN-) tirés des séquences des générateurs nextNumero() :
--     un contrat créé ensuite par l'application n'aura jamais un numéro déjà utilisé ;
--   * garanties de chaque contrat parmi celles du type ; prime = prix de base + tarifs des garanties ;
--   * échéances : 12, 4 ou 1, montant = prime / nombre tronqué au centime, reste sur la dernière ;
--   * sinistres seulement sur des contrats actifs, garantie du contrat, survenus pendant le contrat,
--     indemnisation <= plafond - franchise, historique de statut complet ;
--   * aucun identifiant écrit en dur : tout passe par les e-mails, les codes et les numéros.
-- Vérifié sans base de données par DemoDonneesMigrationTest.

-- 1. Clients 4 à 15 ------------------------------------------------------------------------

INSERT INTO utilisateur (email, mot_de_passe_hash, nom, prenom, telephone, role) VALUES
    ('client4@assurflow.fr', '$2a$10$oiIeFHY28PjL9uq1cYLsBeAvyPNOwgEME4I8FVsAkCI0tuLxGGrYK', 'Bernard', 'Lucas', '0612345604', 'CLIENT'),
    ('client5@assurflow.fr', '$2a$10$e.XAwzZsf7wtycVsGBhPOuYyJG5ipiD0ixpzCMdR2TchmACFa/lmS', 'Dubois', 'Camille', '0612345605', 'CLIENT'),
    ('client6@assurflow.fr', '$2a$10$x2TgcX6I7y/bYntf2wSUx.ma2voK.7.8ElAGKB7NjT/PR2/LmIuga', 'Lambert', 'Hugo', '0612345606', 'CLIENT'),
    ('client7@assurflow.fr', '$2a$10$.u2KFL9l/QzwFOSpXMlrU.OY5gayNlUhWnbtIClHg7.ay41vJEaBi', 'Rousseau', 'Léa', '0612345607', 'CLIENT'),
    ('client8@assurflow.fr', '$2a$10$nZpdhii9UR8UVPUZrzMBDeo04CGzqf1iYjUdDz1OlyXlTVyz/CV9a', 'Fontaine', 'Thomas', '0612345608', 'CLIENT'),
    ('client9@assurflow.fr', '$2a$10$WJnrfUup8Ku9vspIbkKre.o3sfcEXgwmBmpkIYcA.7BTPv72rlrQe', 'Chevalier', 'Sarah', '0612345609', 'CLIENT'),
    ('client10@assurflow.fr', '$2a$10$ICnV2xynlH4oMZDY.Fogf.D64Gb/SMmRAuRnmP88jS4ZeIT3.K.BC', 'Girard', 'Mathieu', '0612345610', 'CLIENT'),
    ('client11@assurflow.fr', '$2a$10$Gjdy3TScIE4pMqJ7m532HuptS0tAkYFSyro7pyJFj1gDBprFSpdle', 'Mercier', 'Inès', '0612345611', 'CLIENT'),
    ('client12@assurflow.fr', '$2a$10$ZuIsLbLyLE8dEghTcciEyecjegWBg9eAE9BtU8TK8ZI93VGLdqQa.', 'Faure', 'Julien', '0612345612', 'CLIENT'),
    ('client13@assurflow.fr', '$2a$10$hTAwTCnBY85Z0GOozqVxyeHHKQQWWnKXVv0QGDHRhmhUAECHWTSiq', 'André', 'Manon', '0612345613', 'CLIENT'),
    ('client14@assurflow.fr', '$2a$10$Fglvo6IY0vxHdbKOaa8Wbe1Z8tuMfmDf3wjKx1RkO.vR4jFUHfwM6', 'Lefèvre', 'Antoine', '0612345614', 'CLIENT'),
    ('client15@assurflow.fr', '$2a$10$gsSbu.S6WyecV30Y4tLJjuT.F9FPr/otpSqDWmLjVFdno8lJBeAyS', 'Haddad', 'Nora', '0612345615', 'CLIENT');

INSERT INTO client (utilisateur_id, numero_client, adresse, code_postal, ville, date_naissance)
SELECT u.id, 'CLI-' || LPAD(nextval('seq_numero_client')::text, 6, '0'), d.adresse, d.code_postal, d.ville, d.naissance
FROM (VALUES
    (4, 'client4@assurflow.fr', '3 place du Marché', '75011', 'Paris', DATE '1990-02-18'),
    (5, 'client5@assurflow.fr', '15 rue Victor Hugo', '33000', 'Bordeaux', DATE '1988-09-03'),
    (6, 'client6@assurflow.fr', '42 avenue Jean Jaurès', '31000', 'Toulouse', DATE '1975-12-11'),
    (7, 'client7@assurflow.fr', '7 impasse des Tilleuls', '44000', 'Nantes', DATE '1995-05-27'),
    (8, 'client8@assurflow.fr', '21 rue Nationale', '59000', 'Lille', DATE '1983-01-30'),
    (9, 'client9@assurflow.fr', '5 quai de la Seine', '76000', 'Rouen', DATE '1979-06-14'),
    (10, 'client10@assurflow.fr', '18 rue de la Paix', '67000', 'Strasbourg', DATE '1968-10-09'),
    (11, 'client11@assurflow.fr', '9 allée des Pins', '06000', 'Nice', DATE '1998-03-21'),
    (12, 'client12@assurflow.fr', '33 boulevard Carnot', '21000', 'Dijon', DATE '1986-08-02'),
    (13, 'client13@assurflow.fr', '11 rue du Port', '29200', 'Brest', DATE '1991-11-16'),
    (14, 'client14@assurflow.fr', '64 cours Lafayette', '69003', 'Lyon', DATE '1972-04-25'),
    (15, 'client15@assurflow.fr', '2 rue des Écoles', '95000', 'Cergy', DATE '1999-07-08')
) AS d (ordre, email, adresse, code_postal, ville, naissance)
JOIN utilisateur u ON u.email = d.email
ORDER BY d.ordre;

-- 2. Contrats -------------------------------------------------------------------------------
-- debut : décalage par rapport à aujourd'hui (NULL pour un renouvellement : lendemain de la fin
-- du contrat d'origine). echeances : ECHEANCES (12/4/1 échéances), RESILIATION (payées avant la
-- résiliation, annulées après) ou AUCUNE (demande en attente ou refusée). impayes : nombre des
-- dernières échéances passées laissées EN_ATTENTE (donc en retard).

CREATE TEMPORARY TABLE demo_contrat (
    ordre       INT PRIMARY KEY,
    email       VARCHAR(255) NOT NULL,
    type_code   VARCHAR(30)  NOT NULL,
    garanties   TEXT[]       NOT NULL,
    debut       INTERVAL,
    frequence   VARCHAR(15)  NOT NULL,
    statut      VARCHAR(15)  NOT NULL,
    motif       VARCHAR(500),
    echeances   VARCHAR(15)  NOT NULL,
    impayes     INT          NOT NULL,
    resiliation INTERVAL,
    agent_email VARCHAR(255),
    origine     INT,
    numero      VARCHAR(20),
    date_debut  DATE,
    contrat_id  BIGINT
);

INSERT INTO demo_contrat (ordre, email, type_code, garanties, debut, frequence, statut, motif,
                          echeances, impayes, resiliation, agent_email, origine) VALUES
    (1, 'client1@assurflow.fr', 'AUTO', ARRAY['RC', 'VOL', 'ASSISTANCE'], INTERVAL '-11 months +10 days', 'MENSUELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent1@assurflow.fr', NULL),
    (2, 'client1@assurflow.fr', 'HABITATION', ARRAY['RC', 'INCENDIE', 'DEGATS_EAUX'], INTERVAL '-5 months', 'ANNUELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent1@assurflow.fr', NULL),
    (3, 'client1@assurflow.fr', 'VOYAGE', ARRAY['ACCIDENT', 'ASSISTANCE'], INTERVAL '+10 days', 'ANNUELLE', 'EN_ATTENTE', NULL, 'AUCUNE', 0, NULL, NULL, NULL),
    (4, 'client2@assurflow.fr', 'AUTO', ARRAY['RC', 'ACCIDENT'], INTERVAL '-8 months', 'MENSUELLE', 'ACTIF', NULL, 'ECHEANCES', 2, NULL, 'agent2@assurflow.fr', NULL),
    (5, 'client2@assurflow.fr', 'SANTE', ARRAY['ACCIDENT', 'ASSISTANCE'], INTERVAL '-14 months', 'MENSUELLE', 'EXPIRE', NULL, 'ECHEANCES', 0, NULL, 'agent2@assurflow.fr', NULL),
    (6, 'client2@assurflow.fr', 'SANTE', ARRAY['ACCIDENT', 'ASSISTANCE'], NULL, 'MENSUELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent2@assurflow.fr', 5),
    (7, 'client3@assurflow.fr', 'PRO', ARRAY['RC', 'VOL', 'INCENDIE', 'ACCIDENT'], INTERVAL '-10 months', 'TRIMESTRIELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent1@assurflow.fr', NULL),
    (8, 'client3@assurflow.fr', 'AUTO', ARRAY['RC'], INTERVAL '-7 months', 'MENSUELLE', 'SUSPENDU', 'Impayés : trois échéances non réglées.', 'ECHEANCES', 3, NULL, 'agent1@assurflow.fr', NULL),
    (9, 'client4@assurflow.fr', 'HABITATION', ARRAY['RC', 'VOL', 'INCENDIE', 'DEGATS_EAUX', 'ASSISTANCE'], INTERVAL '-3 months', 'MENSUELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent2@assurflow.fr', NULL),
    (10, 'client4@assurflow.fr', 'AUTO', ARRAY['RC', 'VOL', 'INCENDIE'], INTERVAL '-9 months', 'MENSUELLE', 'RESILIE', 'Vente du véhicule à la demande du client.', 'RESILIATION', 0, INTERVAL '-2 months', 'agent2@assurflow.fr', NULL),
    (11, 'client5@assurflow.fr', 'VOYAGE', ARRAY['RC', 'ASSISTANCE'], INTERVAL '-1 month', 'ANNUELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent1@assurflow.fr', NULL),
    (12, 'client5@assurflow.fr', 'HABITATION', ARRAY['RC', 'INCENDIE'], INTERVAL '+0 days', 'MENSUELLE', 'EN_ATTENTE', NULL, 'AUCUNE', 0, NULL, NULL, NULL),
    (13, 'client6@assurflow.fr', 'SANTE', ARRAY['ACCIDENT'], INTERVAL '-6 months', 'TRIMESTRIELLE', 'ACTIF', NULL, 'ECHEANCES', 1, NULL, 'agent2@assurflow.fr', NULL),
    (14, 'client6@assurflow.fr', 'PRO', ARRAY['RC', 'DEGATS_EAUX'], INTERVAL '+15 days', 'MENSUELLE', 'RESILIE', 'Dossier incomplet : extrait Kbis manquant.', 'AUCUNE', 0, NULL, 'agent1@assurflow.fr', NULL),
    (15, 'client7@assurflow.fr', 'AUTO', ARRAY['RC', 'VOL', 'ACCIDENT', 'ASSISTANCE'], INTERVAL '-4 months', 'MENSUELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent1@assurflow.fr', NULL),
    (16, 'client7@assurflow.fr', 'HABITATION', ARRAY['RC', 'VOL', 'DEGATS_EAUX'], INTERVAL '-13 months', 'ANNUELLE', 'EXPIRE', NULL, 'ECHEANCES', 0, NULL, 'agent1@assurflow.fr', NULL),
    (17, 'client8@assurflow.fr', 'HABITATION', ARRAY['RC', 'INCENDIE', 'DEGATS_EAUX'], INTERVAL '-11 months +20 days', 'MENSUELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent2@assurflow.fr', NULL),
    (18, 'client8@assurflow.fr', 'VOYAGE', ARRAY['RC', 'VOL', 'ACCIDENT'], INTERVAL '-2 months', 'ANNUELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent2@assurflow.fr', NULL),
    (19, 'client9@assurflow.fr', 'PRO', ARRAY['RC', 'VOL', 'INCENDIE', 'DEGATS_EAUX', 'ACCIDENT'], INTERVAL '-9 months', 'MENSUELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent1@assurflow.fr', NULL),
    (20, 'client9@assurflow.fr', 'AUTO', ARRAY['RC', 'VOL'], INTERVAL '+5 days', 'MENSUELLE', 'EN_ATTENTE', NULL, 'AUCUNE', 0, NULL, 'agent1@assurflow.fr', NULL),
    (21, 'client10@assurflow.fr', 'SANTE', ARRAY['ACCIDENT', 'ASSISTANCE'], INTERVAL '-7 months', 'MENSUELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent2@assurflow.fr', NULL),
    (22, 'client10@assurflow.fr', 'HABITATION', ARRAY['RC', 'VOL'], INTERVAL '-6 months', 'MENSUELLE', 'RESILIE', 'Déménagement à l''étranger.', 'RESILIATION', 0, INTERVAL '-1 month', 'agent2@assurflow.fr', NULL),
    (23, 'client11@assurflow.fr', 'AUTO', ARRAY['RC', 'INCENDIE', 'ASSISTANCE'], INTERVAL '-10 months', 'TRIMESTRIELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent1@assurflow.fr', NULL),
    (24, 'client12@assurflow.fr', 'HABITATION', ARRAY['RC', 'VOL', 'INCENDIE', 'DEGATS_EAUX'], INTERVAL '-8 months', 'MENSUELLE', 'SUSPENDU', 'Impayés : deux échéances non réglées.', 'ECHEANCES', 2, NULL, 'agent2@assurflow.fr', NULL),
    (25, 'client12@assurflow.fr', 'VOYAGE', ARRAY['ACCIDENT', 'ASSISTANCE'], INTERVAL '+20 days', 'ANNUELLE', 'EN_ATTENTE', NULL, 'AUCUNE', 0, NULL, NULL, NULL),
    (26, 'client13@assurflow.fr', 'PRO', ARRAY['RC', 'INCENDIE', 'ACCIDENT'], INTERVAL '-5 months', 'TRIMESTRIELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent1@assurflow.fr', NULL),
    (27, 'client14@assurflow.fr', 'AUTO', ARRAY['RC', 'VOL', 'INCENDIE', 'ACCIDENT'], INTERVAL '-15 months', 'ANNUELLE', 'EXPIRE', NULL, 'ECHEANCES', 0, NULL, 'agent2@assurflow.fr', NULL),
    (28, 'client14@assurflow.fr', 'AUTO', ARRAY['RC', 'VOL', 'INCENDIE', 'ACCIDENT'], NULL, 'ANNUELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent2@assurflow.fr', 27),
    (29, 'client15@assurflow.fr', 'SANTE', ARRAY['ACCIDENT'], INTERVAL '-1 month', 'MENSUELLE', 'ACTIF', NULL, 'ECHEANCES', 0, NULL, 'agent1@assurflow.fr', NULL),
    (30, 'client15@assurflow.fr', 'HABITATION', ARRAY['RC', 'DEGATS_EAUX', 'ASSISTANCE'], INTERVAL '-4 months', 'MENSUELLE', 'ACTIF', NULL, 'ECHEANCES', 1, NULL, 'agent1@assurflow.fr', NULL);

UPDATE demo_contrat SET date_debut = (CURRENT_DATE + debut)::date WHERE origine IS NULL;

-- Renouvellement : commence le lendemain de la fin du contrat d'origine (fin = début + 1 an - 1 jour).
UPDATE demo_contrat d SET date_debut = (o.date_debut + INTERVAL '1 year')::date
FROM demo_contrat o WHERE d.origine = o.ordre;

UPDATE demo_contrat d SET numero = n.numero
FROM (SELECT o.ordre,
             'CTR-' || EXTRACT(YEAR FROM CURRENT_DATE)::int || '-'
                 || LPAD(nextval('seq_numero_contrat')::text, 6, '0') AS numero
      FROM (SELECT ordre FROM demo_contrat ORDER BY ordre) o) n
WHERE n.ordre = d.ordre;

INSERT INTO contrat (numero, client_id, type_assurance_id, agent_id, date_debut, date_fin, prime,
                     frequence_paiement, statut, motif_statut, date_creation)
SELECT d.numero, c.id, t.id, a.id, d.date_debut, (d.date_debut + INTERVAL '1 year' - INTERVAL '1 day')::date, 0,
       d.frequence, d.statut, d.motif, LEAST(d.date_debut - 7, CURRENT_DATE - 1) + TIME '09:30'
FROM demo_contrat d
JOIN utilisateur u ON u.email = d.email
JOIN client c ON c.utilisateur_id = u.id
JOIN type_assurance t ON t.code = d.type_code
LEFT JOIN utilisateur a ON a.email = d.agent_email
ORDER BY d.ordre;

UPDATE demo_contrat d SET contrat_id = c.id FROM contrat c WHERE c.numero = d.numero;

UPDATE contrat c SET contrat_origine_id = o.contrat_id
FROM demo_contrat d JOIN demo_contrat o ON o.ordre = d.origine
WHERE c.id = d.contrat_id;

-- Garanties : seulement celles proposées par le type (la jointure sur type_assurance_garantie le garantit).
INSERT INTO contrat_garantie (contrat_id, garantie_id)
SELECT d.contrat_id, g.id
FROM demo_contrat d
CROSS JOIN LATERAL unnest(d.garanties) AS choix (code)
JOIN garantie g ON g.code = choix.code
JOIN type_assurance t ON t.code = d.type_code
JOIN type_assurance_garantie tg ON tg.type_assurance_id = t.id AND tg.garantie_id = g.id;

-- Prime = prix de base du type + somme des tarifs annuels des garanties (ContratService.calculerPrime).
UPDATE contrat c SET prime = t.prix_base + s.total
FROM demo_contrat d
JOIN type_assurance t ON t.code = d.type_code
JOIN (SELECT cg.contrat_id, SUM(g.tarif_annuel) AS total
      FROM contrat_garantie cg JOIN garantie g ON g.id = cg.garantie_id
      GROUP BY cg.contrat_id) s ON s.contrat_id = d.contrat_id
WHERE c.id = d.contrat_id;

-- 3. Échéances (PaiementService.genererEcheances) --------------------------------------------

INSERT INTO paiement (reference, contrat_id, montant, date_echeance, date_paiement, mode_paiement, statut)
SELECT 'PAY-' || EXTRACT(YEAR FROM CURRENT_DATE)::int || '-'
           || LPAD(nextval('seq_reference_paiement')::text, 6, '0'),
       e.contrat_id, e.montant, e.date_echeance,
       CASE WHEN e.statut = 'PAYE' THEN LEAST(e.date_echeance + (e.i % 4), CURRENT_DATE) END,
       CASE WHEN e.statut = 'PAYE' THEN (ARRAY['PRELEVEMENT', 'CARTE', 'VIREMENT', 'CHEQUE'])[1 + e.i % 4] END,
       e.statut
FROM (
    SELECT r.*,
           CASE
               WHEN r.echeances = 'RESILIATION' THEN
                   CASE WHEN r.date_echeance < (CURRENT_DATE + r.resiliation)::date THEN 'PAYE' ELSE 'ANNULE' END
               WHEN r.date_echeance < CURRENT_DATE AND r.rang_passe > r.impayes THEN 'PAYE'
               ELSE 'EN_ATTENTE'
           END AS statut
    FROM (
        SELECT x.*,
               CASE WHEN x.date_echeance < CURRENT_DATE THEN
                   row_number() OVER (PARTITION BY x.contrat_id, x.date_echeance < CURRENT_DATE
                                      ORDER BY x.date_echeance DESC)
               END AS rang_passe
        FROM (
            SELECT d.contrat_id, d.echeances, d.impayes, d.resiliation, s.i,
                   (d.date_debut + make_interval(months => s.i * (12 / s.n)))::date AS date_echeance,
                   CASE WHEN s.i < s.n - 1 THEN trunc(c.prime / s.n, 2)
                        ELSE c.prime - trunc(c.prime / s.n, 2) * (s.n - 1) END AS montant
            FROM demo_contrat d
            JOIN contrat c ON c.id = d.contrat_id
            CROSS JOIN LATERAL (
                SELECT serie.i, CASE d.frequence WHEN 'MENSUELLE' THEN 12 WHEN 'TRIMESTRIELLE' THEN 4 ELSE 1 END AS n
                FROM generate_series(0, CASE d.frequence WHEN 'MENSUELLE' THEN 11 WHEN 'TRIMESTRIELLE' THEN 3 ELSE 0 END)
                     AS serie (i)
            ) s
            WHERE d.echeances <> 'AUCUNE'
        ) x
    ) r
) e
ORDER BY e.contrat_id, e.date_echeance;

-- 4. Sinistres -------------------------------------------------------------------------------
-- jours : survenance il y a N jours. Déclaration le lendemain, prise en charge un jour après,
-- décision (acceptation ou refus) quatre jours après la déclaration, indemnisation huit jours après.

CREATE TEMPORARY TABLE demo_sinistre (
    ordre         INT PRIMARY KEY,
    contrat       INT            NOT NULL,
    garantie      VARCHAR(30)    NOT NULL,
    type_sinistre VARCHAR(25)    NOT NULL,
    jours         INT            NOT NULL,
    montant       NUMERIC(12, 2) NOT NULL,
    statut        VARCHAR(15)    NOT NULL,
    indemnisation NUMERIC(12, 2),
    motif         VARCHAR(500),
    agent_email   VARCHAR(255),
    description   TEXT           NOT NULL,
    numero        VARCHAR(20)
);

INSERT INTO demo_sinistre (ordre, contrat, garantie, type_sinistre, jours, montant, statut,
                           indemnisation, motif, agent_email, description) VALUES
    (1, 1, 'VOL', 'VOL', 120, 1800.00, 'INDEMNISE', 1650.00, NULL, 'agent1@assurflow.fr', 'Vol de l''autoradio et dégradation de la portière conducteur sur le parking de la gare.'),
    (2, 1, 'ASSISTANCE', 'AUTRE', 20, 250.00, 'EN_ANALYSE', NULL, NULL, 'agent1@assurflow.fr', 'Panne moteur sur l''autoroute A15, remorquage jusqu''au garage le plus proche.'),
    (3, 2, 'DEGATS_EAUX', 'DEGAT_DES_EAUX', 60, 3200.00, 'ACCEPTE', NULL, NULL, 'agent1@assurflow.fr', 'Fuite de la canalisation de la salle de bain, plafond du séjour endommagé.'),
    (4, 2, 'INCENDIE', 'INCENDIE', 5, 8500.00, 'DECLARE', NULL, NULL, NULL, 'Départ de feu dans la cuisine, hotte et meubles hauts détruits.'),
    (5, 4, 'ACCIDENT', 'ACCIDENT', 150, 4200.00, 'INDEMNISE', 4000.00, NULL, 'agent2@assurflow.fr', 'Collision à un carrefour, aile avant et phare droits à remplacer.'),
    (6, 4, 'RC', 'ACCIDENT', 30, 1200.00, 'REFUSE', NULL, 'Le conducteur au moment de l''accident n''était pas déclaré au contrat.', 'agent2@assurflow.fr', 'Accrochage d''un véhicule en stationnement par un ami qui conduisait la voiture.'),
    (7, 6, 'ACCIDENT', 'ACCIDENT', 40, 950.00, 'INDEMNISE', 750.00, NULL, 'agent2@assurflow.fr', 'Chute dans l''escalier, entorse de la cheville et séances de kinésithérapie.'),
    (8, 7, 'VOL', 'VOL', 200, 6500.00, 'INDEMNISE', 6000.00, NULL, 'agent1@assurflow.fr', 'Cambriolage de l''atelier : outillage et ordinateur portable volés.'),
    (9, 7, 'INCENDIE', 'INCENDIE', 90, 15000.00, 'EN_ANALYSE', NULL, NULL, 'agent1@assurflow.fr', 'Court-circuit dans le local technique, machine de production hors service.'),
    (10, 7, 'ACCIDENT', 'ACCIDENT', 10, 2300.00, 'DECLARE', NULL, NULL, NULL, 'Un employé s''est blessé en déchargeant une livraison.'),
    (11, 9, 'DEGATS_EAUX', 'DEGAT_DES_EAUX', 45, 2100.00, 'INDEMNISE', 1800.00, NULL, 'agent2@assurflow.fr', 'Infiltration par la toiture après un orage, peintures de la chambre à refaire.'),
    (12, 9, 'VOL', 'VOL', 15, 900.00, 'EN_ANALYSE', NULL, NULL, 'agent2@assurflow.fr', 'Vol d''un vélo électrique dans la cave fermée à clé.'),
    (13, 11, 'ASSISTANCE', 'ANNULATION_VOYAGE', 12, 600.00, 'REFUSE', NULL, 'Le motif d''annulation n''est pas couvert par les garanties du contrat.', 'agent1@assurflow.fr', 'Annulation d''un séjour à Lisbonne pour raisons professionnelles.'),
    (14, 13, 'ACCIDENT', 'ACCIDENT', 70, 1500.00, 'ACCEPTE', NULL, NULL, 'agent2@assurflow.fr', 'Fracture du poignet lors d''une chute à vélo, plâtre et rééducation.'),
    (15, 15, 'VOL', 'VOL', 50, 3000.00, 'INDEMNISE', 2850.00, NULL, 'agent1@assurflow.fr', 'Vol du véhicule dans la rue, retrouvé deux jours plus tard sans les jantes.'),
    (16, 15, 'ACCIDENT', 'BRIS_DE_GLACE', 8, 450.00, 'DECLARE', NULL, NULL, NULL, 'Pare-brise fissuré par un gravillon sur la route départementale.'),
    (17, 17, 'INCENDIE', 'INCENDIE', 100, 12000.00, 'REFUSE', NULL, 'Déclaration hors délai et sans attestation des pompiers.', 'agent2@assurflow.fr', 'Incendie du garage attenant à la maison.'),
    (18, 19, 'ACCIDENT', 'ACCIDENT', 130, 5200.00, 'ACCEPTE', NULL, NULL, 'agent1@assurflow.fr', 'Accident de manutention d''un salarié, arrêt de travail de trois semaines.'),
    (19, 21, 'ACCIDENT', 'ACCIDENT', 25, 700.00, 'EN_ANALYSE', NULL, NULL, 'agent2@assurflow.fr', 'Blessure au genou lors d''une randonnée, consultations et radiographies.'),
    (20, 26, 'RC', 'AUTRE', 3, 1100.00, 'DECLARE', NULL, NULL, NULL, 'Un client a glissé sur le sol mouillé de la boutique et réclame un dédommagement.');

UPDATE demo_sinistre d SET numero = n.numero
FROM (SELECT o.ordre,
             'SIN-' || EXTRACT(YEAR FROM CURRENT_DATE)::int || '-'
                 || LPAD(nextval('seq_numero_sinistre')::text, 6, '0') AS numero
      FROM (SELECT ordre FROM demo_sinistre ORDER BY ordre) o) n
WHERE n.ordre = d.ordre;

INSERT INTO sinistre (numero, contrat_id, garantie_id, agent_traitant_id, type_sinistre, date_survenance,
                      date_declaration, description, montant_estime, statut, montant_indemnisation,
                      motif_refus, date_decision)
SELECT s.numero, c.contrat_id, g.id, a.id, s.type_sinistre, CURRENT_DATE - s.jours,
       (CURRENT_DATE - s.jours + 1) + TIME '10:15', s.description, s.montant, s.statut, s.indemnisation,
       s.motif,
       CASE WHEN s.statut IN ('ACCEPTE', 'REFUSE', 'INDEMNISE') THEN (CURRENT_DATE - s.jours + 5) + TIME '16:00' END
FROM demo_sinistre s
JOIN demo_contrat c ON c.ordre = s.contrat
JOIN garantie g ON g.code = s.garantie
LEFT JOIN utilisateur a ON a.email = s.agent_email
ORDER BY s.ordre;

-- Historique de statut : une ligne par étape franchie, comme SinistreService.
INSERT INTO historique_statut_sinistre (sinistre_id, ancien_statut, nouveau_statut, auteur_id, date_changement, commentaire)
SELECT si.id, NULL, 'DECLARE', cl.utilisateur_id, si.date_declaration, NULL
FROM demo_sinistre s
JOIN sinistre si ON si.numero = s.numero
JOIN demo_contrat dc ON dc.ordre = s.contrat
JOIN contrat c ON c.id = dc.contrat_id
JOIN client cl ON cl.id = c.client_id
UNION ALL
SELECT si.id, 'DECLARE', 'EN_ANALYSE', si.agent_traitant_id, (CURRENT_DATE - s.jours + 2) + TIME '09:00', NULL
FROM demo_sinistre s JOIN sinistre si ON si.numero = s.numero
WHERE s.statut IN ('EN_ANALYSE', 'ACCEPTE', 'REFUSE', 'INDEMNISE')
UNION ALL
SELECT si.id, 'EN_ANALYSE', 'ACCEPTE', si.agent_traitant_id, si.date_decision, NULL
FROM demo_sinistre s JOIN sinistre si ON si.numero = s.numero
WHERE s.statut IN ('ACCEPTE', 'INDEMNISE')
UNION ALL
SELECT si.id, 'EN_ANALYSE', 'REFUSE', si.agent_traitant_id, si.date_decision, s.motif
FROM demo_sinistre s JOIN sinistre si ON si.numero = s.numero
WHERE s.statut = 'REFUSE'
UNION ALL
SELECT si.id, 'ACCEPTE', 'INDEMNISE', si.agent_traitant_id, (CURRENT_DATE - s.jours + 9) + TIME '11:00',
       replace(to_char(s.indemnisation, 'FM9999999990.00'), '.', ',') || ' €'
FROM demo_sinistre s JOIN sinistre si ON si.numero = s.numero
WHERE s.statut = 'INDEMNISE';

-- Commentaires : visibles du client ou internes. jours : nombre de jours après la déclaration.
INSERT INTO commentaire_sinistre (sinistre_id, auteur_id, contenu, visible_client, date_creation)
SELECT si.id, u.id, d.contenu, d.visible, si.date_declaration + make_interval(days => d.jours)
FROM (VALUES
    (1, 'agent1@assurflow.fr', 'Facture de réparation reçue, indemnisation validée.', TRUE, 6),
    (3, 'agent1@assurflow.fr', 'Rapport du plombier conforme, prise en charge accordée.', TRUE, 4),
    (6, 'agent2@assurflow.fr', 'Conducteur non déclaré : vérifié auprès du client par téléphone.', FALSE, 3),
    (9, 'agent1@assurflow.fr', 'Expertise demandée au cabinet partenaire, attente du rapport.', FALSE, 2),
    (9, 'agent1@assurflow.fr', 'Votre dossier est en cours d''expertise, nous revenons vers vous rapidement.', TRUE, 2),
    (14, 'agent2@assurflow.fr', 'Certificat médical reçu. Merci d''envoyer les factures de rééducation.', TRUE, 4),
    (17, 'agent2@assurflow.fr', 'Déclaration reçue trois mois après les faits.', FALSE, 1),
    (18, 'agent1@assurflow.fr', 'Déclaration d''accident du travail jointe au dossier.', FALSE, 2)
) AS d (sinistre, auteur, contenu, visible, jours)
JOIN demo_sinistre s ON s.ordre = d.sinistre
JOIN sinistre si ON si.numero = s.numero
JOIN utilisateur u ON u.email = d.auteur;

DROP TABLE demo_sinistre;
DROP TABLE demo_contrat;
