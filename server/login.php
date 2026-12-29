<?php
// POST login.php  { "name": "...", "password": "..." }
// 200 -> { status, token, user: { user_id, name, role } }
// 401 -> { status: "error", message: "Invalid name or password" }

header('Content-Type: application/json');
ini_set('display_errors', '0');

require __DIR__ . '/auth.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    exit;
}

$d = json_decode(file_get_contents('php://input'), true);
$d = is_array($d) ? $d : $_POST;

$name = trim((string)($d['name'] ?? $d['username'] ?? ''));
$password = (string)($d['password'] ?? '');

if ($name === '' || $password === '') {
    http_response_code(400);
    echo json_encode(['status' => 'error', 'message' => 'Name and password are required']);
    exit;
}

try {
    $pdo = db();

    $stmt = $pdo->prepare('SELECT user_id, name, password_hash, role FROM users WHERE name = ?');
    $stmt->execute([$name]);
    $user = $stmt->fetch();

    if (!$user || !password_verify($password, $user['password_hash'])) {
        http_response_code(401);
        echo json_encode(['status' => 'error', 'message' => 'Invalid name or password']);
        exit;
    }

    $token = bin2hex(random_bytes(32));
    $stmt = $pdo->prepare(
        'INSERT INTO auth_tokens (token, user_id, expires_at)
         VALUES (?, ?, DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 DAY))'
    );
    $stmt->execute([$token, $user['user_id']]);

    echo json_encode([
        'status' => 'success',
        'token' => $token,
        'user' => [
            'user_id' => (int)$user['user_id'],
            'name' => $user['name'],
            'role' => $user['role'],
        ],
    ]);
} catch (Throwable $e) {
    error_log($e->getMessage());
    http_response_code(500);
    echo json_encode(['status' => 'error', 'message' => 'Login failed']);
}
