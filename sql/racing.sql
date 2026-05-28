-- =====================================================
--  Script SQL pour XAMPP / phpMyAdmin (MySQL / MariaDB)
--  Base : carracing
-- =====================================================
--  Comment l'importer dans XAMPP :
--   1. Démarrer Apache + MySQL dans le panneau XAMPP.
--   2. Ouvrir http://localhost/phpmyadmin
--   3. Onglet "Importer" -> choisir ce fichier racing.sql -> "Exécuter"
--   (Ou bien : créer une nouvelle base "carracing" puis importer.)
-- =====================================================

CREATE DATABASE IF NOT EXISTS carracing
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE carracing;

-- ---------- Table joueur ----------
DROP TABLE IF EXISTS course;
DROP TABLE IF EXISTS joueur;

CREATE TABLE joueur (
    id       INT AUTO_INCREMENT PRIMARY KEY,
    nom      VARCHAR(50)  NOT NULL UNIQUE,
    prenom   VARCHAR(50),
    password VARCHAR(100) NOT NULL,
    score    INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------- Table course ----------
-- Les courses sont temporaires : créées à l'ouverture d'une room
-- et supprimées automatiquement à la fin du match.
CREATE TABLE course (
    code        VARCHAR(10) PRIMARY KEY,
    nom         VARCHAR(100) NOT NULL,
    creator_id  INT NOT NULL,
    CONSTRAINT fk_course_creator
        FOREIGN KEY (creator_id) REFERENCES joueur(id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------- (Optionnel) Compte de test ----------
-- INSERT INTO joueur (nom, prenom, password) VALUES ('test', 'User', '1234');
