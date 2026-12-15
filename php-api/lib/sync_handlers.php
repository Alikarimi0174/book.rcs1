<?php
declare(strict_types=1);

function handleSyncVersion(PDO $pdo): never
{
    sendJson([
        'serverVersion' => getServerVersion($pdo),
        'serverTimestamp' => nowMs(),
    ]);
}

function handleSyncPull(PDO $pdo, array $cfg): never
{
    $rawSince = $_GET['since'] ?? '';
    $since = 0;
    if (trim((string) $rawSince) !== '') {
        $str = trim((string) $rawSince);
        if (preg_match('/^\d+$/', $str)) {
            $since = (int) $str;
        } else {
            $parsed = strtotime($str);
            if ($parsed === false) {
                sendJson([
                    'success' => false,
                    'message' => 'پارامتر since نامعتبر است؛ مقدار عددی میلی‌ثانیه یا تاریخ ISO-8601 ارسال کنید.',
                ], 400);
            }
            $since = $parsed * 1000;
        }
    }
    if ($since < 0) {
        sendJson(['success' => false, 'message' => 'پارامتر since باید نامنفی باشد.'], 400);
    }

    $limit = min(max((int) ($_GET['limit'] ?? 500), 1), 1000);
    // Pulling the full dataset requires an authenticated session; anonymous
    // callers must not be able to scrape exams/answers in bulk.
    $reqUser = requireAuthUser($pdo, $cfg);
    enforceRateLimit($pdo, 'pull:' . $reqUser['id'], 120, 600);
    $now = nowMs();

    $fetchList = static function (string $sql, array $params) use ($pdo): array {
        $stmt = $pdo->prepare($sql);
        foreach ($params as $idx => $val) {
            $type = is_int($val) ? PDO::PARAM_INT : PDO::PARAM_STR;
            $stmt->bindValue($idx + 1, $val, $type);
        }
        $stmt->execute();
        return $stmt->fetchAll();
    };

    $categories = array_map('categoryRowToDto', $fetchList(
        'SELECT * FROM categories WHERE updated_at_utc > ? ORDER BY priority_order ASC LIMIT ?',
        [$since, $limit]
    ));
    $courses = array_map(
        static fn($r) => courseRowToDto($pdo, $r),
        $fetchList('SELECT * FROM courses WHERE updated_at_utc > ? ORDER BY updated_at_utc ASC LIMIT ?', [$since, $limit])
    );
    $scenarios = array_map(
        static fn($r) => scenarioRowToDto($pdo, $r),
        $fetchList('SELECT * FROM scenarios WHERE updated_at_utc > ? ORDER BY updated_at_utc ASC LIMIT ?', [$since, $limit])
    );
    $resources = array_map('resourceRowToDto', $fetchList(
        'SELECT * FROM resources WHERE updated_at_utc > ? ORDER BY updated_at_utc ASC LIMIT ?',
        [$since, $limit]
    ));
    $quizzes = array_map(
        static fn($r) => quizRowToDto($pdo, $r),
        $fetchList('SELECT * FROM quizzes WHERE updated_at_utc > ? ORDER BY updated_at_utc ASC LIMIT ?', [$since, $limit])
    );
    $centres = array_map('centreRowToDto', $fetchList(
        'SELECT * FROM red_crescent_centres WHERE updated_at_utc > ? ORDER BY updated_at_utc ASC LIMIT ?',
        [$since, $limit]
    ));
    $smsTemplates = array_map('smsRowToDto', $fetchList(
        'SELECT * FROM sms_templates WHERE updated_at_utc > ? ORDER BY updated_at_utc ASC LIMIT ?',
        [$since, $limit]
    ));
    $attempts = array_map(
        static fn($r) => attemptRowToDto($pdo, $r),
        $fetchList(
            'SELECT * FROM quiz_attempts WHERE updated_at_utc > ? AND (user_id = ? OR user_national_code = ?) ORDER BY updated_at_utc ASC LIMIT ?',
            [$since, $reqUser['id'], $reqUser['national_code'], $limit]
        )
    );
    $syncLog = array_map(static fn($r) => [
        'id' => (string) $r['id'],
        'entityType' => $r['entity_type'],
        'entityUuid' => $r['entity_uuid'],
        'operation' => $r['operation'],
        'platform' => $r['platform'],
        'version' => (int) $r['version'],
        'updatedAt' => (int) $r['updated_at_utc'],
    ], $fetchList(
        'SELECT id, entity_type, entity_uuid, operation, platform, version, updated_at_utc FROM sync_log WHERE updated_at_utc > ? ORDER BY updated_at_utc ASC LIMIT ?',
        [$since, $limit]
    ));

    $all = array_merge($categories, $courses, $scenarios, $resources, $quizzes, $centres, $smsTemplates, $attempts);
    $timestamps = array_map(static fn($item) => (int) ($item['updatedAt'] ?? 0), $all);
    $nextSince = !empty($timestamps) ? max($timestamps) : $since;

    sendJson([
        'sinceTimestamp' => $since,
        'nextSince' => $nextSince,
        'totalChanges' => count($all),
        'serverTimestamp' => $now,
        'serverVersion' => getServerVersion($pdo),
        'categories' => $categories,
        'courses' => $courses,
        'scenarios' => $scenarios,
        'resources' => $resources,
        'quizzes' => $quizzes,
        'centres' => $centres,
        'smsTemplates' => $smsTemplates,
        'attempts' => $attempts,
        'syncLog' => $syncLog,
    ]);
}

function handleSyncPush(PDO $pdo, array $cfg): never
{
    $user = requireAuthUser($pdo, $cfg);
    enforceRateLimit($pdo, 'push:' . $user['id'], 120, 600);
    $body = readJsonBody();
    $requestId = trim((string) ($body['requestId'] ?? ($_SERVER['HTTP_X_REQUEST_ID'] ?? '')));
    if ($requestId === '') {
        sendJson(['success' => false, 'message' => 'شناسه یکتا (requestId) الزامی است.'], 400);
    }

    $idempStmt = $pdo->prepare('SELECT response_json FROM idempotency_keys WHERE request_id = ? AND user_id = ? LIMIT 1');
    $idempStmt->execute([$requestId, $user['id']]);
    $cached = $idempStmt->fetchColumn();
    if ($cached !== false) {
        http_response_code(200);
        header('Content-Type: application/json; charset=utf-8');
        echo (string) $cached;
        exit;
    }

    $changes = is_array($body['changes'] ?? null) ? $body['changes'] : [];
    $platform = ($body['clientPlatform'] ?? '') === 'WEB' ? 'WEB' : 'ANDROID';
    $applied = [];
    $conflicts = [];
    $now = nowMs();
    $isInstructor = in_array($user['role'] ?? '', ['INSTRUCTOR', 'ADMIN'], true);

    foreach ($changes as $ch) {
        if (!is_array($ch)) {
            continue;
        }
        $entityType = (string) ($ch['entityType'] ?? '');
        $payload = is_string($ch['payloadJson'] ?? null)
            ? (json_decode($ch['payloadJson'], true) ?: [])
            : (is_array($ch['payload'] ?? null) ? $ch['payload'] : []);
        $uuid = (string) ($ch['uuid'] ?? ($payload['id'] ?? generateUuid('ent')));
        $clientVer = (int) ($ch['version'] ?? 1);
        $op = (string) ($ch['operationType'] ?? 'UPDATE');

        if (in_array($entityType, ['COURSE', 'SCENARIO', 'RESOURCE', 'QUIZ', 'CENTRE'], true) && !$isInstructor) {
            sendJson(['success' => false, 'message' => 'کاربر مجاز به ویرایش ' . $entityType . ' نیست.'], 403);
        }

        if ($entityType === 'RESOURCE') {
            $stmt = $pdo->prepare('SELECT * FROM resources WHERE uuid = ? LIMIT 1');
            $stmt->execute([$uuid]);
            $existing = $stmt->fetch();
            if ($existing && $clientVer < (int) $existing['version']) {
                $conflicts[] = [
                    'entityType' => 'RESOURCE',
                    'uuid' => $uuid,
                    'title' => $existing['title'],
                    'serverVersion' => (int) $existing['version'],
                    'serverUpdatedAt' => (int) $existing['updated_at_utc'],
                    'serverPayloadJson' => json_encode(resourceRowToDto($existing), JSON_UNESCAPED_UNICODE),
                    'reason' => 'VERSION_CONFLICT',
                ];
                continue;
            }
            $nextVer = $existing ? max($clientVer, (int) $existing['version']) + 1 : $clientVer;
            if ($op === 'DELETE' || !empty($payload['isDeleted'])) {
                if ($existing) {
                    $pdo->prepare('UPDATE resources SET is_deleted = 1, version = ?, updated_at_utc = ? WHERE uuid = ?')
                        ->execute([$nextVer, $now, $uuid]);
                }
            } elseif ($existing) {
                $pdo->prepare(
                    'UPDATE resources SET title = ?, description = ?, scope = ?, province = ?, allow_download = ?, file_type = ?, file_name = ?, file_size_label = ?, version = ?, updated_at_utc = ? WHERE uuid = ?'
                )->execute([
                    (string) ($payload['title'] ?? $existing['title']),
                    (string) ($payload['description'] ?? $existing['description']),
                    (string) ($payload['scope'] ?? $existing['scope']),
                    (string) ($payload['province'] ?? $existing['province']),
                    array_key_exists('allowDownload', $payload) ? ($payload['allowDownload'] ? 1 : 0) : (int) $existing['allow_download'],
                    (string) ($payload['fileType'] ?? $existing['file_type']),
                    (string) ($payload['fileName'] ?? $existing['file_name']),
                    (string) ($payload['fileSize'] ?? $existing['file_size_label']),
                    $nextVer,
                    $now,
                    $uuid,
                ]);
            } else {
                $fileId = (string) ($payload['fileId'] ?? generateUuid('file'));
                $pdo->prepare(
                    'INSERT INTO resources (id, uuid, file_id, instructor_national_code, instructor_name, province, scope, title, description, file_type, file_name, mime_type, size_bytes, file_size_label, storage_path, file_url, checksum_sha256, allow_download, download_count, upload_date, version, is_deleted, created_at_utc, updated_at_utc)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, "", ?, "", ?, 0, ?, ?, 0, ?, ?)'
                )->execute([
                    $uuid,
                    $uuid,
                    $fileId,
                    (string) ($payload['instructorNationalCode'] ?? $user['national_code']),
                    (string) ($payload['instructorName'] ?? $user['full_name']),
                    (string) ($payload['province'] ?? $user['activity_province']),
                    (string) ($payload['scope'] ?? 'PROVINCIAL'),
                    (string) ($payload['title'] ?? 'فایل آموزشی'),
                    (string) ($payload['description'] ?? ''),
                    (string) ($payload['fileType'] ?? 'PDF'),
                    (string) ($payload['fileName'] ?? 'resource.pdf'),
                    (string) ($payload['mimeType'] ?? 'application/pdf'),
                    (string) ($payload['fileSize'] ?? '0 KB'),
                    '/api/files/' . $fileId . '/download',
                    ($payload['allowDownload'] ?? true) ? 1 : 0,
                    (string) ($payload['uploadDate'] ?? date('Y-m-d')),
                    $nextVer,
                    $now,
                    $now,
                ]);
            }
            appendSyncLog($pdo, 'RESOURCE', $uuid, $op, $user['id'], $platform, $nextVer, $now);
            $applied[] = ['entityType' => 'RESOURCE', 'uuid' => $uuid, 'serverId' => $uuid, 'newVersion' => $nextVer];
        } elseif ($entityType === 'QUIZ') {
            $stmt = $pdo->prepare('SELECT * FROM quizzes WHERE uuid = ? LIMIT 1');
            $stmt->execute([$uuid]);
            $existing = $stmt->fetch();
            if ($existing && $clientVer < (int) $existing['version']) {
                $dto = quizRowToDto($pdo, $existing);
                $dto['questionsJson'] = json_encode($dto['questions'], JSON_UNESCAPED_UNICODE);
                $conflicts[] = [
                    'entityType' => 'QUIZ',
                    'uuid' => $uuid,
                    'title' => $existing['title'],
                    'serverVersion' => (int) $existing['version'],
                    'serverUpdatedAt' => (int) $existing['updated_at_utc'],
                    'serverPayloadJson' => json_encode($dto, JSON_UNESCAPED_UNICODE),
                    'reason' => 'VERSION_CONFLICT',
                ];
                continue;
            }
            $nextVer = $existing ? max($clientVer, (int) $existing['version']) + 1 : $clientVer;
            $questions = [];
            if (is_array($payload['questions'] ?? null)) {
                $questions = $payload['questions'];
            } elseif (is_string($payload['questionsJson'] ?? null)) {
                $questions = json_decode($payload['questionsJson'], true) ?: [];
            }

            if ($op === 'DELETE' || !empty($payload['isDeleted'])) {
                if ($existing) {
                    $pdo->prepare('UPDATE quizzes SET is_deleted = 1, version = ?, updated_at_utc = ? WHERE uuid = ?')
                        ->execute([$nextVer, $now, $uuid]);
                }
            } elseif ($existing) {
                $pdo->prepare(
                    'UPDATE quizzes SET title = ?, description = ?, scope = ?, is_active = ?, is_premium = ?, price_rials = ?, version = ?, updated_at_utc = ? WHERE uuid = ?'
                )->execute([
                    (string) ($payload['title'] ?? $existing['title']),
                    (string) ($payload['description'] ?? $existing['description']),
                    (string) ($payload['scope'] ?? $existing['scope']),
                    array_key_exists('isActive', $payload) ? ($payload['isActive'] ? 1 : 0) : (int) $existing['is_active'],
                    array_key_exists('isPremium', $payload) ? ($payload['isPremium'] ? 1 : 0) : (int) $existing['is_premium'],
                    (int) ($payload['priceRials'] ?? $existing['price_rials']),
                    $nextVer,
                    $now,
                    $uuid,
                ]);
                if (!empty($questions)) {
                    saveQuizQuestions($pdo, $existing['id'], $questions);
                }
            } else {
                $pdo->prepare(
                    'INSERT INTO quizzes (id, uuid, instructor_id, instructor_name, instructor_province, scope, title, description, category, time_limit_minutes, pass_threshold, is_active, is_premium, price_rials, version, is_deleted, created_at_utc, updated_at_utc)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?)'
                )->execute([
                    $uuid,
                    $uuid,
                    (string) ($payload['instructorId'] ?? $user['national_code']),
                    (string) ($payload['instructorName'] ?? $user['full_name']),
                    (string) ($payload['instructorProvince'] ?? $user['activity_province']),
                    (string) ($payload['scope'] ?? 'PROVINCIAL'),
                    (string) ($payload['title'] ?? 'آزمون'),
                    (string) ($payload['description'] ?? ''),
                    (string) ($payload['category'] ?? 'تخصصی'),
                    (int) ($payload['timeLimitMinutes'] ?? 15),
                    (int) ($payload['passThreshold'] ?? 60),
                    ($payload['isActive'] ?? true) ? 1 : 0,
                    !empty($payload['isPremium']) ? 1 : 0,
                    (int) ($payload['priceRials'] ?? 0),
                    $nextVer,
                    $now,
                    $now,
                ]);
                saveQuizQuestions($pdo, $uuid, $questions);
            }
            appendSyncLog($pdo, 'QUIZ', $uuid, $op, $user['id'], $platform, $nextVer, $now);
            $applied[] = ['entityType' => 'QUIZ', 'uuid' => $uuid, 'serverId' => $uuid, 'newVersion' => $nextVer];
        } elseif ($entityType === 'CENTRE') {
            $stmt = $pdo->prepare('SELECT * FROM red_crescent_centres WHERE uuid = ? LIMIT 1');
            $stmt->execute([$uuid]);
            $existing = $stmt->fetch();
            $nextVer = $existing ? ((int) $existing['version'] + 1) : 1;
            if (!$existing) {
                $pdo->prepare(
                    'INSERT INTO red_crescent_centres (id, uuid, province, city, title, address, phone, is_24h, latitude, longitude, emergency_type, added_by_instructor_code, version, is_deleted, created_at_utc, updated_at_utc)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?, ?)'
                )->execute([
                    $uuid,
                    $uuid,
                    (string) ($payload['province'] ?? 'تهران'),
                    (string) ($payload['city'] ?? 'تهران'),
                    (string) ($payload['title'] ?? ''),
                    (string) ($payload['address'] ?? ''),
                    (string) ($payload['phone'] ?? ''),
                    ($payload['is24h'] ?? true) ? 1 : 0,
                    (float) ($payload['latitude'] ?? 35.6892),
                    (float) ($payload['longitude'] ?? 51.3890),
                    (string) ($payload['emergencyType'] ?? 'پایگاه امداد'),
                    (string) ($payload['addedByInstructorCode'] ?? $user['national_code']),
                    $now,
                    $now,
                ]);
            } else {
                $pdo->prepare(
                    'UPDATE red_crescent_centres SET title = ?, address = ?, phone = ?, is_deleted = ?, version = ?, updated_at_utc = ? WHERE uuid = ?'
                )->execute([
                    (string) ($payload['title'] ?? $existing['title']),
                    (string) ($payload['address'] ?? $existing['address']),
                    (string) ($payload['phone'] ?? $existing['phone']),
                    !empty($payload['isDeleted']) ? 1 : 0,
                    $nextVer,
                    $now,
                    $uuid,
                ]);
            }
            appendSyncLog($pdo, 'CENTRE', $uuid, $op, $user['id'], $platform, $nextVer, $now);
            $applied[] = ['entityType' => 'CENTRE', 'uuid' => $uuid, 'serverId' => $uuid, 'newVersion' => $nextVer];
        } elseif ($entityType === 'SMS_TEMPLATE') {
            $stmt = $pdo->prepare('SELECT * FROM sms_templates WHERE uuid = ? LIMIT 1');
            $stmt->execute([$uuid]);
            $existing = $stmt->fetch();
            $nextVer = $existing ? ((int) $existing['version'] + 1) : 1;
            if ($op === 'DELETE' || !empty($payload['isDeleted'])) {
                if ($existing) {
                    $pdo->prepare('UPDATE sms_templates SET is_deleted = 1, version = ?, updated_at_utc = ? WHERE uuid = ?')
                        ->execute([$nextVer, $now, $uuid]);
                }
            } elseif ($existing) {
                $pdo->prepare(
                    'UPDATE sms_templates SET title = ?, category = ?, severity = ?, message_body = ?, victim_status_hint = ?, version = ?, updated_at_utc = ? WHERE uuid = ?'
                )->execute([
                    (string) ($payload['title'] ?? $existing['title']),
                    (string) ($payload['category'] ?? $existing['category']),
                    (string) ($payload['severity'] ?? $existing['severity']),
                    (string) ($payload['messageBody'] ?? $existing['message_body']),
                    (string) ($payload['victimStatusHint'] ?? $existing['victim_status_hint']),
                    $nextVer,
                    $now,
                    $uuid,
                ]);
            } else {
                $pdo->prepare(
                    'INSERT INTO sms_templates (id, uuid, title, category, severity, message_body, victim_status_hint, target_number, is_custom, usage_count, version, is_deleted, created_at_utc, updated_at_utc)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?, ?)'
                )->execute([
                    $uuid,
                    $uuid,
                    (string) ($payload['title'] ?? 'الگوی پیامک'),
                    (string) ($payload['category'] ?? 'سفارشی'),
                    (string) ($payload['severity'] ?? 'CRITICAL'),
                    (string) ($payload['messageBody'] ?? ''),
                    (string) ($payload['victimStatusHint'] ?? '۱ مصدوم'),
                    (string) ($payload['targetNumber'] ?? '112'),
                    !empty($payload['isCustom']) ? 1 : 0,
                    (int) ($payload['usageCount'] ?? 0),
                    $now,
                    $now,
                ]);
            }
            appendSyncLog($pdo, 'SMS_TEMPLATE', $uuid, $op, $user['id'], $platform, $nextVer, $now);
            $applied[] = ['entityType' => 'SMS_TEMPLATE', 'uuid' => $uuid, 'serverId' => $uuid, 'newVersion' => $nextVer];
        } elseif ($entityType === 'ATTEMPT') {
            $stmt = $pdo->prepare('SELECT * FROM quiz_attempts WHERE id = ? LIMIT 1');
            $stmt->execute([$uuid]);
            $existing = $stmt->fetch();
            if (!$existing) {
                // Never trust client-supplied scores: recompute from the stored
                // answer key, exactly like the REST submit endpoint.
                $examId = (string) ($payload['examId'] ?? '');
                $quiz = null;
                if ($examId !== '') {
                    $qStmt = $pdo->prepare('SELECT * FROM quizzes WHERE id = ? AND is_deleted = 0 LIMIT 1');
                    $qStmt->execute([$examId]);
                    $quiz = $qStmt->fetch() ?: null;
                }
                $questions = $quiz ? quizRowToDto($pdo, $quiz)['questions'] : [];
                $rawAnswers = $payload['answersJson'] ?? ($payload['answers'] ?? []);
                if (is_string($rawAnswers)) {
                    $rawAnswers = json_decode($rawAnswers, true);
                }
                $answers = is_array($rawAnswers) ? $rawAnswers : [];
                $correct = 0;
                foreach ($questions as $q) {
                    $ansVal = $answers[(string) $q['id']] ?? null;
                    if ($ansVal !== null && (int) $ansVal === (int) $q['correctOptionIndex']) {
                        $correct++;
                    }
                }
                $total = count($questions);
                $scorePct = $total > 0 ? (int) floor(($correct * 100) / $total) : 0;
                $passed = $total > 0 && $scorePct >= (int) (($quiz['pass_threshold'] ?? 0) ?: 60);
                $completedAt = $now; // client clocks are never trusted
                $pdo->prepare(
                    'INSERT INTO quiz_attempts (id, quiz_id, quiz_title, user_id, user_national_code, score_percentage, correct_count, total_count, passed, platform, completed_at_utc, version, is_deleted, updated_at_utc)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?)'
                )->execute([
                    $uuid,
                    $quiz ? (string) $quiz['id'] : $examId,
                    $quiz ? (string) $quiz['title'] : (string) ($payload['examTitle'] ?? ''),
                    $user['id'],
                    $user['national_code'],
                    $scorePct,
                    $correct,
                    $total,
                    $passed ? 1 : 0,
                    (string) ($payload['platform'] ?? $platform),
                    $completedAt,
                    $now,
                ]);
                if ($questions) {
                    $insAns = $pdo->prepare(
                        'INSERT INTO answers (id, attempt_id, question_id, selected_option_index, is_correct) VALUES (?, ?, ?, ?, ?)'
                    );
                    foreach ($questions as $q) {
                        $sel = isset($answers[(string) $q['id']]) ? (int) $answers[(string) $q['id']] : -1;
                        if ($sel < 0 || $sel > 9) {
                            $sel = -1;
                        }
                        $insAns->execute([
                            generateUuid('ans'),
                            $uuid,
                            (string) $q['id'],
                            $sel,
                            ($sel === (int) $q['correctOptionIndex']) ? 1 : 0,
                        ]);
                    }
                }
                appendSyncLog($pdo, 'ATTEMPT', $uuid, 'INSERT', $user['id'], $platform, 1, $now);
            }
            $applied[] = ['entityType' => 'ATTEMPT', 'uuid' => $uuid, 'serverId' => $uuid, 'newVersion' => $existing ? (int) $existing['version'] : 1];
        }
    }

    $respBody = [
        'success' => empty($conflicts),
        'serverTimestamp' => $now,
        'serverVersion' => getServerVersion($pdo),
        'applied' => $applied,
        'conflicts' => $conflicts,
    ];
    $respJson = json_encode($respBody, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);

    if (!empty($conflicts) && empty($applied)) {
        sendJson($respBody, 409);
    }

    $pdo->prepare('INSERT IGNORE INTO idempotency_keys (request_id, user_id, response_json, created_at_utc) VALUES (?, ?, ?, ?)')
        ->execute([$requestId, $user['id'], $respJson, $now]);

    sendJson($respBody, !empty($conflicts) ? 409 : 200);
}
