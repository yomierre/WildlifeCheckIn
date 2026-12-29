<?php
// POST logout.php with Authorization: Bearer <token>
// Revokes the caller's token.

header('Content-Type: application/json');
ini_set('display_errors', '0');

require __DIR__ . '/auth.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    exit;
}

try {
    $pdo = db();
    $token = bearer_token();

    if ($token !== '') {
        $stmt = $pdo->prepare('DELETE FROM auth_tokens WHERE token = ?');
        $stmt->execute([$token]);
    }

    echo json_encode(['status' => 'success', 'message' => 'Logged out']);
} catch (Throwable $e) {
    error_log($e->getMessage());
    http_response_code(500);
    echo json_encode(['status' => 'error', 'message' => 'Logout failed']);
}
