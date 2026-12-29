<?php
// CLI only. Run on the Ubuntu VM from /var/www/html/wildlife_api:
//   php create_user.php <name> <password> [RESEARCHER|ADMIN]
// Re-running with the same name updates the password and role.

require __DIR__ . '/auth.php';

if (PHP_SAPI !== 'cli') {
    http_response_code(404);
    exit;
}

$name = $argv[1] ?? null;
$password = $argv[2] ?? null;
$role = strtoupper($argv[3] ?? 'RESEARCHER');

if (!$name || !$password || !in_array($role, ['RESEARCHER', 'ADMIN'], true)) {
    fwrite(STDERR, "Usage: php create_user.php <name> <password> [RESEARCHER|ADMIN]\n");
    exit(1);
}

try {
    $pdo = db();
    $stmt = $pdo->prepare(
        'INSERT INTO users (name, password_hash, role)
         VALUES (?, ?, ?)
         ON DUPLICATE KEY UPDATE password_hash = VALUES(password_hash), role = VALUES(role)'
    );
    $stmt->execute([$name, password_hash($password, PASSWORD_DEFAULT), $role]);
    echo "User '$name' ($role) saved.\n";
} catch (Throwable $e) {
    fwrite(STDERR, 'Error: ' . $e->getMessage() . "\n");
    exit(1);
}
