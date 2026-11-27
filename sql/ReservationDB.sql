DROP DATABASE IF EXISTS ReservationDB;
CREATE DATABASE ReservationDB CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE ReservationDB;

CREATE TABLE Utilisateur (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    motDePasse VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER'
) ENGINE = InnoDB;

CREATE TABLE Salle (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    type VARCHAR(50) NOT NULL,
    capacite INT NOT NULL,
    disponible BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE = InnoDB;

CREATE TABLE Reservation (
    id INT AUTO_INCREMENT PRIMARY KEY,
    idUtilisateur INT NOT NULL,
    idSalle INT NOT NULL,
    date DATE NOT NULL,
    heureDebut TIME NOT NULL,
    heureFin TIME NOT NULL,
    motif VARCHAR(255),
    statut VARCHAR(20) NOT NULL DEFAULT 'CONFIRMEE',
    CONSTRAINT fk_reservation_utilisateur FOREIGN KEY (idUtilisateur) REFERENCES Utilisateur (id) ON DELETE CASCADE,
    CONSTRAINT fk_reservation_salle FOREIGN KEY (idSalle) REFERENCES Salle (id) ON DELETE CASCADE,
    CONSTRAINT chk_horaires CHECK (heureFin > heureDebut)
) ENGINE = InnoDB;

CREATE INDEX idx_reservation_salle_date ON Reservation (idSalle, date);

INSERT INTO Utilisateur (nom, email, motDePasse, role) VALUES
('Administrateur', 'admin@ensas.ma', 'admin123', 'ADMIN'),
('Ahmed Haloubi', 'ahmed@ensas.ma', 'ahmed123', 'USER'),
('Riyad El Kihel', 'riyad@ensas.ma', 'riyad123', 'USER'),
('Sara Alaoui', 'sara@ensas.ma', 'sara123', 'USER');

INSERT INTO Salle (nom, type, capacite, disponible) VALUES
('Amphi A', 'Amphithéâtre', 200, TRUE),
('Salle 1', 'Cours', 40, TRUE),
('Atelier 5', 'TP informatique', 30, TRUE),
('Salle de réunion', 'Réunion', 12, TRUE),
('Atelier 4', 'TP informatique', 30, FALSE);

INSERT INTO Reservation (idUtilisateur, idSalle, date, heureDebut, heureFin, motif, statut) VALUES
(2, 3, CURDATE(), '08:30:00', '10:30:00', 'TP Java', 'CONFIRMEE'),
(3, 1, CURDATE(), '14:00:00', '16:00:00', 'Conférence', 'CONFIRMEE'),
(4, 4, CURDATE() + INTERVAL 1 DAY, '10:00:00', '11:00:00', 'Réunion projet', 'ANNULEE');
