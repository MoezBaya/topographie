-- Table projet : entité racine du module topographie.
CREATE TABLE projet (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        nom VARCHAR(150) NOT NULL,
                        description TEXT,
                        date_creation DATETIME DEFAULT CURRENT_TIMESTAMP
);