<?php
header('Content-Type: application/json');
header('Cache-Control: no-store');
ini_set('display_errors', '0');

try {
    $password = rtrim(
        file_get_contents('/etc/wildlife_api/db_password'),
        "\r\n"
    );

    $pdo = new PDO(
        'mysql:host=localhost;dbname=wildlife_gps_db;charset=utf8mb4',
        'wildlife_app',
        $password
    );

    $id = filter_var(
        $_GET['wildlife_id'] ?? null,
        FILTER_VALIDATE_INT
    );

    if (!$id || $id < 1) {
        http_response_code(400);
        echo json_encode(["status" => "error", "message" => "Wildlife ID required"]);
        exit;
    }

    $stmt = $pdo->prepare(
        "SELECT checkin_id, wildlife_id, latitude,
        longitude, recorded_at, researcher_name, observation_type, notes FROM gps_checkins
        WHERE wildlife_id = ?
        ORDER BY recorded_at DESC LIMIT 100"
    );

    $stmt->execute([$id]);

    echo json_encode([
        "status" => "success",
        "data" => $stmt->fetchAll(PDO::FETCH_ASSOC)
    ]);

} catch (Throwable $e) {
    error_log($e->getMessage());
    http_response_code(500);
    echo json_encode([
        "status" => "error",
        "message" => "Retrieval failed"
    ]);
}
