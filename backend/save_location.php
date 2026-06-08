<?php
/**
 * save_location.php – Enregistre une position GPS en base de données
 *
 * Méthode  : POST
 * Paramètres POST attendus :
 *   - device_id  (string)  Identifiant unique de l'appareil
 *   - latitude   (float)   Latitude GPS
 *   - longitude  (float)   Longitude GPS
 *
 * Réponse JSON :
 *   {"success": true,  "message": "Position enregistrée", "id": 42}
 *   {"success": false, "message": "Explication de l'erreur"}
 */

require_once 'config.php';

// ─────────────────────────────────────────────
//  1. Vérifier la méthode HTTP
// ─────────────────────────────────────────────
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405); // Method Not Allowed
    jsonResponse(false, 'Méthode non autorisée. Utilisez POST.');
}

// ─────────────────────────────────────────────
//  2. Récupérer et valider les paramètres POST
// ─────────────────────────────────────────────
$deviceId  = trim($_POST['device_id']  ?? '');
$latitude  = $_POST['latitude']         ?? null;
$longitude = $_POST['longitude']        ?? null;

// Vérifications de base
if (empty($deviceId)) {
    jsonResponse(false, 'Paramètre manquant : device_id');
}
if ($latitude === null || $longitude === null) {
    jsonResponse(false, 'Paramètres manquants : latitude et/ou longitude');
}

// Conversion et validation des coordonnées
$lat = filter_var($latitude,  FILTER_VALIDATE_FLOAT);
$lng = filter_var($longitude, FILTER_VALIDATE_FLOAT);

if ($lat === false || $lng === false) {
    jsonResponse(false, 'Latitude et longitude doivent être des nombres décimaux');
}

// Plages valides : lat ∈ [-90, 90], lng ∈ [-180, 180]
if ($lat < -90 || $lat > 90) {
    jsonResponse(false, 'Latitude invalide (doit être entre -90 et 90)');
}
if ($lng < -180 || $lng > 180) {
    jsonResponse(false, 'Longitude invalide (doit être entre -180 et 180)');
}

// Sécuriser la longueur de device_id
$deviceId = substr($deviceId, 0, 64);

// ─────────────────────────────────────────────
//  3. Insérer en base de données (requête préparée)
// ─────────────────────────────────────────────
try {
    $pdo = getConnection();

    $stmt = $pdo->prepare(
        'INSERT INTO locations (device_id, latitude, longitude, created_at)
         VALUES (:device_id, :latitude, :longitude, NOW())'
    );

    $stmt->execute([
        ':device_id' => $deviceId,
        ':latitude'  => $lat,
        ':longitude' => $lng,
    ]);

    $insertedId = (int) $pdo->lastInsertId();

    jsonResponse(true, 'Position enregistrée avec succès', ['id' => $insertedId]);

} catch (PDOException $e) {
    // Log côté serveur (ne pas exposer $e->getMessage() au client en production)
    error_log('save_location.php error: ' . $e->getMessage());
    jsonResponse(false, 'Erreur lors de l\'enregistrement en base de données');
}
