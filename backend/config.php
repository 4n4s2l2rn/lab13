<?php
/**
 * config.php – Configuration de la connexion MySQL
 *
 * Placez ce fichier dans : htdocs/map_backend/config.php  (XAMPP/WAMP)
 * ou dans : /var/www/html/map_backend/config.php           (Linux Apache)
 */

// ─────────────────────────────────────────────
//  Paramètres de connexion
// ─────────────────────────────────────────────
define('DB_HOST',     'localhost');   // Hôte MySQL
define('DB_USER',     'root');        // Utilisateur MySQL (adapter si nécessaire)
define('DB_PASSWORD', '');            // Mot de passe MySQL (vide par défaut dans XAMPP)
define('DB_NAME',     'map_db');      // Nom de la base de données

// ─────────────────────────────────────────────
//  Headers CORS – Autorise les requêtes depuis l'émulateur Android
// ─────────────────────────────────────────────
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type');
header('Content-Type: application/json; charset=UTF-8');

// Répondre immédiatement aux requêtes OPTIONS (preflight CORS)
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(200);
    exit;
}

// ─────────────────────────────────────────────
//  Connexion PDO
// ─────────────────────────────────────────────
function getConnection(): PDO {
    try {
        $dsn = 'mysql:host=' . DB_HOST . ';dbname=' . DB_NAME . ';charset=utf8mb4';
        $pdo = new PDO($dsn, DB_USER, DB_PASSWORD, [
            PDO::ATTR_ERRMODE            => PDO::ERRMODE_EXCEPTION,  // Lance des exceptions sur erreur
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,        // Résultats en tableau associatif
            PDO::ATTR_EMULATE_PREPARES   => false,                   // Requêtes préparées natives
        ]);
        return $pdo;
    } catch (PDOException $e) {
        // Ne jamais exposer le message d'erreur exact en production
        http_response_code(500);
        echo json_encode(['success' => false, 'message' => 'Erreur de connexion à la base de données']);
        exit;
    }
}

/**
 * Retourne une réponse JSON et termine le script.
 *
 * @param bool   $success  Indicateur de succès
 * @param string $message  Message lisible
 * @param mixed  $data     Données optionnelles (tableau, objet, null)
 */
function jsonResponse(bool $success, string $message, $data = null): void {
    $response = ['success' => $success, 'message' => $message];
    if ($data !== null) {
        $response['data'] = $data;
    }
    echo json_encode($response, JSON_UNESCAPED_UNICODE);
    exit;
}
