<?php
header('Content-Type: application/json');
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

    $pdo->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);

    $stmt = $pdo->query(
        "SELECT wildlife_id, tag_code, common_name,
        species_scientific, status FROM wildlife"
    );

    echo json_encode([
        "status" => "success",
        "data" => $stmt->fetchAll(PDO::FETCH_ASSOC)
    ]);

} catch (Throwable $e) {
    http_response_code(500);
    error_log($e->getMessage());

    echo json_encode([
        "status" => "error",
        "message" => "Database connection or query failed"
    ]);
}
