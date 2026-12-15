<?php
declare(strict_types=1);

function nowMs(): int
{
    return (int) floor(microtime(true) * 1000);
}

function sendJson(mixed $data, int $status = 200): never
{
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode($data, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    exit;
}

function applyCorsHeaders(): void
{
    $allowed = [
        'https://app.mt-dev.ir',
        'https://mt-dev.ir',
        'https://www.mt-dev.ir',
        'http://localhost:3000',
        'http://127.0.0.1:3000',
        'http://localhost:5173',
        'http://127.0.0.1:5173',
    ];
    $origin = $_SERVER['HTTP_ORIGIN'] ?? '';
    if (
        $origin !== '' &&
        (in_array($origin, $allowed, true) ||
            str_starts_with($origin, 'http://localhost:') ||
            str_starts_with($origin, 'http://127.0.0.1:'))
    ) {
        header('Access-Control-Allow-Origin: ' . $origin);
        header('Vary: Origin');
        header('Access-Control-Allow-Credentials: true');
    }
    header('Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS');
    header('Access-Control-Allow-Headers: Content-Type, Authorization, X-Request-Id');
    header('X-Content-Type-Options: nosniff');
    header('X-Frame-Options: DENY');
    header('Referrer-Policy: strict-origin-when-cross-origin');

    if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'OPTIONS') {
        http_response_code(204);
        exit;
    }
}

function loadConfig(): array
{
    $configPath = __DIR__ . '/../config.php';
    if (!is_file($configPath)) {
        sendJson([
            'success' => false,
            'message' => 'فایل config.php در مسیر api/ تنظیم نشده است. config.example.php را به config.php کپی و تکمیل کنید.',
        ], 500);
    }
    $cfg = require $configPath;
    if (!is_array($cfg)) {
        sendJson(['success' => false, 'message' => 'ساختار config.php نامعتبر است.'], 500);
    }
    return $cfg;
}

function connectPdo(array $cfg): PDO
{
    $dsn = sprintf(
        'mysql:host=%s;port=%d;dbname=%s;charset=utf8mb4',
        $cfg['db_host'] ?? '127.0.0.1',
        (int) ($cfg['db_port'] ?? 3306),
        $cfg['db_name'] ?? ''
    );
    return new PDO(
        $dsn,
        (string) ($cfg['db_user'] ?? ''),
        (string) ($cfg['db_pass'] ?? ''),
        [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES => false,
        ]
    );
}

function readJsonBody(): array
{
    $raw = file_get_contents('php://input');
    if ($raw === false || trim($raw) === '') {
        return [];
    }
    $decoded = json_decode($raw, true);
    if (json_last_error() !== JSON_ERROR_NONE || !is_array($decoded)) {
        sendJson(['success' => false, 'message' => 'ساختار JSON درخواست نامعتبر است.'], 400);
    }
    return $decoded;
}

function normalizeDigits(string $input): string
{
    $persian = ['۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹'];
    $arabic = ['٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'];
    $english = ['0', '1', '2', '3', '4', '5', '6', '7', '8', '9'];
    $str = str_replace($persian, $english, $input);
    $str = str_replace($arabic, $english, $str);
    return preg_replace('/\D+/', '', $str) ?? '';
}

function isValidIranianNationalCode(string $code): bool
{
    $clean = normalizeDigits($code);
    if (!preg_match('/^\d{10}$/', $clean)) {
        return false;
    }
    if (preg_match('/^(\d)\1{9}$/', $clean)) {
        return false;
    }
    $check = (int) $clean[9];
    $sum = 0;
    for ($i = 0; $i < 9; $i++) {
        $sum += ((int) $clean[$i]) * (10 - $i);
    }
    $rem = $sum % 11;
    return $rem < 2 ? $check === $rem : $check === (11 - $rem);
}

function isValidIranianMobile(string $mobile): bool
{
    return (bool) preg_match('/^09\d{9}$/', normalizeDigits($mobile));
}

/**
 * Client IP for throttling (cPanel/LiteSpeed sets REMOTE_ADDR reliably).
 */
function clientIp(): string
{
    return (string) ($_SERVER['REMOTE_ADDR'] ?? 'unknown');
}

/**
 * Database-backed fixed-window rate limiter.
 *
 * @return bool True when the request is within the allowed quota.
 */
function rateLimit(PDO $pdo, string $key, int $max, int $windowSeconds): bool
{
    static $ready = false;
    if (!$ready) {
        try {
            $pdo->exec('CREATE TABLE IF NOT EXISTS api_rate_limits (k VARCHAR(191) NOT NULL PRIMARY KEY, hits INT NOT NULL DEFAULT 0, reset_at BIGINT NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4');
            $ready = true;
        } catch (Throwable $e) {
            return true; // never hard-fail the API because of the limiter
        }
    }
    $bucket = hash('sha256', $key);
    $now = nowMs();
    $resetAt = $now + ($windowSeconds * 1000);
    try {
        $pdo->prepare('DELETE FROM api_rate_limits WHERE reset_at < ?')->execute([$now]);
        $pdo->prepare('INSERT INTO api_rate_limits (k, hits, reset_at) VALUES (?, 1, ?) ON DUPLICATE KEY UPDATE hits = hits + 1')->execute([$bucket, $resetAt]);
        $stmt = $pdo->prepare('SELECT hits FROM api_rate_limits WHERE k = ? LIMIT 1');
        $stmt->execute([$bucket]);
        $hits = (int) $stmt->fetchColumn();
        return $hits <= $max;
    } catch (Throwable $e) {
        return true;
    }
}

function enforceRateLimit(PDO $pdo, string $key, int $max, int $windowSeconds, string $message = 'تعداد درخواست‌ها بیش از حد مجاز است. کمی بعد دوباره تلاش کنید.'): void
{
    if (!rateLimit($pdo, $key, $max, $windowSeconds)) {
        sendJson(['success' => false, 'message' => $message], 429);
    }
}

function generateUuid(string $prefix = 'id'): string
{
    $bytes = random_bytes(16);
    $bytes[6] = chr((ord($bytes[6]) & 0x0f) | 0x40);
    $bytes[8] = chr((ord($bytes[8]) & 0x3f) | 0x80);
    $hex = bin2hex($bytes);
    return $prefix . '_' . substr($hex, 0, 8) . '-' . substr($hex, 8, 4) . '-' . substr($hex, 12, 4) . '-' . substr($hex, 16, 4) . '-' . substr($hex, 20, 12);
}

function base64UrlEncode(string $data): string
{
    return rtrim(strtr(base64_encode($data), '+/', '-_'), '=');
}

function base64UrlDecode(string $data): string
{
    $remainder = strlen($data) % 4;
    if ($remainder > 0) {
        $data .= str_repeat('=', 4 - $remainder);
    }
    return base64_decode(strtr($data, '-_', '+/')) ?: '';
}

function signJwt(array $claims, string $secret, int $ttlSeconds = 3600): string
{
    $now = time();
    $payload = array_merge($claims, ['iat' => $now, 'exp' => $now + $ttlSeconds]);
    $h = base64UrlEncode(json_encode(['alg' => 'HS256', 'typ' => 'JWT']));
    $b = base64UrlEncode(json_encode($payload, JSON_UNESCAPED_UNICODE));
    $sig = base64UrlEncode(hash_hmac('sha256', "$h.$b", $secret, true));
    return "$h.$b.$sig";
}

function verifyJwt(string $token, string $secret): ?array
{
    $parts = explode('.', $token);
    if (count($parts) !== 3) {
        return null;
    }
    [$h, $b, $s] = $parts;
    $expected = base64UrlEncode(hash_hmac('sha256', "$h.$b", $secret, true));
    if (!hash_equals($expected, $s)) {
        return null;
    }
    $claims = json_decode(base64UrlDecode($b), true);
    if (!is_array($claims) || (isset($claims['exp']) && time() > (int) $claims['exp'])) {
        return null;
    }
    return $claims;
}

function getAuthorizationBearer(): string
{
    $header = $_SERVER['HTTP_AUTHORIZATION']
        ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION']
        ?? '';
    if ($header === '' && function_exists('apache_request_headers')) {
        $headers = apache_request_headers();
        foreach ($headers as $k => $v) {
            if (strtolower((string) $k) === 'authorization') {
                $header = (string) $v;
                break;
            }
        }
    }
    if (str_starts_with($header, 'Bearer ')) {
        return trim(substr($header, 7));
    }
    return '';
}

function extractBearerUser(PDO $pdo, array $cfg): ?array
{
    $token = getAuthorizationBearer();
    if ($token === '') {
        return null;
    }
    $claims = verifyJwt($token, (string) ($cfg['jwt_secret'] ?? ''));
    if (!$claims || ($claims['type'] ?? '') !== 'access' || empty($claims['sub'])) {
        return null;
    }
    $stmt = $pdo->prepare('SELECT * FROM users WHERE id = ? AND is_deleted = 0 LIMIT 1');
    $stmt->execute([$claims['sub']]);
    $user = $stmt->fetch();
    return $user ?: null;
}

function requireAuthUser(PDO $pdo, array $cfg): array
{
    $user = extractBearerUser($pdo, $cfg);
    if (!$user) {
        sendJson(['success' => false, 'message' => 'احراز هویت الزامی است یا توکن منقضی شده است.'], 401);
    }
    return $user;
}

function requireInstructorOrAdmin(array $user): void
{
    if (!in_array($user['role'] ?? '', ['INSTRUCTOR', 'ADMIN'], true)) {
        sendJson(['success' => false, 'message' => 'دسترسی فقط برای مربیان یا مدیر سامانه مجاز است.'], 403);
    }
}

function issueSessionTokens(PDO $pdo, array $cfg, array $user): array
{
    $accessToken = signJwt([
        'sub' => $user['id'],
        'nationalCode' => $user['national_code'],
        'role' => $user['role'],
        'type' => 'access',
    ], (string) $cfg['jwt_secret'], 3600);

    $refreshRaw = bin2hex(random_bytes(32));
    $refreshHash = hash('sha256', $refreshRaw);
    $now = nowMs();
    $stmt = $pdo->prepare(
        'INSERT INTO refresh_tokens (token_hash, user_id, expires_at_utc, revoked, created_at_utc) VALUES (?, ?, ?, 0, ?)'
    );
    $stmt->execute([$refreshHash, $user['id'], $now + 30 * 24 * 3600 * 1000, $now]);

    return ['accessToken' => $accessToken, 'refreshToken' => $refreshRaw];
}

function sanitizeFilename(string $name): string
{
    $clean = preg_replace('/[^a-zA-Z0-9._\-\x{0600}-\x{06FF}]/u', '_', $name) ?? 'file.bin';
    $clean = substr($clean, 0, 96);
    return $clean !== '' ? $clean : 'file.bin';
}

function formatByteSize(int $bytes): string
{
    if ($bytes <= 0) {
        return 'کمتر از ۱ کیلوبایت';
    }
    if ($bytes < 1024 * 1024) {
        return number_format($bytes / 1024, 1, '.', '') . ' KB';
    }
    return number_format($bytes / (1024 * 1024), 2, '.', '') . ' MB';
}
