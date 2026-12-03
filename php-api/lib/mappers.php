<?php
declare(strict_types=1);

function safeJsonArray(mixed $raw): array
{
    if (is_array($raw)) {
        return $raw;
    }
    if (!is_string($raw) || trim($raw) === '') {
        return [];
    }
    $decoded = json_decode($raw, true);
    return is_array($decoded) ? $decoded : [];
}

function appendSyncLog(PDO $pdo, string $entityType, string $entityUuid, string $op, string $actorUserId, string $platform, int $version, int $updatedAt): void
{
    $stmt = $pdo->prepare(
        'INSERT INTO sync_log (id, entity_type, entity_uuid, operation, actor_user_id, platform, version, updated_at_utc) VALUES (?, ?, ?, ?, ?, ?, ?, ?)'
    );
    $stmt->execute([generateUuid('slog'), $entityType, $entityUuid, $op, $actorUserId, $platform, $version, $updatedAt]);
}

function getServerVersion(PDO $pdo): int
{
    $val = $pdo->query('SELECT COUNT(*) + 1 FROM sync_log')->fetchColumn();
    return max(1, (int) $val);
}

function serializeUserDto(array $u): array
{
    return [
        'id' => $u['id'],
        'nationalCode' => $u['national_code'],
        'mobileNumber' => $u['mobile_number'],
        'fullName' => $u['full_name'],
        'birthPlace' => $u['birth_place'],
        'activityProvince' => $u['activity_province'],
        'role' => $u['role'],
        'licenseId' => $u['license_id'] ?: null,
        'bloodGroup' => $u['blood_group'],
        'emergencyContact' => $u['emergency_contact'],
        'specialNotes' => $u['special_notes'],
        'totalPoints' => (int) $u['total_points'],
        'unlockedBadgeIds' => safeJsonArray($u['unlocked_badges_json'] ?? '[]'),
        'completedLessonIds' => safeJsonArray($u['completed_lessons_json'] ?? '[]'),
        'version' => (int) $u['version'],
        'updatedAt' => (int) $u['updated_at_utc'],
    ];
}

function categoryRowToDto(array $r): array
{
    return [
        'id' => $r['id'],
        'uuid' => $r['uuid'] ?? $r['id'],
        'title' => $r['title'],
        'description' => $r['description'],
        'iconName' => $r['icon_name'],
        'priorityOrder' => (int) $r['priority_order'],
        'isEmergencyCritical' => (bool) $r['is_emergency_critical'],
        'version' => (int) $r['version'],
        'updatedAt' => (int) $r['updated_at_utc'],
        'isDeleted' => (bool) $r['is_deleted'],
    ];
}

function courseRowToDto(PDO $pdo, array $r): array
{
    $stmt = $pdo->prepare(
        'SELECT ls.title, ls.instruction FROM lesson_steps ls
         INNER JOIN lessons l ON l.id = ls.lesson_id
         WHERE l.course_id = ? AND l.is_deleted = 0
         ORDER BY l.sort_order ASC, ls.step_number ASC'
    );
    $stmt->execute([$r['id']]);
    $steps = [];
    foreach ($stmt->fetchAll() as $row) {
        $title = trim((string) ($row['title'] ?? ''));
        $inst = trim((string) ($row['instruction'] ?? ''));
        $steps[] = $title !== '' && $title !== $inst ? ($title . ': ' . $inst) : $inst;
    }

    return [
        'id' => $r['id'],
        'uuid' => $r['uuid'],
        'title' => $r['title'],
        'shortDesc' => $r['short_desc'],
        'category' => $r['category_title'],
        'iconName' => $r['icon_name'],
        'points' => (int) $r['points'],
        'overview' => $r['overview'],
        'steps' => $steps,
        'dos' => safeJsonArray($r['dos_json'] ?? '[]'),
        'donts' => safeJsonArray($r['donts_json'] ?? '[]'),
        'emergencyTips' => safeJsonArray($r['emergency_tips_json'] ?? '[]'),
        'imageUrl' => $r['image_url'] ?: null,
        'videoUrl' => $r['video_url'] ?: null,
        'version' => (int) $r['version'],
        'updatedAt' => (int) $r['updated_at_utc'],
        'isDeleted' => (bool) $r['is_deleted'],
    ];
}

function saveCourseSteps(PDO $pdo, string $courseId, string $courseTitle, array $steps, int $now): void
{
    $delLessons = $pdo->prepare('DELETE FROM lessons WHERE course_id = ?');
    $delLessons->execute([$courseId]);
    if (empty($steps)) {
        return;
    }
    $lessonId = 'les_' . $courseId;
    $insLesson = $pdo->prepare(
        'INSERT INTO lessons (id, course_id, title, summary, sort_order, version, is_deleted, created_at_utc, updated_at_utc) VALUES (?, ?, ?, ?, 1, 1, 0, ?, ?)'
    );
    $insLesson->execute([$lessonId, $courseId, $courseTitle, '', $now, $now]);

    $insStep = $pdo->prepare(
        'INSERT INTO lesson_steps (id, lesson_id, step_number, title, instruction, caution) VALUES (?, ?, ?, ?, ?, ?)'
    );
    foreach (array_values($steps) as $idx => $stepText) {
        $num = $idx + 1;
        $insStep->execute([$lessonId . '_s' . $num, $lessonId, $num, 'گام ' . $num, (string) $stepText, '']);
    }
}

function scenarioRowToDto(PDO $pdo, array $r): array
{
    $stmt = $pdo->prepare('SELECT instruction FROM scenario_steps WHERE scenario_id = ? ORDER BY step_order ASC');
    $stmt->execute([$r['id']]);
    $steps = array_map(static fn($x) => (string) $x['instruction'], $stmt->fetchAll());

    return [
        'id' => $r['id'],
        'uuid' => $r['uuid'],
        'title' => $r['title'],
        'subtitle' => $r['subtitle'],
        'targetGroup' => $r['target_group'],
        'iconName' => $r['icon_name'],
        'severity' => $r['severity'],
        'priorityAction' => $r['priority_action'],
        'overview' => $r['overview'],
        'steps' => $steps,
        'warningNotes' => safeJsonArray($r['warning_notes_json'] ?? '[]'),
        'callNumber' => $r['call_number'],
        'category' => $r['category_title'],
        'version' => (int) $r['version'],
        'updatedAt' => (int) $r['updated_at_utc'],
        'isDeleted' => (bool) $r['is_deleted'],
    ];
}

function saveScenarioSteps(PDO $pdo, string $scenarioId, array $steps): void
{
    $pdo->prepare('DELETE FROM scenario_steps WHERE scenario_id = ?')->execute([$scenarioId]);
    $ins = $pdo->prepare(
        'INSERT INTO scenario_steps (id, scenario_id, step_order, instruction, is_critical) VALUES (?, ?, ?, ?, ?)'
    );
    foreach (array_values($steps) as $idx => $text) {
        $num = $idx + 1;
        $ins->execute([$scenarioId . '_s' . $num, $scenarioId, $num, (string) $text, $num === 1 ? 1 : 0]);
    }
}

function quizRowToDto(PDO $pdo, array $r): array
{
    $qStmt = $pdo->prepare('SELECT * FROM questions WHERE quiz_id = ? ORDER BY question_order ASC');
    $qStmt->execute([$r['id']]);
    $oStmt = $pdo->prepare('SELECT option_text FROM options WHERE question_id = ? ORDER BY option_index ASC');

    $questions = [];
    foreach ($qStmt->fetchAll() as $q) {
        $oStmt->execute([$q['id']]);
        $opts = array_map(static fn($o) => (string) $o['option_text'], $oStmt->fetchAll());
        $questions[] = [
            'id' => (int) $q['question_order'],
            'questionText' => $q['question_text'],
            'options' => $opts,
            'correctOptionIndex' => (int) $q['correct_option_index'],
            'explanation' => $q['explanation'],
        ];
    }

    return [
        'id' => $r['id'],
        'uuid' => $r['uuid'],
        'instructorId' => $r['instructor_id'],
        'instructorName' => $r['instructor_name'],
        'instructorProvince' => $r['instructor_province'],
        'scope' => $r['scope'],
        'title' => $r['title'],
        'description' => $r['description'],
        'category' => $r['category'],
        'timeLimitMinutes' => (int) $r['time_limit_minutes'],
        'passThreshold' => (int) $r['pass_threshold'],
        'questions' => $questions,
        'isActive' => (bool) $r['is_active'],
        'isPremium' => (bool) $r['is_premium'],
        'priceRials' => (int) $r['price_rials'],
        'version' => (int) $r['version'],
        'updatedAt' => (int) $r['updated_at_utc'],
        'isDeleted' => (bool) $r['is_deleted'],
    ];
}

function saveQuizQuestions(PDO $pdo, string $quizId, array $questions): void
{
    $pdo->prepare('DELETE FROM questions WHERE quiz_id = ?')->execute([$quizId]);
    $insQ = $pdo->prepare(
        'INSERT INTO questions (id, quiz_id, question_order, question_text, correct_option_index, explanation) VALUES (?, ?, ?, ?, ?, ?)'
    );
    $insO = $pdo->prepare(
        'INSERT INTO options (id, question_id, option_index, option_text) VALUES (?, ?, ?, ?)'
    );
    foreach (array_values($questions) as $idx => $q) {
        if (!is_array($q)) {
            continue;
        }
        $order = (int) ($q['id'] ?? ($idx + 1));
        $qId = $quizId . '_q' . ($idx + 1);
        $insQ->execute([
            $qId,
            $quizId,
            $order,
            (string) ($q['questionText'] ?? ''),
            (int) ($q['correctOptionIndex'] ?? 0),
            (string) ($q['explanation'] ?? ''),
        ]);
        $options = is_array($q['options'] ?? null) ? $q['options'] : [];
        foreach (array_values($options) as $oIdx => $oText) {
            $insO->execute([$qId . '_o' . $oIdx, $qId, $oIdx, (string) $oText]);
        }
    }
}

function resourceRowToDto(array $r): array
{
    return [
        'id' => $r['id'],
        'uuid' => $r['uuid'],
        'fileId' => $r['file_id'],
        'instructorNationalCode' => $r['instructor_national_code'],
        'instructorName' => $r['instructor_name'],
        'province' => $r['province'],
        'scope' => $r['scope'],
        'title' => $r['title'],
        'description' => $r['description'],
        'fileType' => $r['file_type'],
        'fileName' => $r['file_name'],
        'fileSize' => $r['file_size_label'],
        'fileUrl' => $r['file_url'] ?: ('/api/files/' . $r['file_id'] . '/download'),
        'uploadDate' => $r['upload_date'],
        'allowDownload' => (bool) $r['allow_download'],
        'mimeType' => $r['mime_type'],
        'checksumSha256' => $r['checksum_sha256'],
        'downloadCount' => (int) $r['download_count'],
        'version' => (int) $r['version'],
        'updatedAt' => (int) $r['updated_at_utc'],
        'isDeleted' => (bool) $r['is_deleted'],
    ];
}

function centreRowToDto(array $r): array
{
    return [
        'id' => $r['id'],
        'uuid' => $r['uuid'],
        'province' => $r['province'],
        'city' => $r['city'],
        'title' => $r['title'],
        'address' => $r['address'],
        'phone' => $r['phone'],
        'is24h' => (bool) $r['is_24h'],
        'latitude' => (float) $r['latitude'],
        'longitude' => (float) $r['longitude'],
        'emergencyType' => $r['emergency_type'],
        'addedByInstructorCode' => $r['added_by_instructor_code'],
        'version' => (int) $r['version'],
        'updatedAt' => (int) $r['updated_at_utc'],
        'isDeleted' => (bool) $r['is_deleted'],
    ];
}

function smsRowToDto(array $r): array
{
    return [
        'id' => $r['id'],
        'uuid' => $r['uuid'],
        'title' => $r['title'],
        'category' => $r['category'],
        'severity' => $r['severity'],
        'messageBody' => $r['message_body'],
        'victimStatusHint' => $r['victim_status_hint'],
        'targetNumber' => $r['target_number'],
        'isCustom' => (bool) $r['is_custom'],
        'usageCount' => (int) $r['usage_count'],
        'version' => (int) $r['version'],
        'updatedAt' => (int) $r['updated_at_utc'],
        'isDeleted' => (bool) $r['is_deleted'],
    ];
}

function attemptRowToDto(PDO $pdo, array $r): array
{
    $stmt = $pdo->prepare('SELECT question_id, selected_option_index FROM answers WHERE attempt_id = ?');
    $stmt->execute([$r['id']]);
    $ansMap = [];
    foreach ($stmt->fetchAll() as $a) {
        $ansMap[(string) $a['question_id']] = (int) $a['selected_option_index'];
    }
    return [
        'id' => $r['id'],
        'examId' => $r['quiz_id'],
        'examTitle' => $r['quiz_title'],
        'userNationalCode' => $r['user_national_code'],
        'scorePercentage' => (int) $r['score_percentage'],
        'correctCount' => (int) $r['correct_count'],
        'totalCount' => (int) $r['total_count'],
        'passed' => (bool) $r['passed'],
        'answersJson' => empty($ansMap) ? '{}' : json_encode($ansMap, JSON_UNESCAPED_UNICODE),
        'platform' => $r['platform'],
        'completedAt' => (int) $r['completed_at_utc'],
        'version' => (int) $r['version'],
        'updatedAt' => (int) $r['updated_at_utc'],
        'isDeleted' => (bool) $r['is_deleted'],
    ];
}
