<?php
declare(strict_types=1);

require_once __DIR__ . '/lib/bootstrap.php';
require_once __DIR__ . '/lib/mappers.php';
require_once __DIR__ . '/lib/sync_handlers.php';

applyCorsHeaders();

$cfg = loadConfig();
try {
    $pdo = connectPdo($cfg);
} catch (Throwable $e) {
    sendJson(['success' => false, 'message' => 'خطا در اتصال به دیتابیس MySQL.'], 500);
}

$storageDir = rtrim((string) ($cfg['storage_dir'] ?? '/home/mtdir/Helal-storage/resources'), '/');
if (!is_dir($storageDir)) {
    @mkdir($storageDir, 0750, true);
}

$method = strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET');
$rawUri = parse_url($_SERVER['REQUEST_URI'] ?? '/', PHP_URL_PATH) ?: '/';
$route = preg_replace('#^/api#', '', $rawUri) ?: '/';
if ($route === '') {
    $route = '/';
}

try {
    // Health
    if ($method === 'GET' && $route === '/health') {
        sendJson([
            'status' => 'OK',
            'host' => 'mt-dev.ir',
            'webAppUrl' => 'https://app.mt-dev.ir',
            'serverTime' => nowMs(),
            'version' => '2.0.0-php',
        ]);
    }

    // Auth
    if ($method === 'POST' && $route === '/auth/check-duplicate') {
        enforceRateLimit($pdo, 'checkdup:' . clientIp(), 60, 300);
        $b = readJsonBody();
        $nat = normalizeDigits((string) ($b['nationalCode'] ?? ''));
        $mob = normalizeDigits((string) ($b['mobileNumber'] ?? ''));
        $s1 = $pdo->prepare('SELECT 1 FROM users WHERE national_code = ? AND is_deleted = 0 LIMIT 1');
        $s1->execute([$nat]);
        $natExists = (bool) $s1->fetchColumn();
        $s2 = $pdo->prepare('SELECT 1 FROM users WHERE mobile_number = ? AND is_deleted = 0 LIMIT 1');
        $s2->execute([$mob]);
        $mobExists = (bool) $s2->fetchColumn();
        sendJson([
            'isNationalCodeDuplicate' => $natExists,
            'isMobileDuplicate' => $mobExists,
            'message' => ($natExists || $mobExists) ? 'کد ملی یا شماره همراه قبلاً ثبت شده است.' : 'قابل ثبت‌نام',
        ]);
    }

    if ($method === 'POST' && $route === '/auth/register') {
        enforceRateLimit($pdo, 'register:' . clientIp(), 10, 3600);
        $b = readJsonBody();
        $nat = normalizeDigits((string) ($b['nationalCode'] ?? ''));
        $mob = normalizeDigits((string) ($b['mobileNumber'] ?? ''));
        $fullName = trim((string) ($b['fullName'] ?? ''));
        // Never allow self-service ADMIN creation. Privileged roles are granted
        // only from the server/manager, never from the request body.
        $role = (($b['role'] ?? '') === 'INSTRUCTOR') ? 'INSTRUCTOR' : 'STUDENT';

        if (!isValidIranianNationalCode($nat)) {
            sendJson(['success' => false, 'message' => 'کد ملی ۱۰ رقمی معتبر نیست.'], 400);
        }
        if (!isValidIranianMobile($mob)) {
            sendJson(['success' => false, 'message' => 'شماره موبایل معتبر نیست (باید ۱۱ رقم و با ۰۹ شروع شود).'], 400);
        }
        if ($fullName === '') {
            sendJson(['success' => false, 'message' => 'نام و نام خانوادگی الزامی است.'], 400);
        }
        $licenseTrimmed = trim((string) ($b['licenseId'] ?? ''));
        $licenseLen = function_exists('mb_strlen') ? mb_strlen($licenseTrimmed, 'UTF-8') : strlen($licenseTrimmed);
        if ($role === 'INSTRUCTOR' && $licenseLen < 4) {
            sendJson(['success' => false, 'message' => 'شناسه مدرسی مربی باید حداقل ۴ کاراکتر باشد.'], 400);
        }

        $sNat = $pdo->prepare('SELECT * FROM users WHERE national_code = ? LIMIT 1');
        $sNat->execute([$nat]);
        $byNat = $sNat->fetch();
        $sMob = $pdo->prepare('SELECT * FROM users WHERE mobile_number = ? LIMIT 1');
        $sMob->execute([$mob]);
        $byMob = $sMob->fetch();

        if ($byNat && $byNat['mobile_number'] === $mob) {
            // If the account has a password, it must be proven before any update
            // or token issuance. Never allow the request body to set ADMIN.
            if (!empty($byNat['password_hash'])) {
                $supplied = (string) ($b['password'] ?? '');
                if ($supplied === '' || !password_verify($supplied, (string) $byNat['password_hash'])) {
                    sendJson(['success' => false, 'message' => 'برای بروزرسانی این حساب رمز عبور صحیح لازم است.'], 401);
                }
            }
            $assignedRole = (string) $byNat['role'];
            $assignedLicense = in_array($assignedRole, ['INSTRUCTOR', 'ADMIN'], true)
                ? (string) ($b['licenseId'] ?? $byNat['license_id'] ?? '')
                : (string) ($byNat['license_id'] ?? '');
            $now = nowMs();
            $newVer = (int) $byNat['version'] + 1;
            $pdo->prepare(
                'UPDATE users SET full_name = ?, birth_place = ?, activity_province = ?, role = ?, license_id = ?, version = ?, updated_at_utc = ? WHERE id = ?'
            )->execute([
                $fullName,
                (string) ($b['birthPlace'] ?? $byNat['birth_place']),
                (string) ($b['activityProvince'] ?? $byNat['activity_province']),
                $assignedRole,
                $assignedLicense,
                $newVer,
                $now,
                $byNat['id'],
            ]);
            $sNat->execute([$nat]);
            $updated = $sNat->fetch();
            $tokens = issueSessionTokens($pdo, $cfg, $updated);
            sendJson([
                'success' => true,
                'token' => $tokens['accessToken'],
                'refreshToken' => $tokens['refreshToken'],
                'message' => 'حساب کاربری بروزرسانی شد.',
                'user' => serializeUserDto($updated),
            ]);
        }

        if ($byNat || $byMob) {
            sendJson(['success' => false, 'message' => 'کد ملی یا شماره همراه قبلاً در سامانه ثبت شده است.'], 409);
        }

        $now = nowMs();
        $uid = generateUuid('usr');
        $pwHash = !empty($b['password']) ? password_hash((string) $b['password'], PASSWORD_BCRYPT) : null;
        $pdo->prepare(
            'INSERT INTO users (id, national_code, mobile_number, password_hash, full_name, birth_place, activity_province, role, license_id, blood_group, emergency_contact, special_notes, total_points, unlocked_badges_json, completed_lessons_json, version, is_deleted, created_at_utc, updated_at_utc)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, "نامشخص", "", "", 30, ?, ?, 1, 0, ?, ?)'
        )->execute([
            $uid,
            $nat,
            $mob,
            $pwHash,
            $fullName,
            (string) ($b['birthPlace'] ?? 'تهران'),
            (string) ($b['activityProvince'] ?? 'تهران'),
            $role,
            (string) ($b['licenseId'] ?? ''),
            '["first_step"]',
            '[]',
            $now,
            $now,
        ]);
        $sNat->execute([$nat]);
        $created = $sNat->fetch();
        $tokens = issueSessionTokens($pdo, $cfg, $created);
        sendJson([
            'success' => true,
            'token' => $tokens['accessToken'],
            'refreshToken' => $tokens['refreshToken'],
            'message' => 'ثبت‌نام با موفقیت در mt-dev.ir انجام شد.',
            'user' => serializeUserDto($created),
        ], 201);
    }

    if ($method === 'POST' && $route === '/auth/login') {
        enforceRateLimit($pdo, 'login:' . clientIp(), 20, 300);
        $b = readJsonBody();
        $nat = normalizeDigits((string) ($b['nationalCode'] ?? ''));
        $mob = normalizeDigits((string) ($b['mobileNumber'] ?? ''));
        $stmt = $pdo->prepare('SELECT * FROM users WHERE national_code = ? AND mobile_number = ? AND is_deleted = 0 LIMIT 1');
        $stmt->execute([$nat, $mob]);
        $user = $stmt->fetch();
        if (!$user) {
            sendJson(['success' => false, 'message' => 'کاربری با این کد ملی و شماره موبایل یافت نشد.'], 401);
        }
        $reqRole = (string) ($b['role'] ?? '');
        if ($reqRole !== '' && $user['role'] !== $reqRole && $user['role'] !== 'ADMIN') {
            sendJson(['success' => false, 'message' => 'نقش کاربری انتخاب‌شده با حساب ثبت‌شده مطابقت ندارد.'], 403);
        }
        if (!empty($user['password_hash'])) {
            $supplied = (string) ($b['password'] ?? '');
            if ($supplied === '' || !password_verify($supplied, (string) $user['password_hash'])) {
                sendJson(['success' => false, 'message' => 'رمز عبور نادرست است.'], 401);
            }
        }
        $tokens = issueSessionTokens($pdo, $cfg, $user);
        sendJson([
            'success' => true,
            'token' => $tokens['accessToken'],
            'refreshToken' => $tokens['refreshToken'],
            'message' => 'ورود موفق',
            'user' => serializeUserDto($user),
        ]);
    }

    if ($method === 'POST' && $route === '/auth/refresh') {
        enforceRateLimit($pdo, 'refresh:' . clientIp(), 60, 600);
        $b = readJsonBody();
        $hash = hash('sha256', (string) ($b['refreshToken'] ?? ''));
        $stmt = $pdo->prepare('SELECT * FROM refresh_tokens WHERE token_hash = ? AND revoked = 0 LIMIT 1');
        $stmt->execute([$hash]);
        $tRow = $stmt->fetch();
        if (!$tRow || (int) $tRow['expires_at_utc'] < nowMs()) {
            sendJson(['success' => false, 'message' => 'نشست نامعتبر یا منقضی شده است.'], 401);
        }
        $uStmt = $pdo->prepare('SELECT * FROM users WHERE id = ? AND is_deleted = 0 LIMIT 1');
        $uStmt->execute([$tRow['user_id']]);
        $user = $uStmt->fetch();
        if (!$user) {
            sendJson(['success' => false, 'message' => 'کاربر یافت نشد.'], 401);
        }
        $pdo->prepare('UPDATE refresh_tokens SET revoked = 1 WHERE token_hash = ?')->execute([$hash]);
        $tokens = issueSessionTokens($pdo, $cfg, $user);
        sendJson([
            'success' => true,
            'token' => $tokens['accessToken'],
            'refreshToken' => $tokens['refreshToken'],
            'message' => 'توکن با موفقیت تمدید شد.',
            'user' => serializeUserDto($user),
        ]);
    }

    if ($method === 'GET' && $route === '/auth/me') {
        $user = requireAuthUser($pdo, $cfg);
        sendJson(serializeUserDto($user));
    }

    if ($method === 'PUT' && $route === '/auth/profile') {
        $user = requireAuthUser($pdo, $cfg);
        $b = readJsonBody();
        $now = nowMs();
        $nextVer = (int) $user['version'] + 1;
        $pdo->prepare(
            'UPDATE users SET full_name = ?, birth_place = ?, activity_province = ?, blood_group = ?, emergency_contact = ?, special_notes = ?, license_id = ?, version = ?, updated_at_utc = ? WHERE id = ?'
        )->execute([
            trim((string) ($b['fullName'] ?? $user['full_name'])),
            trim((string) ($b['birthPlace'] ?? $user['birth_place'])),
            trim((string) ($b['activityProvince'] ?? $user['activity_province'])),
            trim((string) ($b['bloodGroup'] ?? $user['blood_group'])),
            trim((string) ($b['emergencyContact'] ?? $user['emergency_contact'])),
            trim((string) ($b['specialNotes'] ?? $user['special_notes'])),
            trim((string) ($b['licenseId'] ?? $user['license_id'] ?? '')),
            $nextVer,
            $now,
            $user['id'],
        ]);
        $stmt = $pdo->prepare('SELECT * FROM users WHERE id = ? LIMIT 1');
        $stmt->execute([$user['id']]);
        sendJson(serializeUserDto($stmt->fetch()));
    }

    // AI first-aid search (Gemini key stays on the server; never in the app bundle)
    if ($method === 'POST' && $route === '/ai/search') {
        $user = requireAuthUser($pdo, $cfg);
        enforceRateLimit($pdo, 'ai:' . $user['id'], 30, 3600, 'تعداد جستجوهای شما زیاد است. کمی بعد دوباره تلاش کنید.');
        $b = readJsonBody();
        $query = trim((string) ($b['query'] ?? ''));
        $queryLen = function_exists('mb_strlen') ? mb_strlen($query, 'UTF-8') : strlen($query);
        if ($query === '' || $queryLen > 500) {
            sendJson(['success' => false, 'message' => 'عبارت جستجو نامعتبر است.'], 400);
        }
        $key = (string) ($cfg['gemini_api_key'] ?? (getenv('GEMINI_API_KEY') ?: ''));
        if ($key === '') {
            sendJson(['success' => false, 'message' => 'سرویس جستجوی هوشمند هنوز پیکربندی نشده است.'], 503);
        }
        $prompt = 'به عنوان متخصص راهنمای اورژانس و کمک‌های اولیه، به این سوال به زبان فارسی پاسخ دقیق و به‌روز بدهید: ' . $query;
        $payload = json_encode([
            'contents' => [['parts' => [['text' => $prompt]]]],
            'tools' => [['googleSearch' => (object) []]],
        ], JSON_UNESCAPED_UNICODE);
        $url = 'https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=' . rawurlencode($key);
        $raw = '';
        if (function_exists('curl_init')) {
            $ch = curl_init($url);
            curl_setopt_array($ch, [
                CURLOPT_RETURNTRANSFER => true,
                CURLOPT_POST => true,
                CURLOPT_POSTFIELDS => $payload,
                CURLOPT_HTTPHEADER => ['Content-Type: application/json'],
                CURLOPT_TIMEOUT => 25,
            ]);
            $raw = (string) curl_exec($ch);
            $code = (int) curl_getinfo($ch, CURLINFO_HTTP_CODE);
            curl_close($ch);
            if ($code < 200 || $code >= 300) {
                sendJson(['success' => false, 'message' => 'سرویس هوش مصنوعی در دسترس نیست.'], 502);
            }
        } else {
            $ctx = stream_context_create(['http' => [
                'method' => 'POST',
                'header' => "Content-Type: application/json\r\n",
                'content' => $payload,
                'timeout' => 25,
            ]]);
            $raw = (string) @file_get_contents($url, false, $ctx);
            if ($raw === '') {
                sendJson(['success' => false, 'message' => 'سرویس هوش مصنوعی در دسترس نیست.'], 502);
            }
        }
        $json = json_decode($raw, true);
        $answer = (string) ($json['candidates'][0]['content']['parts'][0]['text'] ?? '');
        $sources = [];
        $chunks = $json['candidates'][0]['groundingMetadata']['groundingChunks'] ?? [];
        if (is_array($chunks)) {
            foreach ($chunks as $chunk) {
                $web = $chunk['web'] ?? null;
                if (!is_array($web) || empty($web['uri'])) {
                    continue;
                }
                $sources[] = [
                    'title' => (string) ($web['title'] ?? 'منبع وب'),
                    'uri' => (string) $web['uri'],
                ];
            }
        }
        sendJson([
            'success' => true,
            'answer' => $answer !== '' ? $answer : 'اطلاعات امدادی برای این موضوع دریافت شد.',
            'sources' => $sources,
        ]);
    }

    // Categories
    if ($method === 'GET' && $route === '/categories') {
        $rows = $pdo->query('SELECT * FROM categories WHERE is_deleted = 0 ORDER BY priority_order ASC')->fetchAll();
        sendJson(array_map('categoryRowToDto', $rows));
    }

    // Courses / Topics
    if ($method === 'GET' && ($route === '/courses' || $route === '/topics')) {
        $rows = $pdo->query('SELECT * FROM courses WHERE is_deleted = 0 ORDER BY updated_at_utc DESC')->fetchAll();
        sendJson(array_map(static fn($r) => courseRowToDto($pdo, $r), $rows));
    }

    if ($method === 'POST' && $route === '/courses') {
        $user = requireAuthUser($pdo, $cfg);
        requireInstructorOrAdmin($user);
        $b = readJsonBody();
        $now = nowMs();
        $id = (string) ($b['id'] ?? generateUuid('crs'));
        $uuid = (string) ($b['uuid'] ?? $id);
        $catTitle = (string) ($b['category'] ?? 'احیای قلبی و تنفسی');
        $catStmt = $pdo->prepare('SELECT id FROM categories WHERE title = ? LIMIT 1');
        $catStmt->execute([$catTitle]);
        $catId = (string) ($catStmt->fetchColumn() ?: 'cat_cpr');

        $pdo->prepare(
            'INSERT INTO courses (id, uuid, category_id, category_title, title, short_desc, overview, icon_name, points, dos_json, donts_json, emergency_tips_json, image_url, video_url, created_by_user_id, version, is_deleted, created_at_utc, updated_at_utc)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?, ?)'
        )->execute([
            $id,
            $uuid,
            $catId,
            $catTitle,
            (string) ($b['title'] ?? ''),
            (string) ($b['shortDesc'] ?? ''),
            (string) ($b['overview'] ?? ''),
            (string) ($b['iconName'] ?? 'med'),
            (int) ($b['points'] ?? 60),
            json_encode(is_array($b['dos'] ?? null) ? $b['dos'] : [], JSON_UNESCAPED_UNICODE),
            json_encode(is_array($b['donts'] ?? null) ? $b['donts'] : [], JSON_UNESCAPED_UNICODE),
            json_encode(is_array($b['emergencyTips'] ?? null) ? $b['emergencyTips'] : [], JSON_UNESCAPED_UNICODE),
            $b['imageUrl'] ?? null,
            $b['videoUrl'] ?? null,
            $user['id'],
            $now,
            $now,
        ]);
        saveCourseSteps($pdo, $id, (string) ($b['title'] ?? ''), is_array($b['steps'] ?? null) ? $b['steps'] : [], $now);
        appendSyncLog($pdo, 'COURSE', $uuid, 'INSERT', $user['id'], 'WEB', 1, $now);
        $row = $pdo->prepare('SELECT * FROM courses WHERE id = ? LIMIT 1');
        $row->execute([$id]);
        sendJson(courseRowToDto($pdo, $row->fetch()), 201);
    }

    if (preg_match('#^/courses/([^/]+)$#', $route, $m)) {
        $cid = urldecode($m[1]);
        if ($method === 'GET') {
            $s = $pdo->prepare('SELECT * FROM courses WHERE id = ? AND is_deleted = 0 LIMIT 1');
            $s->execute([$cid]);
            $row = $s->fetch();
            if (!$row) {
                sendJson(['success' => false, 'message' => 'دوره یافت نشد.'], 404);
            }
            sendJson(courseRowToDto($pdo, $row));
        }
        if ($method === 'PUT') {
            $user = requireAuthUser($pdo, $cfg);
            requireInstructorOrAdmin($user);
            $s = $pdo->prepare('SELECT * FROM courses WHERE id = ? LIMIT 1');
            $s->execute([$cid]);
            $ex = $s->fetch();
            if (!$ex) {
                sendJson(['success' => false, 'message' => 'دوره یافت نشد.'], 404);
            }
            $b = readJsonBody();
            $now = nowMs();
            $nextVer = (int) $ex['version'] + 1;
            $pdo->prepare(
                'UPDATE courses SET title = ?, short_desc = ?, category_title = ?, icon_name = ?, points = ?, overview = ?, dos_json = ?, donts_json = ?, emergency_tips_json = ?, version = ?, updated_at_utc = ? WHERE id = ?'
            )->execute([
                (string) ($b['title'] ?? $ex['title']),
                (string) ($b['shortDesc'] ?? $ex['short_desc']),
                (string) ($b['category'] ?? $ex['category_title']),
                (string) ($b['iconName'] ?? $ex['icon_name']),
                (int) ($b['points'] ?? $ex['points']),
                (string) ($b['overview'] ?? $ex['overview']),
                isset($b['dos']) ? json_encode($b['dos'], JSON_UNESCAPED_UNICODE) : $ex['dos_json'],
                isset($b['donts']) ? json_encode($b['donts'], JSON_UNESCAPED_UNICODE) : $ex['donts_json'],
                isset($b['emergencyTips']) ? json_encode($b['emergencyTips'], JSON_UNESCAPED_UNICODE) : $ex['emergency_tips_json'],
                $nextVer,
                $now,
                $cid,
            ]);
            if (isset($b['steps']) && is_array($b['steps'])) {
                saveCourseSteps($pdo, $cid, (string) ($b['title'] ?? $ex['title']), $b['steps'], $now);
            }
            appendSyncLog($pdo, 'COURSE', $ex['uuid'], 'UPDATE', $user['id'], 'WEB', $nextVer, $now);
            $s->execute([$cid]);
            sendJson(courseRowToDto($pdo, $s->fetch()));
        }
        if ($method === 'DELETE') {
            $user = requireAuthUser($pdo, $cfg);
            requireInstructorOrAdmin($user);
            $s = $pdo->prepare('SELECT * FROM courses WHERE id = ? LIMIT 1');
            $s->execute([$cid]);
            $ex = $s->fetch();
            if (!$ex) {
                sendJson(['success' => false, 'message' => 'دوره یافت نشد.'], 404);
            }
            $now = nowMs();
            $nextVer = (int) $ex['version'] + 1;
            $pdo->prepare('UPDATE courses SET is_deleted = 1, version = ?, updated_at_utc = ? WHERE id = ?')->execute([$nextVer, $now, $cid]);
            appendSyncLog($pdo, 'COURSE', $ex['uuid'], 'DELETE', $user['id'], 'WEB', $nextVer, $now);
            http_response_code(204);
            exit;
        }
    }

    // Scenarios / Emergencies
    if ($method === 'GET' && ($route === '/scenarios' || $route === '/emergencies')) {
        $rows = $pdo->query('SELECT * FROM scenarios WHERE is_deleted = 0 ORDER BY updated_at_utc DESC')->fetchAll();
        sendJson(array_map(static fn($r) => scenarioRowToDto($pdo, $r), $rows));
    }

    if ($method === 'POST' && $route === '/scenarios') {
        $user = requireAuthUser($pdo, $cfg);
        requireInstructorOrAdmin($user);
        $b = readJsonBody();
        $now = nowMs();
        $id = (string) ($b['id'] ?? generateUuid('scn'));
        $uuid = (string) ($b['uuid'] ?? $id);
        $pdo->prepare(
            'INSERT INTO scenarios (id, uuid, category_id, category_title, title, subtitle, target_group, icon_name, severity, priority_action, overview, warning_notes_json, call_number, version, is_deleted, created_at_utc, updated_at_utc)
             VALUES (?, ?, "cat_cpr", ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?, ?)'
        )->execute([
            $id,
            $uuid,
            (string) ($b['category'] ?? 'فوریت حیاتی'),
            (string) ($b['title'] ?? ''),
            (string) ($b['subtitle'] ?? ''),
            (string) ($b['targetGroup'] ?? 'عموم'),
            (string) ($b['iconName'] ?? $id),
            in_array($b['severity'] ?? '', ['CRITICAL', 'HIGH', 'MODERATE'], true) ? $b['severity'] : 'CRITICAL',
            (string) ($b['priorityAction'] ?? ''),
            (string) ($b['overview'] ?? ''),
            json_encode(is_array($b['warningNotes'] ?? null) ? $b['warningNotes'] : [], JSON_UNESCAPED_UNICODE),
            (string) ($b['callNumber'] ?? '112'),
            $now,
            $now,
        ]);
        saveScenarioSteps($pdo, $id, is_array($b['steps'] ?? null) ? $b['steps'] : []);
        appendSyncLog($pdo, 'SCENARIO', $uuid, 'INSERT', $user['id'], 'WEB', 1, $now);
        $row = $pdo->prepare('SELECT * FROM scenarios WHERE id = ? LIMIT 1');
        $row->execute([$id]);
        sendJson(scenarioRowToDto($pdo, $row->fetch()), 201);
    }

    if (preg_match('#^/scenarios/([^/]+)$#', $route, $m)) {
        $sid = urldecode($m[1]);
        if ($method === 'GET') {
            $s = $pdo->prepare('SELECT * FROM scenarios WHERE id = ? AND is_deleted = 0 LIMIT 1');
            $s->execute([$sid]);
            $row = $s->fetch();
            if (!$row) {
                sendJson(['success' => false, 'message' => 'سناریو یافت نشد.'], 404);
            }
            sendJson(scenarioRowToDto($pdo, $row));
        }
        if ($method === 'PUT') {
            $user = requireAuthUser($pdo, $cfg);
            requireInstructorOrAdmin($user);
            $s = $pdo->prepare('SELECT * FROM scenarios WHERE id = ? LIMIT 1');
            $s->execute([$sid]);
            $ex = $s->fetch();
            if (!$ex) {
                sendJson(['success' => false, 'message' => 'سناریو یافت نشد.'], 404);
            }
            $b = readJsonBody();
            $now = nowMs();
            $nextVer = (int) $ex['version'] + 1;
            $pdo->prepare(
                'UPDATE scenarios SET title = ?, subtitle = ?, target_group = ?, severity = ?, priority_action = ?, overview = ?, warning_notes_json = ?, call_number = ?, category_title = ?, version = ?, updated_at_utc = ? WHERE id = ?'
            )->execute([
                (string) ($b['title'] ?? $ex['title']),
                (string) ($b['subtitle'] ?? $ex['subtitle']),
                (string) ($b['targetGroup'] ?? $ex['target_group']),
                in_array($b['severity'] ?? '', ['CRITICAL', 'HIGH', 'MODERATE'], true) ? $b['severity'] : $ex['severity'],
                (string) ($b['priorityAction'] ?? $ex['priority_action']),
                (string) ($b['overview'] ?? $ex['overview']),
                isset($b['warningNotes']) ? json_encode($b['warningNotes'], JSON_UNESCAPED_UNICODE) : $ex['warning_notes_json'],
                (string) ($b['callNumber'] ?? $ex['call_number']),
                (string) ($b['category'] ?? $ex['category_title']),
                $nextVer,
                $now,
                $sid,
            ]);
            if (isset($b['steps']) && is_array($b['steps'])) {
                saveScenarioSteps($pdo, $sid, $b['steps']);
            }
            appendSyncLog($pdo, 'SCENARIO', $ex['uuid'], 'UPDATE', $user['id'], 'WEB', $nextVer, $now);
            $s->execute([$sid]);
            sendJson(scenarioRowToDto($pdo, $s->fetch()));
        }
        if ($method === 'DELETE') {
            $user = requireAuthUser($pdo, $cfg);
            requireInstructorOrAdmin($user);
            $s = $pdo->prepare('SELECT * FROM scenarios WHERE id = ? LIMIT 1');
            $s->execute([$sid]);
            $ex = $s->fetch();
            if (!$ex) {
                sendJson(['success' => false, 'message' => 'سناریو یافت نشد.'], 404);
            }
            $now = nowMs();
            $nextVer = (int) $ex['version'] + 1;
            $pdo->prepare('UPDATE scenarios SET is_deleted = 1, version = ?, updated_at_utc = ? WHERE id = ?')->execute([$nextVer, $now, $sid]);
            appendSyncLog($pdo, 'SCENARIO', $ex['uuid'], 'DELETE', $user['id'], 'WEB', $nextVer, $now);
            http_response_code(204);
            exit;
        }
    }

    // Centres
    if ($method === 'GET' && $route === '/centres') {
        $rows = $pdo->query('SELECT * FROM red_crescent_centres WHERE is_deleted = 0 ORDER BY created_at_utc DESC')->fetchAll();
        sendJson(array_map('centreRowToDto', $rows));
    }

    if ($method === 'POST' && $route === '/centres') {
        $user = requireAuthUser($pdo, $cfg);
        requireInstructorOrAdmin($user);
        $b = readJsonBody();
        $now = nowMs();
        $id = (string) ($b['id'] ?? generateUuid('ctr'));
        $pdo->prepare(
            'INSERT INTO red_crescent_centres (id, uuid, province, city, title, address, phone, is_24h, latitude, longitude, emergency_type, added_by_instructor_code, version, is_deleted, created_at_utc, updated_at_utc)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?, ?)'
        )->execute([
            $id,
            $id,
            (string) ($b['province'] ?? 'تهران'),
            (string) ($b['city'] ?? 'تهران'),
            (string) ($b['title'] ?? ''),
            (string) ($b['address'] ?? ''),
            (string) ($b['phone'] ?? ''),
            ($b['is24h'] ?? true) ? 1 : 0,
            (float) ($b['latitude'] ?? 35.6892),
            (float) ($b['longitude'] ?? 51.3890),
            (string) ($b['emergencyType'] ?? 'پایگاه امداد و نجات و شعبه هلال احمر'),
            $user['national_code'],
            $now,
            $now,
        ]);
        appendSyncLog($pdo, 'CENTRE', $id, 'INSERT', $user['id'], 'WEB', 1, $now);
        $row = $pdo->prepare('SELECT * FROM red_crescent_centres WHERE id = ? LIMIT 1');
        $row->execute([$id]);
        sendJson(centreRowToDto($row->fetch()), 201);
    }

    // Quizzes & Attempts
    if ($method === 'GET' && $route === '/quizzes') {
        $user = requireAuthUser($pdo, $cfg);
        enforceRateLimit($pdo, 'quizlist:' . $user['id'], 120, 600);
        $rows = $pdo->query('SELECT * FROM quizzes WHERE is_deleted = 0 ORDER BY updated_at_utc DESC')->fetchAll();
        sendJson(array_map(static fn($r) => quizRowToDto($pdo, $r), $rows));
    }

    if ($method === 'POST' && $route === '/quizzes') {
        $user = requireAuthUser($pdo, $cfg);
        requireInstructorOrAdmin($user);
        $b = readJsonBody();
        $now = nowMs();
        $id = (string) ($b['id'] ?? generateUuid('quiz'));
        $uuid = (string) ($b['uuid'] ?? $id);
        $pdo->prepare(
            'INSERT INTO quizzes (id, uuid, instructor_id, instructor_name, instructor_province, scope, title, description, category, time_limit_minutes, pass_threshold, is_active, is_premium, price_rials, version, is_deleted, created_at_utc, updated_at_utc)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?, ?)'
        )->execute([
            $id,
            $uuid,
            $user['national_code'],
            (string) ($b['instructorName'] ?? $user['full_name']),
            (string) ($b['instructorProvince'] ?? $user['activity_province'] ?? 'تهران'),
            ($b['scope'] ?? '') === 'PROVINCIAL' ? 'PROVINCIAL' : 'NATIONWIDE',
            (string) ($b['title'] ?? ''),
            (string) ($b['description'] ?? ''),
            (string) ($b['category'] ?? 'تخصصی'),
            (int) ($b['timeLimitMinutes'] ?? 15),
            (int) ($b['passThreshold'] ?? 60),
            ($b['isActive'] ?? true) ? 1 : 0,
            !empty($b['isPremium']) ? 1 : 0,
            (int) ($b['priceRials'] ?? 0),
            $now,
            $now,
        ]);
        saveQuizQuestions($pdo, $id, is_array($b['questions'] ?? null) ? $b['questions'] : []);
        appendSyncLog($pdo, 'QUIZ', $uuid, 'INSERT', $user['id'], 'WEB', 1, $now);
        $row = $pdo->prepare('SELECT * FROM quizzes WHERE id = ? LIMIT 1');
        $row->execute([$id]);
        sendJson(quizRowToDto($pdo, $row->fetch()), 201);
    }

    if (preg_match('#^/quizzes/([^/]+)$#', $route, $m)) {
        $qid = urldecode($m[1]);
        if ($method === 'GET') {
            $viewer = requireAuthUser($pdo, $cfg);
            enforceRateLimit($pdo, 'quizget:' . $viewer['id'], 120, 600);
            $s = $pdo->prepare('SELECT * FROM quizzes WHERE id = ? AND is_deleted = 0 LIMIT 1');
            $s->execute([$qid]);
            $row = $s->fetch();
            if (!$row) {
                sendJson(['success' => false, 'message' => 'آزمون یافت نشد.'], 404);
            }
            sendJson(quizRowToDto($pdo, $row));
        }
        if ($method === 'PUT') {
            $user = requireAuthUser($pdo, $cfg);
            requireInstructorOrAdmin($user);
            $s = $pdo->prepare('SELECT * FROM quizzes WHERE id = ? LIMIT 1');
            $s->execute([$qid]);
            $ex = $s->fetch();
            if (!$ex) {
                sendJson(['success' => false, 'message' => 'آزمون یافت نشد.'], 404);
            }
            $b = readJsonBody();
            $now = nowMs();
            $nextVer = (int) $ex['version'] + 1;
            $pdo->prepare(
                'UPDATE quizzes SET title = ?, description = ?, scope = ?, category = ?, time_limit_minutes = ?, pass_threshold = ?, is_active = ?, is_premium = ?, price_rials = ?, version = ?, updated_at_utc = ? WHERE id = ?'
            )->execute([
                (string) ($b['title'] ?? $ex['title']),
                (string) ($b['description'] ?? $ex['description']),
                (string) ($b['scope'] ?? $ex['scope']),
                (string) ($b['category'] ?? $ex['category']),
                (int) ($b['timeLimitMinutes'] ?? $ex['time_limit_minutes']),
                (int) ($b['passThreshold'] ?? $ex['pass_threshold']),
                array_key_exists('isActive', $b) ? ($b['isActive'] ? 1 : 0) : (int) $ex['is_active'],
                array_key_exists('isPremium', $b) ? ($b['isPremium'] ? 1 : 0) : (int) $ex['is_premium'],
                (int) ($b['priceRials'] ?? $ex['price_rials']),
                $nextVer,
                $now,
                $qid,
            ]);
            if (isset($b['questions']) && is_array($b['questions'])) {
                saveQuizQuestions($pdo, $qid, $b['questions']);
            }
            appendSyncLog($pdo, 'QUIZ', $ex['uuid'], 'UPDATE', $user['id'], 'WEB', $nextVer, $now);
            $s->execute([$qid]);
            sendJson(quizRowToDto($pdo, $s->fetch()));
        }
    }

    if ($method === 'POST' && preg_match('#^/quizzes/([^/]+)/submit$#', $route, $m)) {
        $user = requireAuthUser($pdo, $cfg);
        enforceRateLimit($pdo, 'submit:' . $user['id'], 40, 600);
        $qid = urldecode($m[1]);
        $s = $pdo->prepare('SELECT * FROM quizzes WHERE id = ? AND is_deleted = 0 LIMIT 1');
        $s->execute([$qid]);
        $quiz = $s->fetch();
        if (!$quiz) {
            sendJson(['success' => false, 'message' => 'آزمون یافت نشد.'], 404);
        }
        // Paid quizzes require a verified purchase (or staff access) before scoring.
        if ((int) ($quiz['is_premium'] ?? 0) === 1 && !in_array($user['role'] ?? '', ['INSTRUCTOR', 'ADMIN'], true)) {
            $paidStmt = $pdo->prepare("SELECT 1 FROM wp_mt_lms_payments WHERE quiz_id = ? AND status = 'paid' AND (mobile = ? OR customer_name = ?) LIMIT 1");
            $paidStmt->execute([$quiz['id'], (string) $user['mobile_number'], (string) $user['full_name']]);
            if (!$paidStmt->fetchColumn()) {
                sendJson(['success' => false, 'message' => 'برای شرکت در این آزمون باید پرداخت را تکمیل کنید.'], 402);
            }
        }
        $b = readJsonBody();
        $attId = (string) ($b['attemptUuid'] ?? generateUuid('att'));
        $exStmt = $pdo->prepare('SELECT * FROM quiz_attempts WHERE id = ? LIMIT 1');
        $exStmt->execute([$attId]);
        $existingAtt = $exStmt->fetch();
        if ($existingAtt) {
            if ((string) $existingAtt['user_id'] !== (string) $user['id']) {
                sendJson(['success' => false, 'message' => 'این شناسه تلاش متعلق به کاربر دیگری است.'], 403);
            }
            sendJson(attemptRowToDto($pdo, $existingAtt));
        }

        $quizDto = quizRowToDto($pdo, $quiz);
        $questions = $quizDto['questions'];
        $answers = is_array($b['answers'] ?? null) ? $b['answers'] : [];
        $correct = 0;
        foreach ($questions as $q) {
            $ansVal = $answers[(string) $q['id']] ?? null;
            if ($ansVal !== null && (int) $ansVal === (int) $q['correctOptionIndex']) {
                $correct++;
            }
        }
        $total = count($questions);
        $scorePct = $total > 0 ? (int) floor(($correct * 100) / $total) : 0;
        $passed = $scorePct >= (int) ($quiz['pass_threshold'] ?: 60);
        $completedAt = (int) ($b['completedAt'] ?? nowMs());
        $serverNow = nowMs();
        // Do not trust client clocks: keep it within the last 30 days and never future.
        if ($completedAt <= 0 || $completedAt > $serverNow) {
            $completedAt = $serverNow;
        }
        if ($completedAt < $serverNow - (30 * 24 * 3600 * 1000)) {
            $completedAt = $serverNow;
        }
        $now = $completedAt;
        $platform = ($b['platform'] ?? '') === 'ANDROID' ? 'ANDROID' : 'WEB';

        $pdo->prepare(
            'INSERT INTO quiz_attempts (id, quiz_id, quiz_title, user_id, user_national_code, score_percentage, correct_count, total_count, passed, platform, completed_at_utc, version, is_deleted, updated_at_utc)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?)'
        )->execute([$attId, $quiz['id'], $quiz['title'], $user['id'], $user['national_code'], $scorePct, $correct, $total, $passed ? 1 : 0, $platform, $now, $now]);

        $insAns = $pdo->prepare(
            'INSERT INTO answers (id, attempt_id, question_id, selected_option_index, is_correct) VALUES (?, ?, ?, ?, ?)'
        );
        foreach ($questions as $q) {
            $sel = $answers[(string) $q['id']] ?? -1;
            $insAns->execute([generateUuid('ans'), $attId, (string) $q['id'], (int) $sel, ((int) $sel === (int) $q['correctOptionIndex']) ? 1 : 0]);
        }
        if ($passed) {
            $pdo->prepare('UPDATE users SET total_points = total_points + 50, version = version + 1, updated_at_utc = ? WHERE id = ?')
                ->execute([$now, $user['id']]);
        }
        appendSyncLog($pdo, 'ATTEMPT', $attId, 'INSERT', $user['id'], $platform, 1, $now);
        $exStmt->execute([$attId]);
        sendJson(attemptRowToDto($pdo, $exStmt->fetch()));
    }

    if ($method === 'GET' && preg_match('#^/users/([^/]+)/attempts$#', $route, $m)) {
        $user = requireAuthUser($pdo, $cfg);
        $targetId = urldecode($m[1]);
        if ($user['id'] !== $targetId && $user['national_code'] !== $targetId && !in_array($user['role'], ['INSTRUCTOR', 'ADMIN'], true)) {
            sendJson(['success' => false, 'message' => 'عدم مجوز دسترسی به کارنامه کاربر دیگر.'], 403);
        }
        $stmt = $pdo->prepare(
            'SELECT * FROM quiz_attempts WHERE is_deleted = 0 AND (user_id = ? OR user_national_code = ?) ORDER BY completed_at_utc DESC'
        );
        $stmt->execute([$targetId, $targetId]);
        sendJson(array_map(static fn($r) => attemptRowToDto($pdo, $r), $stmt->fetchAll()));
    }

    // Resources & Files
    if ($method === 'GET' && $route === '/resources') {
        $prov = trim((string) ($_GET['province'] ?? ''));
        if ($prov !== '') {
            $stmt = $pdo->prepare(
                'SELECT * FROM resources WHERE is_deleted = 0 AND (scope = "NATIONWIDE" OR province = ?) ORDER BY updated_at_utc DESC'
            );
            $stmt->execute([$prov]);
            $rows = $stmt->fetchAll();
        } else {
            $rows = $pdo->query('SELECT * FROM resources WHERE is_deleted = 0 ORDER BY updated_at_utc DESC')->fetchAll();
        }
        sendJson(array_map('resourceRowToDto', $rows));
    }

    if ($method === 'POST' && $route === '/resources') {
        $user = requireAuthUser($pdo, $cfg);
        requireInstructorOrAdmin($user);
        $meta = [];
        if (isset($_POST['metadata'])) {
            $meta = json_decode((string) $_POST['metadata'], true) ?: [];
        } elseif (!empty($_POST)) {
            $meta = $_POST;
        } else {
            $meta = readJsonBody();
        }

        $uploaded = !empty($_FILES) ? reset($_FILES) : null;
        if (is_array($uploaded) && ($uploaded['error'] ?? UPLOAD_ERR_NO_FILE) === UPLOAD_ERR_OK) {
            if ((int) ($uploaded['size'] ?? 0) > 15 * 1024 * 1024) {
                sendJson(['success' => false, 'message' => 'حجم فایل بیش از حد مجاز (۱۵ مگابایت) است.'], 413);
            }
            $bytes = file_get_contents((string) $uploaded['tmp_name']);
            $fileName = sanitizeFilename((string) ($uploaded['name'] ?? 'resource.bin'));
            $mimeType = (string) ($uploaded['type'] ?: 'application/octet-stream');
        } elseif (!empty($meta['fileBase64']) && !empty($meta['fileName'])) {
            $rawB64 = (string) $meta['fileBase64'];
            if (strlen($rawB64) > 21 * 1024 * 1024) {
                sendJson(['success' => false, 'message' => 'حجم فایل بیش از حد مجاز است.'], 413);
            }
            $bytes = base64_decode($rawB64, true);
            if ($bytes === false) {
                sendJson(['success' => false, 'message' => 'محتوای فایل Base64 نامعتبر است.'], 400);
            }
            $fileName = sanitizeFilename((string) $meta['fileName']);
            $mimeType = (string) ($meta['mimeType'] ?? 'application/octet-stream');
        } else {
            $bytes = (string) ($meta['description'] ?? $meta['title'] ?? 'Helal Ahmar Resource');
            $fileName = sanitizeFilename((string) ($meta['fileName'] ?? (($meta['id'] ?? 'resource') . '.txt')));
            $mimeType = (string) ($meta['mimeType'] ?? 'text/plain; charset=utf-8');
        }

        if (strlen((string) $bytes) > 15 * 1024 * 1024) {
            sendJson(['success' => false, 'message' => 'حجم فایل بیش از حد مجاز است.'], 413);
        }
        // Never serve uploads as active HTML/JS/SVG from the site origin.
        $mimeBase = strtolower(trim(explode(';', $mimeType)[0]));
        $dangerousMime = ['text/html', 'application/xhtml+xml', 'application/xml', 'text/xml', 'image/svg+xml', 'application/javascript', 'text/javascript', 'application/x-javascript', 'application/x-httpd-php', 'application/x-php'];
        if (in_array($mimeBase, $dangerousMime, true)) {
            $mimeType = 'application/octet-stream';
        }
        $fileName = preg_replace('/\.(php\d?|phtml|phar|htaccess|html?|svg|js)$/i', '.bin', $fileName) ?: $fileName;

        $now = nowMs();
        $id = (string) ($meta['id'] ?? generateUuid('res'));
        $fileId = (string) ($meta['fileId'] ?? generateUuid('file'));
        $checksum = hash('sha256', $bytes);
        $diskName = $fileId . '_' . $fileName;
        $realStorage = realpath($storageDir) ?: $storageDir;
        $diskPath = $realStorage . DIRECTORY_SEPARATOR . $diskName;
        file_put_contents($diskPath, $bytes);

        $sizeBytes = strlen($bytes);
        $sizeLabel = (string) ($meta['fileSize'] ?? formatByteSize($sizeBytes));
        $uploadDate = str_replace('-', '/', date('Y-m-d'));
        $allowDl = (!array_key_exists('allowDownload', $meta) || ($meta['allowDownload'] !== false && $meta['allowDownload'] !== 'false')) ? 1 : 0;

        $pdo->prepare(
            'INSERT INTO resources (id, uuid, file_id, instructor_national_code, instructor_name, province, scope, title, description, file_type, file_name, mime_type, size_bytes, file_size_label, storage_path, file_url, checksum_sha256, allow_download, download_count, upload_date, version, is_deleted, created_at_utc, updated_at_utc)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, 1, 0, ?, ?)'
        )->execute([
            $id,
            $id,
            $fileId,
            $user['national_code'],
            (string) ($meta['instructorName'] ?? $user['full_name']),
            (string) ($meta['province'] ?? $user['activity_province'] ?? 'تهران'),
            ($meta['scope'] ?? '') === 'NATIONWIDE' ? 'NATIONWIDE' : 'PROVINCIAL',
            (string) ($meta['title'] ?? $fileName),
            (string) ($meta['description'] ?? ''),
            (string) ($meta['fileType'] ?? 'DOCUMENT'),
            $fileName,
            $mimeType,
            $sizeBytes,
            $sizeLabel,
            $diskName,
            '/api/files/' . $fileId . '/download',
            $checksum,
            $allowDl,
            $uploadDate,
            $now,
            $now,
        ]);
        appendSyncLog($pdo, 'RESOURCE', $id, 'INSERT', $user['id'], 'WEB', 1, $now);
        $row = $pdo->prepare('SELECT * FROM resources WHERE id = ? LIMIT 1');
        $row->execute([$id]);
        sendJson(resourceRowToDto($row->fetch()), 201);
    }

    if ($method === 'GET' && preg_match('#^/files/([^/]+)/metadata$#', $route, $m)) {
        $fid = urldecode($m[1]);
        $stmt = $pdo->prepare('SELECT * FROM resources WHERE (file_id = ? OR id = ?) AND is_deleted = 0 LIMIT 1');
        $stmt->execute([$fid, $fid]);
        $row = $stmt->fetch();
        if (!$row) {
            sendJson(['success' => false, 'message' => 'فایل درخواستی یافت نشد.'], 404);
        }
        // Signed download links are only minted for files the caller may access.
        if (!(int) ($row['allow_download'] ?? 1)) {
            $viewer = extractBearerUser($pdo, $cfg);
            if (!$viewer || !in_array($viewer['role'] ?? '', ['INSTRUCTOR', 'ADMIN'], true)) {
                sendJson(['success' => false, 'message' => 'دسترسی به این فایل محدود است.'], 403);
            }
        }
        $signed = signJwt(['sub' => $row['file_id'], 'scope' => 'file_download'], (string) ($cfg['file_sign_secret'] ?: $cfg['jwt_secret']), 600);
        sendJson([
            'fileId' => $row['file_id'],
            'fileName' => $row['file_name'],
            'mimeType' => $row['mime_type'],
            'sizeBytes' => (int) $row['size_bytes'],
            'checksumSha256' => $row['checksum_sha256'],
            'downloadUrl' => '/api/files/' . $row['file_id'] . '/download?token=' . $signed,
            'updatedAt' => (int) $row['updated_at_utc'],
        ]);
    }

    if ($method === 'GET' && preg_match('#^/files/([^/]+)/download$#', $route, $m)) {
        $fid = urldecode($m[1]);
        $stmt = $pdo->prepare('SELECT * FROM resources WHERE (file_id = ? OR id = ?) AND is_deleted = 0 LIMIT 1');
        $stmt->execute([$fid, $fid]);
        $row = $stmt->fetch();
        if (!$row) {
            sendJson(['success' => false, 'message' => 'فایل یافت نشد.'], 404);
        }
        $user = extractBearerUser($pdo, $cfg);
        $qToken = (string) ($_GET['token'] ?? '');
        $claims = $qToken !== '' ? verifyJwt($qToken, (string) ($cfg['file_sign_secret'] ?: $cfg['jwt_secret'])) : null;
        $validToken = $claims && ($claims['scope'] ?? '') === 'file_download' && ($claims['sub'] ?? '') === $row['file_id'];
        if (!$user && !$validToken) {
            sendJson(['success' => false, 'message' => 'دسترسی غیرمجاز؛ توکن دانلود معتبر نیست.'], 401);
        }
        if (!(int) $row['allow_download'] && (!$user || !in_array($user['role'], ['INSTRUCTOR', 'ADMIN'], true))) {
            sendJson(['success' => false, 'message' => 'مجوز دانلود این فایل توسط مربی غیرفعال شده است.'], 403);
        }
        $realStorage = realpath($storageDir);
        $target = $realStorage ? realpath($realStorage . DIRECTORY_SEPARATOR . basename((string) $row['storage_path'])) : false;
        if (!$realStorage || !$target || !str_starts_with($target, $realStorage . DIRECTORY_SEPARATOR) || !is_file($target)) {
            sendJson(['success' => false, 'message' => 'فایل فیزیکی روی سرور موجود نیست.'], 404);
        }
        $pdo->prepare('UPDATE resources SET download_count = download_count + 1 WHERE id = ?')->execute([$row['id']]);
        header('ETag: "' . $row['checksum_sha256'] . '"');
        header('Content-Type: ' . ($row['mime_type'] ?: 'application/octet-stream'));
        header('Content-Disposition: attachment; filename="' . rawurlencode((string) $row['file_name']) . '"');
        header('Content-Length: ' . (string) filesize($target));
        readfile($target);
        exit;
    }

    // Direct /storage/resources/<filename> handler (path-confined to STORAGE_DIR)
    if ($method === 'GET' && preg_match('#^/storage/(?:resources/)?(.+)$#', $route, $m)) {
        $rel = ltrim(rawurldecode($m[1]), '/');
        if ($rel === '' || str_contains($rel, "\0") || str_contains($rel, '..')) {
            sendJson(['success' => false, 'message' => 'مسیر فایل غیرمجاز است.'], 403);
        }
        $realStorage = realpath($storageDir);
        $target = $realStorage ? realpath($realStorage . DIRECTORY_SEPARATOR . basename($rel)) : false;
        if (!$realStorage || !$target || !str_starts_with($target, $realStorage . DIRECTORY_SEPARATOR) || !is_file($target)) {
            sendJson(['success' => false, 'message' => 'فایل یافت نشد.'], 404);
        }
        $rStmt = $pdo->prepare('SELECT file_id, allow_download, mime_type, file_name FROM resources WHERE storage_path = ? AND is_deleted = 0 LIMIT 1');
        $rStmt->execute([basename($target)]);
        $resRow = $rStmt->fetch();
        if ($resRow && !(int) $resRow['allow_download']) {
            $user = extractBearerUser($pdo, $cfg);
            $qToken = (string) ($_GET['token'] ?? '');
            $claims = $qToken !== '' ? verifyJwt($qToken, (string) ($cfg['file_sign_secret'] ?: $cfg['jwt_secret'])) : null;
            $validToken = $claims && ($claims['scope'] ?? '') === 'file_download' && ($claims['sub'] ?? '') === $resRow['file_id'];
            $isInst = $user && in_array($user['role'], ['INSTRUCTOR', 'ADMIN'], true);
            if (!$isInst && !$validToken) {
                sendJson(['success' => false, 'message' => 'مجوز دانلود این فایل محدود شده است.'], 403);
            }
        }
        header('Content-Type: ' . (($resRow['mime_type'] ?? '') ?: 'application/octet-stream'));
        header('Content-Disposition: attachment; filename="' . rawurlencode((string) ($resRow['file_name'] ?? basename($target))) . '"');
        header('X-Content-Type-Options: nosniff');
        header('Content-Length: ' . (string) filesize($target));
        readfile($target);
        exit;
    }

    // Sync Routes
    if ($method === 'GET' && $route === '/sync/version') {
        handleSyncVersion($pdo);
    }
    if ($method === 'GET' && $route === '/sync/pull') {
        handleSyncPull($pdo, $cfg);
    }
    if ($method === 'POST' && $route === '/sync/push') {
        handleSyncPush($pdo, $cfg);
    }

    sendJson(['success' => false, 'message' => 'مسیر سرویس API یافت نشد.'], 404);
} catch (Throwable $e) {
    sendJson(['success' => false, 'message' => 'خطای داخلی سرور رخ داد.'], 500);
}
