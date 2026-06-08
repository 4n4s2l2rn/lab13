-- ═══════════════════════════════════════════════════════════
--  db_setup.sql – Script de création de la base de données
--  MapApplication / Lab 13
-- ═══════════════════════════════════════════════════════════
--
--  Instructions :
--  1. Ouvrir phpMyAdmin (http://localhost/phpmyadmin) ou MySQL CLI
--  2. Exécuter ce script complet
--  3. La base map_db et la table locations seront créées
--
--  Commande CLI :  mysql -u root -p < db_setup.sql
-- ═══════════════════════════════════════════════════════════

-- Créer la base de données si elle n'existe pas
CREATE DATABASE IF NOT EXISTS map_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- Sélectionner la base
USE map_db;

-- ─────────────────────────────────────────────
--  Table : locations
--  Stocke chaque position GPS enregistrée par l'application Android
-- ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS locations (
    id          INT             NOT NULL AUTO_INCREMENT COMMENT 'Identifiant unique (clé primaire)',
    device_id   VARCHAR(64)     NOT NULL               COMMENT 'Identifiant Android de l\'appareil (ANDROID_ID)',
    latitude    DECIMAL(10, 6)  NOT NULL               COMMENT 'Latitude GPS (précision : ~0.1 m)',
    longitude   DECIMAL(10, 6)  NOT NULL               COMMENT 'Longitude GPS (précision : ~0.1 m)',
    created_at  DATETIME        NOT NULL DEFAULT NOW()  COMMENT 'Date/heure d\'enregistrement (serveur)',

    PRIMARY KEY (id),
    INDEX idx_device_id  (device_id),       -- Index pour filtrer par appareil
    INDEX idx_created_at (created_at DESC)  -- Index pour trier par date
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Positions GPS enregistrées par l\'application MapApplication';

-- ─────────────────────────────────────────────
--  Données de test (optionnel)
-- ─────────────────────────────────────────────
INSERT INTO locations (device_id, latitude, longitude, created_at) VALUES
    ('test_device_001', 48.856613, 2.352222, NOW()),       -- Paris – Tour Eiffel
    ('test_device_001', 48.873792, 2.295028, NOW()),       -- Paris – Arc de Triomphe
    ('test_device_002', 33.589886, -7.603869, NOW()),      -- Casablanca
    ('test_device_002', 31.628674, -7.992047, NOW());      -- Marrakech

-- ─────────────────────────────────────────────
--  Vérification
-- ─────────────────────────────────────────────
SELECT
    id,
    device_id,
    ROUND(latitude, 4)  AS lat,
    ROUND(longitude, 4) AS lng,
    created_at
FROM locations
ORDER BY created_at DESC;
