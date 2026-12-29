<?php
// Shared authentication helpers for the Wildlife API.
// Deploy next to login.php / submit_checkin.php in /var/www/html/wildlife_api/.

function db(): PDO
{
    $pw = rtrim(file_get_contents('/etc/wildlife_api/db_password'), "\r\n");

    return new PDO(
        'mysql:host=localhost;dbname=wildlife_gps_db;charset=utf8mb4',
        'wildlife_app',
        $pw,
        [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        ]
    );
}

/** Reads "Authorization: Bearer <token>" from the request. */
function bearer_token(): string
{
    $header = $_SERVER['HTTP_AUTHORIZATION'] ?? '';

    if ($header === '' && function_exists('getallheaders')) {
        foreach (getallheaders() as $name => $value) {
            if (strcasecmp($name, 'Authorization') === 0) {
                $header = $value;
                break;
            }
        }
    }

    if (preg_match('/^Bearer\s+([0-9a-f]{64})$/i', trim($header), $m)) {
        return strtolower($m[1]);
    }

    return '';
}

/**
 * Returns the authenticated user, or ends the request with 401.
 *
 * @return array{user_id:int,name:string,role:string}
 */
function require_auth(PDO $pdo): array
{
    $token = bearer_token();

    if ($token === '') {
        http_response_code(401);
        echo json_encode(['status' => 'error', 'message' => 'Authentication required']);
        exit;
    }

    $stmt = $pdo->prepare(
        'SELECT u.user_id, u.name, u.role
           FROM auth_tokens t
           JOIN users u ON u.user_id = t.user_id
          WHERE t.token = ? AND t.expires_at > UTC_TIMESTAMP()'
    );
    $stmt->execute([$token]);
    $user = $stmt->fetch();

    if (!$user) {
        http_response_code(401);
        echo json_encode(['status' => 'error', 'message' => 'Invalid or expired token']);
        exit;
    }

    $user['user_id'] = (int)$user['user_id'];

    return $user;
}
