<?php
// POST submit_checkin.php
// Requires: Authorization: Bearer <token>

header('Content-Type: application/json');
ini_set('display_errors', '0');

require __DIR__ . '/auth.php';

$d = json_decode(file_get_contents('php://input'), true);
$d = is_array($d) ? $d : $_POST;

$id = filter_var($d['wildlife_id'] ?? 0, FILTER_VALIDATE_INT);
$lat = $d['latitude'] ?? null;
$lng = $d['longitude'] ?? null;

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    exit;
}

try {
    $pdo = db();
    $user = require_auth($pdo);

    if (!$id or $id < 1 or !is_numeric($lat) or !is_numeric($lng) or abs($lat) > 90 or abs($lng) > 180) {
        http_response_code(400);
        echo json_encode(['status' => 'error', 'message' => 'Invalid GPS data']);
        exit;
    }

    $type = substr((string)($d['observation_type'] ?? ''), 0, 50);
    $notes = trim((string)($d['notes'] ?? ''));

    $stmt = $pdo->prepare(
        'INSERT INTO gps_checkins (wildlife_id, latitude, longitude, recorded_at, researcher_name, observation_type, notes)
         VALUES (?, ?, ?, UTC_TIMESTAMP(), ?, ?, ?)'
    );
    $stmt->execute([$id, $lat, $lng, $user['name'], $type, $notes]);

    http_response_code(201);
    echo json_encode([
        'status' => 'success',
        'message' => 'GPS check-in saved',
        'submitted_by' => $user['name'],
    ]);
} catch (Throwable $e) {
    error_log($e->getMessage());
    http_response_code(500);
    echo json_encode(['status' => 'error', 'message' => 'Submission failed']);
}
