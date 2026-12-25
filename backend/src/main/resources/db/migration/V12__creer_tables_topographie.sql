-- Module topographie : profils issus de l'OCR (corrigés) et résultats de cubature.

CREATE TABLE profil_topo (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    projet_id BIGINT NOT NULL,
    profil VARCHAR(20) NOT NULL,
    position VARCHAR(10) NOT NULL,
    largeur_totale DOUBLE,
    cote_precedente DOUBLE,
    cote_levee DOUBLE,
    confiance_ocr DOUBLE,
    FOREIGN KEY (projet_id) REFERENCES projet(id) ON DELETE CASCADE
);

CREATE INDEX idx_profil_topo_projet ON profil_topo (projet_id);

-- Résultat global d'un calcul de cubature (volumes en m³)
CREATE TABLE cubature_topo (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    projet_id BIGINT NOT NULL,
    nom VARCHAR(150) NOT NULL,
    volume_deblai DOUBLE NOT NULL,
    volume_remblai DOUBLE NOT NULL,
    volume_total DOUBLE NOT NULL,
    volume_net DOUBLE NOT NULL,
    date_calcul DATETIME NOT NULL,
    FOREIGN KEY (projet_id) REFERENCES projet(id) ON DELETE CASCADE
);

CREATE INDEX idx_cubature_topo_projet ON cubature_topo (projet_id);

-- Détail par segment (profil i -> profil i+1)
CREATE TABLE cubature_segment_topo (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    cubature_id BIGINT NOT NULL,
    ordre INT NOT NULL,
    profil_debut VARCHAR(20) NOT NULL,
    profil_fin VARCHAR(20) NOT NULL,
    distance DOUBLE NOT NULL,
    surface_deblai_debut DOUBLE NOT NULL,
    surface_deblai_fin DOUBLE NOT NULL,
    surface_remblai_debut DOUBLE NOT NULL,
    surface_remblai_fin DOUBLE NOT NULL,
    volume_deblai DOUBLE NOT NULL,
    volume_remblai DOUBLE NOT NULL,
    FOREIGN KEY (cubature_id) REFERENCES cubature_topo(id) ON DELETE CASCADE
);

CREATE INDEX idx_cubature_segment_cubature ON cubature_segment_topo (cubature_id);
