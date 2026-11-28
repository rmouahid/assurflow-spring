-- Données de démonstration — mots de passe documentés dans le README.
-- Un administrateur, deux agents et trois clients, pour se connecter avec chaque rôle
-- dès le premier lancement. Document de conception, section 11.
-- Les mots de passe ne figurent pas ici : seulement leur hash BCrypt (coût 10).

INSERT INTO utilisateur (email, mot_de_passe_hash, nom, prenom, role) VALUES
    ('admin@assurflow.fr',   '$2a$10$et3.I8QExl0onuN0Llst6eX4TJFMtCITrPnUVdgxg3OTIhWoaXwyC', 'Martin', 'Alice', 'ADMIN'),
    ('agent1@assurflow.fr',  '$2a$10$ICOF86lRffnHTmBe.q/PquwvCw9/1sVqyv/BYt2aYzgWz9tY8ke.K', 'Leroy',  'Bruno', 'AGENT'),
    ('agent2@assurflow.fr',  '$2a$10$RRbBhElhW01F38OksQYqEeoWusQMDn0e35VfPJYzPhx/wPS4bVbf6', 'Petit',  'Chloé', 'AGENT'),
    ('client1@assurflow.fr', '$2a$10$I558E2JswoekpnICwqOuWO0dcVZg0SHDFVXyTFgvGSTLFhmfT2SOi', 'Moreau', 'David', 'CLIENT'),
    ('client2@assurflow.fr', '$2a$10$be7E4PkPzzRBm2N2U3LLKOBJ1LZhpex3dWJnlZvZOGZAh2BO6VrVq', 'Garcia', 'Emma',  'CLIENT'),
    ('client3@assurflow.fr', '$2a$10$LaZ2PfRbdQ8swNf66j./Qev/mXJLumtd7RxfSOeLzLwWiDP9IlWUG', 'Benali', 'Farid', 'CLIENT');

-- Profils des trois clients. Le lien passe par l'e-mail (aucun identifiant en dur) ;
-- un INSERT par client pour que les numéros suivent l'ordre : CLI-000001, CLI-000002, CLI-000003.

INSERT INTO client (utilisateur_id, numero_client, adresse, code_postal, ville, date_naissance)
SELECT id, 'CLI-' || LPAD(nextval('seq_numero_client')::text, 6, '0'),
       '12 rue des Lilas', '95000', 'Cergy', DATE '1985-03-14'
FROM utilisateur WHERE email = 'client1@assurflow.fr';

INSERT INTO client (utilisateur_id, numero_client, adresse, code_postal, ville, date_naissance)
SELECT id, 'CLI-' || LPAD(nextval('seq_numero_client')::text, 6, '0'),
       '8 avenue de la République', '69003', 'Lyon', DATE '1992-07-22'
FROM utilisateur WHERE email = 'client2@assurflow.fr';

INSERT INTO client (utilisateur_id, numero_client, adresse, code_postal, ville, date_naissance)
SELECT id, 'CLI-' || LPAD(nextval('seq_numero_client')::text, 6, '0'),
       '27 boulevard Gambetta', '13001', 'Marseille', DATE '1978-11-05'
FROM utilisateur WHERE email = 'client3@assurflow.fr';
