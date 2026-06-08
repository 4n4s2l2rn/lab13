<?php
/**
 * get_locations.php – Retourne la liste des positions enregistrées
 *
 * Méthode  : GET
 * Paramètres GET optionnels :
 *   - device_id  (string)  Filtrer par appareil (optionnel)
 *   - limit      (int)     Nombre max de résultats (défaut : 50, max : 200)
 *   - offset     (int)     Décalage pour la pagination (défaut : 0)
 *
 * Réponse JSON :
 *   {
 *     "success": true,
 *     "message": "50 localisation(s) trouvée(s)",
 *     "data": [
 *       {"id":1, "device_id":"abc123", "latitude":48.85, "longitude":2.35, "timestamp":"2024-01-01 12:00:00"},
 *       ...
 *     ],
 *     "total": 50
 *   }
 */

require_once 'config.php';

// ─────────────────────────────────────────────
//  1. Vérifier la méthode HTTP
// ─────────────────────────────────────────────
if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    http_response_code(405);
    jsonResponse(false, 'Méthode non autorisée. Utilisez GET.');
}

// ─────────────────────────────────────────────
//  2. Récupérer les paramètres optionnels
// ─────────────────────────────────────────────
$filterDeviceId = trim($_GET['device_id'] ?? '');
$limit          = (int) ($_GET['limit']   ?? 50);
$offset         = (int) ($_GET['offset']  ?? 0);

// Sécuriser les bornes
$limit  = max(1, min($limit, 200)); // Entre 1 et 200
$offset = max(0, $offset);

// ─────────────────────────────────────────────
//  3. Construire et exécuter la requête
// ─────────────────────────────────────────────
try {
    $pdo    = getConnection();
    $params = [];
    $where  = '';

    // Filtre optionnel par device_id
    if (!empty($filterDeviceId)) {
        $where            = 'WHERE device_id = :device_id';
        $params[':device_id'] = substr($filterDeviceId, 0, 64);
    }

    // Récupérer les localisations
    $sql = "SELECT
                id,
                device_id,
                ROUND(latitude,  6) AS latitude,
                ROUND(longitude, 6) AS longitude,
                DATE_FORMAT(created_at, '%Y-%m-%d %H:%i:%s') AS timestamp
            FROM locations
            $where
            ORDER BY created_at DESC
            LIMIT :limit OFFSET :offset";

    $stmt = $pdo->prepare($sql);
    foreach ($params as $key => $value) {
        $stmt->bindValue($key, $value);
    }
    $stmt->bindValue(':limit',  $limit,  PDO::PARAM_INT);
    $stmt->bindValue(':offset', $offset, PDO::PARAM_INT);
    $stmt->execute();

    $locations = $stmt->fetchAll();

    // Convertir les coordonnées en float (PDO les retourne en string)
    foreach ($locations as &$loc) {
        $loc['latitude']  = (float) $loc['latitude'];
        $loc['longitude'] = (float) $loc['longitude'];
        $loc['id']        = (int)   $loc['id'];
    }
    unset($loc);

    $count = count($locations);
    jsonResponse(
        true,
        "$count localisation(s) trouvée(s)",
        $locations
    );

} catch (PDOException $e) {
    error_log('get_locations.php error: ' . $e->getMessage());
    jsonResponse(false, 'Erreur lors de la récupération des données');
}
