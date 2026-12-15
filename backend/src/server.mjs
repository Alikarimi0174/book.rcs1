import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';
import {
  createDatabase,
  appendSyncLog,
  getServerVersion,
  serializeUserDto,
  safeParseArray,
  generateUuid
} from './db.mjs';
import {
  normalizeDigits,
  isValidIranianNationalCode,
  isValidIranianMobile,
  hashPassword,
  verifyPassword,
  sha256Hex,
  signJwt,
  verifyJwt,
  signFileDownloadToken,
  verifyFileDownloadToken
} from './auth.mjs';
import { buildOpenApiSpec } from './openapi.mjs';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const ALLOWED_ORIGINS = new Set([
  'https://app.mt-dev.ir',
  'https://mt-dev.ir',
  'https://www.mt-dev.ir',
  'http://localhost:3000',
  'http://127.0.0.1:3000',
  'http://localhost:5173',
  'http://127.0.0.1:5173'
]);

const STATIC_MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.mjs': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.webmanifest': 'application/manifest+json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.pdf': 'application/pdf'
};

function sanitizeFilename(name = 'file.bin') {
  return String(name).replace(/[^a-zA-Z0-9._\-\u0600-\u06FF]/g, '_').slice(0, 96) || 'file.bin';
}

function formatByteSize(bytes) {
  if (!bytes || bytes <= 0) return 'کمتر از ۱ کیلوبایت';
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

async function readBodyBuffer(req, maxBytes = 25 * 1024 * 1024) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on('data', (chunk) => {
      total += chunk.length;
      if (total > maxBytes) {
        reject(new Error('PAYLOAD_TOO_LARGE'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => resolve(Buffer.concat(chunks)));
    req.on('error', reject);
  });
}

async function readJsonBody(req) {
  const buf = await readBodyBuffer(req, 4 * 1024 * 1024);
  if (!buf.length) return {};
  try {
    return JSON.parse(buf.toString('utf8'));
  } catch {
    throw new Error('INVALID_JSON');
  }
}

function parseMultipartFormData(bodyBuffer, contentTypeHeader) {
  const match = /boundary=([^;\s]+)/i.exec(contentTypeHeader || '');
  if (!match) return { fields: {}, files: [] };
  const boundary = match[1].replace(/^"|"$/g, '');
  const raw = bodyBuffer.toString('latin1');
  const delimiter = `--${boundary}`;
  const segments = raw.split(delimiter).slice(1, -1);
  const fields = {};
  const files = [];

  for (const segment of segments) {
    const trimmed = segment.startsWith('\r\n') ? segment.slice(2) : segment;
    const headerEnd = trimmed.indexOf('\r\n\r\n');
    if (headerEnd < 0) continue;
    const headerStr = trimmed.slice(0, headerEnd);
    let bodyPart = trimmed.slice(headerEnd + 4);
    if (bodyPart.endsWith('\r\n')) {
      bodyPart = bodyPart.slice(0, -2);
    }
    const nameMatch = /name="([^"]+)"/i.exec(headerStr);
    if (!nameMatch) continue;
    const fieldName = nameMatch[1];
    const filenameMatch = /filename="([^"]*)"/i.exec(headerStr);
    const ctMatch = /Content-Type:\s*([^\r\n]+)/i.exec(headerStr);
    const mimeType = ctMatch ? ctMatch[1].trim() : 'application/octet-stream';
    const contentBuffer = Buffer.from(bodyPart, 'latin1');

    if (filenameMatch && filenameMatch[1]) {
      files.push({
        fieldName,
        fileName: filenameMatch[1],
        mimeType,
        buffer: contentBuffer
      });
    } else {
      fields[fieldName] = contentBuffer.toString('utf8');
    }
  }
  return { fields, files };
}

function applySecurityAndCorsHeaders(req, res) {
  const origin = req.headers.origin;
  if (origin && (ALLOWED_ORIGINS.has(origin) || origin.startsWith('http://localhost:') || origin.startsWith('http://127.0.0.1:'))) {
    res.setHeader('Access-Control-Allow-Origin', origin);
    res.setHeader('Vary', 'Origin');
    res.setHeader('Access-Control-Allow-Credentials', 'true');
  }
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, PUT, DELETE, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Authorization, X-Request-Id');
  res.setHeader('X-Content-Type-Options', 'nosniff');
  res.setHeader('X-Frame-Options', 'DENY');
}

function sendJson(res, status, data) {
  const payload = JSON.stringify(data);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(payload)
  });
  res.end(payload);
}

function sendError(res, status, message, extra = {}) {
  sendJson(res, status, { success: false, message, ...extra });
}

export function createAppServer({
  dbPath = process.env.DB_PATH || path.resolve(__dirname, '../data/Helal_Ahmar.sqlite'),
  storageDir = process.env.STORAGE_DIR || path.resolve(__dirname, '../storage/resources'),
  webAppDir = process.env.WEB_APP_DIR || path.resolve(__dirname, '../../web-app')
} = {}) {
  const resolvedStorageDir = path.resolve(storageDir);
  if (!fs.existsSync(resolvedStorageDir)) {
    fs.mkdirSync(resolvedStorageDir, { recursive: true });
  }
  const db = createDatabase(dbPath);

  function extractBearerUser(req) {
    const auth = req.headers.authorization || '';
    if (!auth.startsWith('Bearer ')) return null;
    const token = auth.slice(7).trim();
    const claims = verifyJwt(token);
    if (!claims || claims.type !== 'access') return null;
    const user = db.prepare(`SELECT * FROM users WHERE id = ? AND is_deleted = 0`).get(claims.sub);
    return user || null;
  }

  function issueSessionTokens(userRow) {
    const accessToken = signJwt(
      {
        sub: userRow.id,
        nationalCode: userRow.national_code,
        role: userRow.role,
        type: 'access'
      },
      3600
    );
    const refreshRaw = crypto.randomBytes(32).toString('hex');
    const refreshHash = sha256Hex(refreshRaw);
    const now = Date.now();
    db.prepare(
      `INSERT INTO refresh_tokens (token_hash, user_id, expires_at, revoked, created_at) VALUES (?, ?, ?, 0, ?)`
    ).run(refreshHash, userRow.id, now + 30 * 24 * 3600 * 1000, now);
    return { accessToken, refreshToken: refreshRaw };
  }

  function courseRowToDto(r) {
    return {
      id: r.id,
      uuid: r.uuid,
      title: r.title,
      shortDesc: r.short_desc,
      category: r.category,
      iconName: r.icon_name,
      points: Number(r.points),
      overview: r.overview,
      steps: safeParseArray(r.steps_json),
      dos: safeParseArray(r.dos_json),
      donts: safeParseArray(r.donts_json),
      emergencyTips: safeParseArray(r.emergency_tips_json),
      imageUrl: r.image_url || null,
      videoUrl: r.video_url || null,
      version: Number(r.version),
      updatedAt: Number(r.updated_at),
      isDeleted: Boolean(r.is_deleted)
    };
  }

  function scenarioRowToDto(r) {
    return {
      id: r.id,
      uuid: r.uuid,
      title: r.title,
      subtitle: r.subtitle,
      targetGroup: r.target_group,
      iconName: r.icon_name,
      severity: r.severity,
      priorityAction: r.priority_action,
      overview: r.overview,
      steps: safeParseArray(r.steps_json),
      warningNotes: safeParseArray(r.warning_notes_json),
      callNumber: r.call_number,
      category: r.category,
      version: Number(r.version),
      updatedAt: Number(r.updated_at),
      isDeleted: Boolean(r.is_deleted)
    };
  }

  function quizRowToDto(r) {
    return {
      id: r.id,
      uuid: r.uuid,
      instructorId: r.instructor_id,
      instructorName: r.instructor_name,
      instructorProvince: r.instructor_province,
      scope: r.scope,
      title: r.title,
      description: r.description,
      category: r.category,
      timeLimitMinutes: Number(r.time_limit_minutes),
      passThreshold: Number(r.pass_threshold),
      questions: safeParseArray(r.questions_json),
      isActive: Boolean(r.is_active),
      isPremium: Boolean(r.is_premium),
      priceRials: Number(r.price_rials),
      version: Number(r.version),
      updatedAt: Number(r.updated_at),
      isDeleted: Boolean(r.is_deleted)
    };
  }

  function resourceRowToDto(r) {
    return {
      id: r.id,
      uuid: r.uuid,
      fileId: r.file_id,
      instructorNationalCode: r.instructor_national_code,
      instructorName: r.instructor_name,
      province: r.province,
      scope: r.scope,
      title: r.title,
      description: r.description,
      fileType: r.file_type,
      fileName: r.file_name,
      fileSize: r.file_size,
      fileUrl: r.file_url || `/api/files/${r.file_id}/download`,
      uploadDate: r.upload_date,
      allowDownload: Boolean(r.allow_download),
      mimeType: r.mime_type,
      checksumSha256: r.checksum_sha256,
      downloadCount: Number(r.download_count),
      version: Number(r.version),
      updatedAt: Number(r.updated_at),
      isDeleted: Boolean(r.is_deleted)
    };
  }

  function centreRowToDto(r) {
    return {
      id: r.id,
      uuid: r.uuid,
      province: r.province,
      city: r.city,
      title: r.title,
      address: r.address,
      phone: r.phone,
      is24h: Boolean(r.is_24h),
      latitude: Number(r.latitude),
      longitude: Number(r.longitude),
      emergencyType: r.emergency_type,
      addedByInstructorCode: r.added_by_instructor_code,
      version: Number(r.version),
      updatedAt: Number(r.updated_at),
      isDeleted: Boolean(r.is_deleted)
    };
  }

  function smsRowToDto(r) {
    return {
      id: r.id,
      uuid: r.uuid,
      title: r.title,
      category: r.category,
      severity: r.severity,
      messageBody: r.message_body,
      victimStatusHint: r.victim_status_hint,
      targetNumber: r.target_number,
      isCustom: Boolean(r.is_custom),
      usageCount: Number(r.usage_count),
      version: Number(r.version),
      updatedAt: Number(r.updated_at),
      isDeleted: Boolean(r.is_deleted)
    };
  }

  function attemptRowToDto(r) {
    return {
      id: r.id,
      examId: r.exam_id,
      examTitle: r.exam_title,
      userNationalCode: r.user_national_code,
      scorePercentage: Number(r.score_percentage),
      correctCount: Number(r.correct_count),
      totalCount: Number(r.total_count),
      passed: Boolean(r.passed),
      answersJson: r.answers_json,
      platform: r.platform,
      completedAt: Number(r.completed_at),
      version: Number(r.version),
      updatedAt: Number(r.updated_at),
      isDeleted: Boolean(r.is_deleted)
    };
  }

  function isInstructorOrAdmin(user) {
    return user && (user.role === 'INSTRUCTOR' || user.role === 'ADMIN');
  }

  const server = http.createServer(async (req, res) => {
    applySecurityAndCorsHeaders(req, res);

    if (req.method === 'OPTIONS') {
      res.writeHead(204);
      res.end();
      return;
    }

    const urlObj = new URL(req.url, `http://${req.headers.host || 'localhost'}`);
    const pathname = urlObj.pathname;

    try {
      // Static web-app serving when not calling /api/*
      if (!pathname.startsWith('/api')) {
        const cleanReqPath = pathname === '/' ? 'index.html' : pathname.replace(/^\/+/, '');
        const resolvedRoot = path.resolve(webAppDir);
        const resolvedFile = path.resolve(resolvedRoot, cleanReqPath);
        if (resolvedFile.startsWith(resolvedRoot + path.sep) && fs.existsSync(resolvedFile) && fs.statSync(resolvedFile).isFile()) {
          const ext = path.extname(resolvedFile).toLowerCase();
          res.writeHead(200, { 'Content-Type': STATIC_MIME_TYPES[ext] || 'application/octet-stream' });
          fs.createReadStream(resolvedFile).pipe(res);
          return;
        }
        const indexHtml = path.resolve(resolvedRoot, 'index.html');
        if (fs.existsSync(indexHtml)) {
          res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
          fs.createReadStream(indexHtml).pipe(res);
          return;
        }
        return sendJson(res, 200, { status: 'ok', service: 'mt-dev.ir api' });
      }

      // OpenAPI & Health
      if (req.method === 'GET' && pathname === '/api/health') {
        return sendJson(res, 200, {
          status: 'OK',
          host: 'mt-dev.ir',
          webAppUrl: 'https://app.mt-dev.ir',
          serverTime: Date.now(),
          version: '2.0.0'
        });
      }

      if (req.method === 'GET' && pathname === '/api/openapi.json') {
        return sendJson(res, 200, buildOpenApiSpec());
      }

      if (req.method === 'GET' && pathname === '/api/docs') {
        const html = `<!DOCTYPE html><html lang="en"><head><meta charset="utf-8"><title>mt-dev.ir API Docs</title></head><body style="font-family:sans-serif;padding:24px"><h1>Helal Ahmar Unified API (mt-dev.ir)</h1><p>OpenAPI Specification: <a href="/api/openapi.json">/api/openapi.json</a></p></body></html>`;
        res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
        res.end(html);
        return;
      }

      // Auth Endpoints
      if (req.method === 'POST' && pathname === '/api/auth/check-duplicate') {
        const body = await readJsonBody(req);
        const cleanNat = normalizeDigits(body.nationalCode);
        const cleanMob = normalizeDigits(body.mobileNumber);
        const natExists = Boolean(db.prepare(`SELECT 1 FROM users WHERE national_code = ? AND is_deleted = 0`).get(cleanNat));
        const mobExists = Boolean(db.prepare(`SELECT 1 FROM users WHERE mobile_number = ? AND is_deleted = 0`).get(cleanMob));
        return sendJson(res, 200, {
          isNationalCodeDuplicate: natExists,
          isMobileDuplicate: mobExists,
          message: natExists || mobExists ? 'کد ملی یا شماره همراه قبلاً ثبت شده است.' : 'قابل ثبت‌نام'
        });
      }

      if (req.method === 'POST' && pathname === '/api/auth/register') {
        const body = await readJsonBody(req);
        const cleanNat = normalizeDigits(body.nationalCode);
        const cleanMob = normalizeDigits(body.mobileNumber);
        const fullName = String(body.fullName || '').trim();
        const role = body.role === 'INSTRUCTOR' ? 'INSTRUCTOR' : 'STUDENT';

        if (!isValidIranianNationalCode(cleanNat)) {
          return sendError(res, 400, 'کد ملی ۱۰ رقمی معتبر نیست.');
        }
        if (!isValidIranianMobile(cleanMob)) {
          return sendError(res, 400, 'شماره موبایل معتبر نیست (باید ۱۱ رقم و با ۰۹ شروع شود).');
        }
        if (!fullName) {
          return sendError(res, 400, 'نام و نام خانوادگی الزامی است.');
        }
        if (role === 'INSTRUCTOR' && String(body.licenseId || '').trim().length < 4) {
          return sendError(res, 400, 'شناسه مدرسی مربی باید حداقل ۴ کاراکتر باشد.');
        }

        const existingByNat = db.prepare(`SELECT * FROM users WHERE national_code = ?`).get(cleanNat);
        const existingByMob = db.prepare(`SELECT * FROM users WHERE mobile_number = ?`).get(cleanMob);

        // Allow role upgrade if the same identity calls register
        if (existingByNat && existingByNat.mobile_number === cleanMob) {
          if (existingByNat.password_hash) {
            const supplied = String(body.password || '');
            if (!supplied || !verifyPassword(supplied, existingByNat.password_hash)) {
              return sendError(res, 401, 'برای بروزرسانی این حساب رمز عبور صحیح لازم است.');
            }
          }
          const assignedRole = String(existingByNat.role);
          const assignedLicense = ['INSTRUCTOR', 'ADMIN'].includes(assignedRole)
            ? String(body.licenseId || existingByNat.license_id || '')
            : String(existingByNat.license_id || '');
          const now = Date.now();
          const newVer = Number(existingByNat.version) + 1;
          db.prepare(
            `UPDATE users SET full_name = ?, birth_place = ?, activity_province = ?, role = ?, license_id = ?, version = ?, updated_at = ? WHERE id = ?`
          ).run(
            fullName,
            String(body.birthPlace || existingByNat.birth_place),
            String(body.activityProvince || existingByNat.activity_province),
            assignedRole,
            assignedLicense,
            String(body.licenseId || existingByNat.license_id || ''),
            newVer,
            now,
            existingByNat.id
          );
          const updated = db.prepare(`SELECT * FROM users WHERE id = ?`).get(existingByNat.id);
          const { accessToken, refreshToken } = issueSessionTokens(updated);
          return sendJson(res, 200, {
            success: true,
            token: accessToken,
            refreshToken,
            message: 'حساب کاربری بروزرسانی شد.',
            user: serializeUserDto(updated)
          });
        }

        if (existingByNat || existingByMob) {
          return sendError(res, 409, 'کد ملی یا شماره همراه قبلاً در سامانه ثبت شده است.');
        }

        const now = Date.now();
        const userId = generateUuid('usr');
        const pwHash = body.password ? hashPassword(body.password) : null;
        db.prepare(`
          INSERT INTO users
          (id, national_code, mobile_number, password_hash, full_name, birth_place, activity_province, role, license_id, total_points, unlocked_badges_json, completed_lessons_json, version, is_deleted, created_at, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 30, '["first_step"]', '[]', 1, 0, ?, ?)
        `).run(
          userId,
          cleanNat,
          cleanMob,
          pwHash,
          fullName,
          String(body.birthPlace || 'تهران'),
          String(body.activityProvince || 'تهران'),
          role,
          String(body.licenseId || ''),
          now,
          now
        );

        const created = db.prepare(`SELECT * FROM users WHERE id = ?`).get(userId);
        const { accessToken, refreshToken } = issueSessionTokens(created);
        return sendJson(res, 201, {
          success: true,
          token: accessToken,
          refreshToken,
          message: 'ثبت‌نام با موفقیت در mt-dev.ir انجام شد.',
          user: serializeUserDto(created)
        });
      }

      if (req.method === 'POST' && pathname === '/api/auth/login') {
        const body = await readJsonBody(req);
        const cleanNat = normalizeDigits(body.nationalCode);
        const cleanMob = normalizeDigits(body.mobileNumber);
        const requestedRole = body.role;

        const user = db.prepare(`SELECT * FROM users WHERE national_code = ? AND mobile_number = ? AND is_deleted = 0`).get(cleanNat, cleanMob);
        if (!user) {
          return sendError(res, 401, 'کاربری با این کد ملی و شماره موبایل یافت نشد.');
        }
        if (requestedRole && user.role !== requestedRole && user.role !== 'ADMIN') {
          return sendError(res, 403, 'نقش کاربری انتخاب‌شده با حساب ثبت‌شده مطابقت ندارد.');
        }
        if (user.password_hash) {
          const supplied = String(body.password || '');
          if (!supplied || !verifyPassword(supplied, user.password_hash)) {
            return sendError(res, 401, 'رمز عبور نادرست است.');
          }
        }

        const { accessToken, refreshToken } = issueSessionTokens(user);
        return sendJson(res, 200, {
          success: true,
          token: accessToken,
          refreshToken,
          message: 'ورود موفق',
          user: serializeUserDto(user)
        });
      }

      if (req.method === 'POST' && pathname === '/api/auth/refresh') {
        const body = await readJsonBody(req);
        const rawRefresh = String(body.refreshToken || '');
        const hash = sha256Hex(rawRefresh);
        const tokenRow = db.prepare(`SELECT * FROM refresh_tokens WHERE token_hash = ? AND revoked = 0`).get(hash);
        if (!tokenRow || Number(tokenRow.expires_at) < Date.now()) {
          return sendError(res, 401, 'نشست نامعتبر یا منقضی شده است.');
        }
        const user = db.prepare(`SELECT * FROM users WHERE id = ? AND is_deleted = 0`).get(tokenRow.user_id);
        if (!user) {
          return sendError(res, 401, 'کاربر یافت نشد.');
        }
        db.prepare(`UPDATE refresh_tokens SET revoked = 1 WHERE token_hash = ?`).run(hash);
        const { accessToken, refreshToken } = issueSessionTokens(user);
        return sendJson(res, 200, {
          success: true,
          token: accessToken,
          refreshToken,
          message: 'توکن با موفقیت تمدید شد.',
          user: serializeUserDto(user)
        });
      }

      if (req.method === 'GET' && pathname === '/api/auth/me') {
        const user = extractBearerUser(req);
        if (!user) return sendError(res, 401, 'احراز هویت الزامی است.');
        return sendJson(res, 200, serializeUserDto(user));
      }

      if (req.method === 'PUT' && pathname === '/api/auth/profile') {
        const user = extractBearerUser(req);
        if (!user) return sendError(res, 401, 'احراز هویت الزامی است.');
        const body = await readJsonBody(req);
        const now = Date.now();
        const nextVer = Number(user.version) + 1;
        db.prepare(`
          UPDATE users SET
            full_name = ?,
            birth_place = ?,
            activity_province = ?,
            blood_group = ?,
            emergency_contact = ?,
            special_notes = ?,
            license_id = ?,
            version = ?,
            updated_at = ?
          WHERE id = ?
        `).run(
          String(body.fullName || user.full_name).trim(),
          String(body.birthPlace || user.birth_place).trim(),
          String(body.activityProvince || user.activity_province).trim(),
          String(body.bloodGroup || user.blood_group).trim(),
          String(body.emergencyContact ?? user.emergency_contact).trim(),
          String(body.specialNotes ?? user.special_notes).trim(),
          String(body.licenseId ?? user.license_id ?? '').trim(),
          nextVer,
          now,
          user.id
        );
        const updated = db.prepare(`SELECT * FROM users WHERE id = ?`).get(user.id);
        return sendJson(res, 200, serializeUserDto(updated));
      }

      // Read Content Endpoints
      if (req.method === 'GET' && pathname === '/api/categories') {
        const rows = db.prepare(`SELECT * FROM categories WHERE is_deleted = 0 ORDER BY priority_order ASC`).all();
        return sendJson(
          res,
          200,
          rows.map((r) => ({
            id: r.id,
            title: r.title,
            description: r.description,
            iconName: r.icon_name,
            priorityOrder: Number(r.priority_order),
            isEmergencyCritical: Boolean(r.is_emergency_critical),
            version: Number(r.version),
            updatedAt: Number(r.updated_at),
            isDeleted: Boolean(r.is_deleted)
          }))
        );
      }

      if (req.method === 'GET' && (pathname === '/api/courses' || pathname === '/api/topics')) {
        const rows = db.prepare(`SELECT * FROM courses WHERE is_deleted = 0 ORDER BY updated_at DESC`).all();
        return sendJson(res, 200, rows.map(courseRowToDto));
      }

      if (req.method === 'GET' && pathname.startsWith('/api/courses/')) {
        const id = decodeURIComponent(pathname.slice('/api/courses/'.length));
        const row = db.prepare(`SELECT * FROM courses WHERE id = ? AND is_deleted = 0`).get(id);
        if (!row) return sendError(res, 404, 'دوره یافت نشد.');
        return sendJson(res, 200, courseRowToDto(row));
      }

      if (req.method === 'GET' && (pathname === '/api/scenarios' || pathname === '/api/emergencies')) {
        const rows = db.prepare(`SELECT * FROM scenarios WHERE is_deleted = 0 ORDER BY updated_at DESC`).all();
        return sendJson(res, 200, rows.map(scenarioRowToDto));
      }

      if (req.method === 'GET' && pathname.startsWith('/api/scenarios/')) {
        const id = decodeURIComponent(pathname.slice('/api/scenarios/'.length));
        const row = db.prepare(`SELECT * FROM scenarios WHERE id = ? AND is_deleted = 0`).get(id);
        if (!row) return sendError(res, 404, 'سناریو یافت نشد.');
        return sendJson(res, 200, scenarioRowToDto(row));
      }

      if (req.method === 'GET' && pathname === '/api/centres') {
        const rows = db.prepare(`SELECT * FROM red_crescent_centres WHERE is_deleted = 0 ORDER BY created_at DESC`).all();
        return sendJson(res, 200, rows.map(centreRowToDto));
      }

      if (req.method === 'POST' && pathname === '/api/centres') {
        const user = extractBearerUser(req);
        if (!isInstructorOrAdmin(user)) return sendError(res, 403, 'دسترسی فقط برای مربیان یا مدیر سامانه مجاز است.');
        const body = await readJsonBody(req);
        const now = Date.now();
        const id = body.id || generateUuid('ctr');
        db.prepare(`
          INSERT INTO red_crescent_centres
          (id, uuid, province, city, title, address, phone, is_24h, latitude, longitude, emergency_type, added_by_instructor_code, version, is_deleted, created_at, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?, ?)
        `).run(
          id,
          id,
          String(body.province || 'تهران'),
          String(body.city || 'تهران'),
          String(body.title || ''),
          String(body.address || ''),
          String(body.phone || ''),
          body.is24h === false ? 0 : 1,
          Number(body.latitude ?? 35.6892),
          Number(body.longitude ?? 51.3890),
          String(body.emergencyType || 'پایگاه امداد و نجات و شعبه هلال احمر'),
          user.national_code,
          now,
          now
        );
        appendSyncLog(db, { entityType: 'CENTRE', entityUuid: id, operation: 'INSERT', actorUserId: user.id, platform: 'WEB', version: 1, updatedAt: now });
        const row = db.prepare(`SELECT * FROM red_crescent_centres WHERE id = ?`).get(id);
        return sendJson(res, 201, centreRowToDto(row));
      }

      // Courses CRUD (Instructor / Admin)
      if (req.method === 'POST' && pathname === '/api/courses') {
        const user = extractBearerUser(req);
        if (!isInstructorOrAdmin(user)) return sendError(res, 403, 'دسترسی مربی یا مدیر الزامی است.');
        const body = await readJsonBody(req);
        const now = Date.now();
        const id = body.id || generateUuid('crs');
        const uuid = body.uuid || id;
        db.prepare(`
          INSERT INTO courses
          (id, uuid, title, short_desc, category, icon_name, points, overview, steps_json, dos_json, donts_json, emergency_tips_json, image_url, video_url, version, is_deleted, created_at, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?, ?)
        `).run(
          id,
          uuid,
          String(body.title || ''),
          String(body.shortDesc || ''),
          String(body.category || 'احیای قلبی و تنفسی'),
          String(body.iconName || 'med'),
          Number(body.points || 60),
          String(body.overview || ''),
          JSON.stringify(Array.isArray(body.steps) ? body.steps : []),
          JSON.stringify(Array.isArray(body.dos) ? body.dos : []),
          JSON.stringify(Array.isArray(body.donts) ? body.donts : []),
          JSON.stringify(Array.isArray(body.emergencyTips) ? body.emergencyTips : []),
          body.imageUrl || null,
          body.videoUrl || null,
          now,
          now
        );
        appendSyncLog(db, { entityType: 'COURSE', entityUuid: uuid, operation: 'INSERT', actorUserId: user.id, platform: 'WEB', version: 1, updatedAt: now });
        return sendJson(res, 201, courseRowToDto(db.prepare(`SELECT * FROM courses WHERE id = ?`).get(id)));
      }

      if (req.method === 'PUT' && pathname.startsWith('/api/courses/')) {
        const user = extractBearerUser(req);
        if (!isInstructorOrAdmin(user)) return sendError(res, 403, 'دسترسی مربی یا مدیر الزامی است.');
        const id = decodeURIComponent(pathname.slice('/api/courses/'.length));
        const existing = db.prepare(`SELECT * FROM courses WHERE id = ?`).get(id);
        if (!existing) return sendError(res, 404, 'دوره یافت نشد.');
        const body = await readJsonBody(req);
        const now = Date.now();
        const nextVer = Number(existing.version) + 1;
        db.prepare(`
          UPDATE courses SET
            title = ?, short_desc = ?, category = ?, icon_name = ?, points = ?, overview = ?,
            steps_json = ?, dos_json = ?, donts_json = ?, emergency_tips_json = ?,
            version = ?, updated_at = ?
          WHERE id = ?
        `).run(
          String(body.title ?? existing.title),
          String(body.shortDesc ?? existing.short_desc),
          String(body.category ?? existing.category),
          String(body.iconName ?? existing.icon_name),
          Number(body.points ?? existing.points),
          String(body.overview ?? existing.overview),
          body.steps ? JSON.stringify(body.steps) : existing.steps_json,
          body.dos ? JSON.stringify(body.dos) : existing.dos_json,
          body.donts ? JSON.stringify(body.donts) : existing.donts_json,
          body.emergencyTips ? JSON.stringify(body.emergencyTips) : existing.emergency_tips_json,
          nextVer,
          now,
          id
        );
        appendSyncLog(db, { entityType: 'COURSE', entityUuid: existing.uuid, operation: 'UPDATE', actorUserId: user.id, platform: 'WEB', version: nextVer, updatedAt: now });
        return sendJson(res, 200, courseRowToDto(db.prepare(`SELECT * FROM courses WHERE id = ?`).get(id)));
      }

      if (req.method === 'DELETE' && pathname.startsWith('/api/courses/')) {
        const user = extractBearerUser(req);
        if (!isInstructorOrAdmin(user)) return sendError(res, 403, 'دسترسی مربی یا مدیر الزامی است.');
        const id = decodeURIComponent(pathname.slice('/api/courses/'.length));
        const existing = db.prepare(`SELECT * FROM courses WHERE id = ?`).get(id);
        if (!existing) return sendError(res, 404, 'دوره یافت نشد.');
        const now = Date.now();
        const nextVer = Number(existing.version) + 1;
        db.prepare(`UPDATE courses SET is_deleted = 1, version = ?, updated_at = ? WHERE id = ?`).run(nextVer, now, id);
        appendSyncLog(db, { entityType: 'COURSE', entityUuid: existing.uuid, operation: 'DELETE', actorUserId: user.id, platform: 'WEB', version: nextVer, updatedAt: now });
        res.writeHead(204);
        res.end();
        return;
      }

      // Scenarios CRUD (Instructor / Admin)
      if (req.method === 'POST' && pathname === '/api/scenarios') {
        const user = extractBearerUser(req);
        if (!isInstructorOrAdmin(user)) return sendError(res, 403, 'دسترسی مربی یا مدیر الزامی است.');
        const body = await readJsonBody(req);
        const now = Date.now();
        const id = body.id || generateUuid('scn');
        const uuid = body.uuid || id;
        db.prepare(`
          INSERT INTO scenarios
          (id, uuid, title, subtitle, target_group, icon_name, severity, priority_action, overview, steps_json, warning_notes_json, call_number, category, version, is_deleted, created_at, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?, ?)
        `).run(
          id,
          uuid,
          String(body.title || ''),
          String(body.subtitle || ''),
          String(body.targetGroup || 'عموم'),
          String(body.iconName || id),
          String(body.severity || 'CRITICAL'),
          String(body.priorityAction || ''),
          String(body.overview || ''),
          JSON.stringify(Array.isArray(body.steps) ? body.steps : []),
          JSON.stringify(Array.isArray(body.warningNotes) ? body.warningNotes : []),
          String(body.callNumber || '112'),
          String(body.category || 'فوریت حیاتی'),
          now,
          now
        );
        appendSyncLog(db, { entityType: 'SCENARIO', entityUuid: uuid, operation: 'INSERT', actorUserId: user.id, platform: 'WEB', version: 1, updatedAt: now });
        return sendJson(res, 201, scenarioRowToDto(db.prepare(`SELECT * FROM scenarios WHERE id = ?`).get(id)));
      }

      if (req.method === 'PUT' && pathname.startsWith('/api/scenarios/')) {
        const user = extractBearerUser(req);
        if (!isInstructorOrAdmin(user)) return sendError(res, 403, 'دسترسی مربی یا مدیر الزامی است.');
        const id = decodeURIComponent(pathname.slice('/api/scenarios/'.length));
        const existing = db.prepare(`SELECT * FROM scenarios WHERE id = ?`).get(id);
        if (!existing) return sendError(res, 404, 'سناریو یافت نشد.');
        const body = await readJsonBody(req);
        const now = Date.now();
        const nextVer = Number(existing.version) + 1;
        db.prepare(`
          UPDATE scenarios SET
            title = ?, subtitle = ?, target_group = ?, severity = ?, priority_action = ?,
            overview = ?, steps_json = ?, warning_notes_json = ?, call_number = ?, category = ?,
            version = ?, updated_at = ?
          WHERE id = ?
        `).run(
          String(body.title ?? existing.title),
          String(body.subtitle ?? existing.subtitle),
          String(body.targetGroup ?? existing.target_group),
          String(body.severity ?? existing.severity),
          String(body.priorityAction ?? existing.priority_action),
          String(body.overview ?? existing.overview),
          body.steps ? JSON.stringify(body.steps) : existing.steps_json,
          body.warningNotes ? JSON.stringify(body.warningNotes) : existing.warning_notes_json,
          String(body.callNumber ?? existing.call_number),
          String(body.category ?? existing.category),
          nextVer,
          now,
          id
        );
        appendSyncLog(db, { entityType: 'SCENARIO', entityUuid: existing.uuid, operation: 'UPDATE', actorUserId: user.id, platform: 'WEB', version: nextVer, updatedAt: now });
        return sendJson(res, 200, scenarioRowToDto(db.prepare(`SELECT * FROM scenarios WHERE id = ?`).get(id)));
      }

      if (req.method === 'DELETE' && pathname.startsWith('/api/scenarios/')) {
        const user = extractBearerUser(req);
        if (!isInstructorOrAdmin(user)) return sendError(res, 403, 'دسترسی مربی یا مدیر الزامی است.');
        const id = decodeURIComponent(pathname.slice('/api/scenarios/'.length));
        const existing = db.prepare(`SELECT * FROM scenarios WHERE id = ?`).get(id);
        if (!existing) return sendError(res, 404, 'سناریو یافت نشد.');
        const now = Date.now();
        const nextVer = Number(existing.version) + 1;
        db.prepare(`UPDATE scenarios SET is_deleted = 1, version = ?, updated_at = ? WHERE id = ?`).run(nextVer, now, id);
        appendSyncLog(db, { entityType: 'SCENARIO', entityUuid: existing.uuid, operation: 'DELETE', actorUserId: user.id, platform: 'WEB', version: nextVer, updatedAt: now });
        res.writeHead(204);
        res.end();
        return;
      }

      // Resources Read & Multipart Upload
      if (req.method === 'GET' && pathname === '/api/resources') {
        const province = urlObj.searchParams.get('province');
        const rows = province
          ? db.prepare(`SELECT * FROM resources WHERE is_deleted = 0 AND (scope = 'NATIONWIDE' OR province = ?) ORDER BY updated_at DESC`).all(province)
          : db.prepare(`SELECT * FROM resources WHERE is_deleted = 0 ORDER BY updated_at DESC`).all();
        return sendJson(res, 200, rows.map(resourceRowToDto));
      }

      if (req.method === 'POST' && pathname === '/api/resources') {
        const user = extractBearerUser(req);
        if (!isInstructorOrAdmin(user)) return sendError(res, 403, 'فقط مربیان مجاز به بارگذاری فایل کلاسی هستند.');

        const ct = req.headers['content-type'] || '';
        let meta = {};
        let uploadedFile = null;

        if (ct.includes('multipart/form-data')) {
          const buf = await readBodyBuffer(req);
          const parsed = parseMultipartFormData(buf, ct);
          if (parsed.fields.metadata) {
            try {
              meta = JSON.parse(parsed.fields.metadata);
            } catch {
              meta = {};
            }
          } else {
            meta = { ...parsed.fields };
          }
          uploadedFile = parsed.files[0] || null;
        } else {
          meta = await readJsonBody(req);
          if (meta.fileBase64 && meta.fileName) {
            uploadedFile = {
              fileName: meta.fileName,
              mimeType: meta.mimeType || 'application/octet-stream',
              buffer: Buffer.from(meta.fileBase64, 'base64')
            };
          }
        }

        const now = Date.now();
        const id = meta.id || generateUuid('res');
        const fileId = meta.fileId || generateUuid('file');
        const safeFileName = sanitizeFilename(uploadedFile?.fileName || meta.fileName || `${id}.txt`);
        const fileBuffer = uploadedFile?.buffer || Buffer.from(String(meta.description || meta.title || 'Helal Ahmar Resource'), 'utf8');
        const checksum = sha256Hex(fileBuffer);
        const diskFileName = `${fileId}_${safeFileName}`;
        const diskPath = path.resolve(resolvedStorageDir, diskFileName);
        if (!diskPath.startsWith(resolvedStorageDir + path.sep)) {
          return sendError(res, 400, 'مسیر ذخیره فایل نامعتبر است.');
        }
        fs.writeFileSync(diskPath, fileBuffer);

        const mimeType = uploadedFile?.mimeType || meta.mimeType || 'application/octet-stream';
        const sizeBytes = fileBuffer.length;
        const sizeLabel = meta.fileSize || formatByteSize(sizeBytes);
        const uploadDate = new Date(now).toISOString().slice(0, 10).replace(/-/g, '/');

        db.prepare(`
          INSERT INTO resources
          (id, uuid, file_id, instructor_national_code, instructor_name, province, scope, title, description, file_type, file_name, mime_type, size_bytes, file_size, storage_path, file_url, checksum_sha256, allow_download, download_count, upload_date, version, is_deleted, created_at, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, 1, 0, ?, ?)
        `).run(
          id,
          id,
          fileId,
          user.national_code,
          String(meta.instructorName || user.full_name),
          String(meta.province || user.activity_province || 'تهران'),
          meta.scope === 'NATIONWIDE' ? 'NATIONWIDE' : 'PROVINCIAL',
          String(meta.title || safeFileName),
          String(meta.description || ''),
          String(meta.fileType || 'DOCUMENT'),
          safeFileName,
          mimeType,
          sizeBytes,
          sizeLabel,
          diskFileName,
          `/api/files/${fileId}/download`,
          checksum,
          meta.allowDownload === false ? 0 : 1,
          uploadDate,
          now,
          now
        );
        appendSyncLog(db, { entityType: 'RESOURCE', entityUuid: id, operation: 'INSERT', actorUserId: user.id, platform: 'WEB', version: 1, updatedAt: now });
        return sendJson(res, 201, resourceRowToDto(db.prepare(`SELECT * FROM resources WHERE id = ?`).get(id)));
      }

      // Quizzes & Exam Engine
      if (req.method === 'GET' && pathname === '/api/quizzes') {
        const rows = db.prepare(`SELECT * FROM quizzes WHERE is_deleted = 0 ORDER BY updated_at DESC`).all();
        return sendJson(res, 200, rows.map(quizRowToDto));
      }

      if (req.method === 'POST' && pathname === '/api/quizzes') {
        const user = extractBearerUser(req);
        if (!isInstructorOrAdmin(user)) return sendError(res, 403, 'دسترسی مربی یا مدیر الزامی است.');
        const body = await readJsonBody(req);
        const now = Date.now();
        const id = body.id || generateUuid('quiz');
        const uuid = body.uuid || id;
        db.prepare(`
          INSERT INTO quizzes
          (id, uuid, instructor_id, instructor_name, instructor_province, scope, title, description, category, time_limit_minutes, pass_threshold, questions_json, is_active, is_premium, price_rials, version, is_deleted, created_at, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?, ?)
        `).run(
          id,
          uuid,
          user.national_code,
          String(body.instructorName || user.full_name),
          String(body.instructorProvince || user.activity_province || 'تهران'),
          body.scope === 'PROVINCIAL' ? 'PROVINCIAL' : 'NATIONWIDE',
          String(body.title || ''),
          String(body.description || ''),
          String(body.category || 'تخصصی'),
          Number(body.timeLimitMinutes || 15),
          Number(body.passThreshold || 60),
          JSON.stringify(Array.isArray(body.questions) ? body.questions : []),
          body.isActive === false ? 0 : 1,
          body.isPremium ? 1 : 0,
          Number(body.priceRials || 0),
          now,
          now
        );
        appendSyncLog(db, { entityType: 'QUIZ', entityUuid: uuid, operation: 'INSERT', actorUserId: user.id, platform: 'WEB', version: 1, updatedAt: now });
        return sendJson(res, 201, quizRowToDto(db.prepare(`SELECT * FROM quizzes WHERE id = ?`).get(id)));
      }

      if (req.method === 'PUT' && pathname.startsWith('/api/quizzes/') && !pathname.endsWith('/submit')) {
        const user = extractBearerUser(req);
        if (!isInstructorOrAdmin(user)) return sendError(res, 403, 'دسترسی مربی یا مدیر الزامی است.');
        const id = decodeURIComponent(pathname.slice('/api/quizzes/'.length));
        const existing = db.prepare(`SELECT * FROM quizzes WHERE id = ?`).get(id);
        if (!existing) return sendError(res, 404, 'آزمون یافت نشد.');
        const body = await readJsonBody(req);
        const now = Date.now();
        const nextVer = Number(existing.version) + 1;
        db.prepare(`
          UPDATE quizzes SET
            title = ?, description = ?, scope = ?, category = ?, time_limit_minutes = ?,
            pass_threshold = ?, questions_json = ?, is_active = ?, is_premium = ?, price_rials = ?,
            version = ?, updated_at = ?
          WHERE id = ?
        `).run(
          String(body.title ?? existing.title),
          String(body.description ?? existing.description),
          String(body.scope ?? existing.scope),
          String(body.category ?? existing.category),
          Number(body.timeLimitMinutes ?? existing.time_limit_minutes),
          Number(body.passThreshold ?? existing.pass_threshold),
          body.questions ? JSON.stringify(body.questions) : existing.questions_json,
          body.isActive === undefined ? existing.is_active : (body.isActive ? 1 : 0),
          body.isPremium === undefined ? existing.is_premium : (body.isPremium ? 1 : 0),
          Number(body.priceRials ?? existing.price_rials),
          nextVer,
          now,
          id
        );
        appendSyncLog(db, { entityType: 'QUIZ', entityUuid: existing.uuid, operation: 'UPDATE', actorUserId: user.id, platform: 'WEB', version: nextVer, updatedAt: now });
        return sendJson(res, 200, quizRowToDto(db.prepare(`SELECT * FROM quizzes WHERE id = ?`).get(id)));
      }

      if (req.method === 'GET' && pathname.startsWith('/api/quizzes/')) {
        const id = decodeURIComponent(pathname.slice('/api/quizzes/'.length));
        const row = db.prepare(`SELECT * FROM quizzes WHERE id = ? AND is_deleted = 0`).get(id);
        if (!row) return sendError(res, 404, 'آزمون یافت نشد.');
        return sendJson(res, 200, quizRowToDto(row));
      }

      if (req.method === 'POST' && pathname.startsWith('/api/quizzes/') && pathname.endsWith('/submit')) {
        const user = extractBearerUser(req);
        if (!user) return sendError(res, 401, 'برای ثبت آزمون وارد حساب خود شوید.');
        const quizId = decodeURIComponent(pathname.slice('/api/quizzes/'.length, -'/submit'.length));
        const quiz = db.prepare(`SELECT * FROM quizzes WHERE id = ? AND is_deleted = 0`).get(quizId);
        if (!quiz) return sendError(res, 404, 'آزمون یافت نشد.');
        const body = await readJsonBody(req);
        const attemptId = body.attemptUuid || generateUuid('att');
        const existingAttempt = db.prepare(`SELECT * FROM quiz_attempts WHERE id = ?`).get(attemptId);
        if (existingAttempt) {
          if (String(existingAttempt.user_id) !== String(user.id)) {
            return sendError(res, 403, 'این شناسه تلاش متعلق به کاربر دیگری است.');
          }
          return sendJson(res, 200, attemptRowToDto(existingAttempt));
        }

        const questions = safeParseArray(quiz.questions_json);
        const answers = body.answers && typeof body.answers === 'object' ? body.answers : {};
        let correctCount = 0;
        for (const q of questions) {
          if (Number(answers[String(q.id)]) === Number(q.correctOptionIndex)) {
            correctCount++;
          }
        }
        const totalCount = questions.length;
        const scorePercentage = totalCount > 0 ? Math.floor((correctCount * 100) / totalCount) : 0;
        const passed = scorePercentage >= Number(quiz.pass_threshold || 60);
        const now = Date.now();
        const platform = body.platform === 'ANDROID' ? 'ANDROID' : 'WEB';

        db.prepare(`
          INSERT INTO quiz_attempts
          (id, exam_id, exam_title, user_id, user_national_code, score_percentage, correct_count, total_count, passed, answers_json, platform, completed_at, version, is_deleted, updated_at)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?)
        `).run(
          attemptId,
          quiz.id,
          quiz.title,
          user.id,
          user.national_code,
          scorePercentage,
          correctCount,
          totalCount,
          passed ? 1 : 0,
          JSON.stringify(answers),
          platform,
          now,
          now
        );

        if (passed) {
          const nextPoints = Number(user.total_points || 0) + 50;
          db.prepare(`UPDATE users SET total_points = ?, version = version + 1, updated_at = ? WHERE id = ?`).run(
            nextPoints,
            now,
            user.id
          );
        }
        appendSyncLog(db, { entityType: 'ATTEMPT', entityUuid: attemptId, operation: 'INSERT', actorUserId: user.id, platform, version: 1, updatedAt: now });
        return sendJson(res, 200, attemptRowToDto(db.prepare(`SELECT * FROM quiz_attempts WHERE id = ?`).get(attemptId)));
      }

      if (req.method === 'GET' && pathname.startsWith('/api/users/') && pathname.endsWith('/attempts')) {
        const user = extractBearerUser(req);
        if (!user) return sendError(res, 401, 'احراز هویت الزامی است.');
        const targetId = decodeURIComponent(pathname.slice('/api/users/'.length, -'/attempts'.length));
        if (user.id !== targetId && user.national_code !== targetId && !isInstructorOrAdmin(user)) {
          return sendError(res, 403, 'عدم مجوز دسترسی به کارنامه کاربر دیگر.');
        }
        const rows = db.prepare(
          `SELECT * FROM quiz_attempts WHERE is_deleted = 0 AND (user_id = ? OR user_national_code = ?) ORDER BY completed_at DESC`
        ).all(targetId, targetId);
        return sendJson(res, 200, rows.map(attemptRowToDto));
      }

      // Sync Endpoints
      if (req.method === 'GET' && pathname === '/api/sync/version') {
        return sendJson(res, 200, {
          serverVersion: getServerVersion(db),
          serverTimestamp: Date.now()
        });
      }

      if (req.method === 'GET' && pathname === '/api/sync/pull') {
        const since = Number(urlObj.searchParams.get('since') || '0');
        const reqUser = extractBearerUser(req);
        if (!reqUser) return sendError(res, 401, 'برای همگام‌سازی وارد حساب خود شوید.');
        const now = Date.now();

        const categories = db.prepare(`SELECT * FROM categories WHERE updated_at > ? ORDER BY priority_order ASC`).all(since).map((r) => ({
          id: r.id,
          title: r.title,
          description: r.description,
          iconName: r.icon_name,
          priorityOrder: Number(r.priority_order),
          isEmergencyCritical: Boolean(r.is_emergency_critical),
          version: Number(r.version),
          updatedAt: Number(r.updated_at),
          isDeleted: Boolean(r.is_deleted)
        }));
        const courses = db.prepare(`SELECT * FROM courses WHERE updated_at > ? ORDER BY updated_at ASC`).all(since).map(courseRowToDto);
        const scenarios = db.prepare(`SELECT * FROM scenarios WHERE updated_at > ? ORDER BY updated_at ASC`).all(since).map(scenarioRowToDto);
        const resources = db.prepare(`SELECT * FROM resources WHERE updated_at > ? ORDER BY updated_at ASC`).all(since).map(resourceRowToDto);
        const quizzes = db.prepare(`SELECT * FROM quizzes WHERE updated_at > ? ORDER BY updated_at ASC`).all(since).map(quizRowToDto);
        const centres = db.prepare(`SELECT * FROM red_crescent_centres WHERE updated_at > ? ORDER BY updated_at ASC`).all(since).map(centreRowToDto);
        const smsTemplates = db.prepare(`SELECT * FROM sms_templates WHERE updated_at > ? ORDER BY updated_at ASC`).all(since).map(smsRowToDto);
        const attempts = db.prepare(`SELECT * FROM quiz_attempts WHERE updated_at > ? AND (user_id = ? OR user_national_code = ?) ORDER BY updated_at ASC`).all(since, reqUser.id, reqUser.national_code).map(attemptRowToDto);

        return sendJson(res, 200, {
          serverTimestamp: now,
          serverVersion: getServerVersion(db),
          categories,
          courses,
          scenarios,
          resources,
          quizzes,
          centres,
          smsTemplates,
          attempts
        });
      }

      if (req.method === 'POST' && pathname === '/api/sync/push') {
        const user = extractBearerUser(req);
        if (!user) return sendError(res, 401, 'احراز هویت برای همگام‌سازی الزامی است.');
        const body = await readJsonBody(req);
        const requestId = String(body.requestId || req.headers['x-request-id'] || '').trim();
        if (!requestId) return sendError(res, 400, 'شناسه یکتا (requestId) الزامی است.');

        const cachedIdemp = db.prepare(`SELECT response_json FROM idempotency_keys WHERE request_id = ?`).get(requestId);
        if (cachedIdemp) {
          res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' });
          res.end(cachedIdemp.response_json);
          return;
        }

        const changes = Array.isArray(body.changes) ? body.changes : [];
        const platform = body.clientPlatform === 'WEB' ? 'WEB' : 'ANDROID';
        const applied = [];
        const conflicts = [];
        const now = Date.now();

        for (const ch of changes) {
          const payload = typeof ch.payloadJson === 'string' ? JSON.parse(ch.payloadJson || '{}') : (ch.payload || {});
          const uuid = ch.uuid || payload.id;
          const clientVer = Number(ch.version || 1);
          const op = ch.operationType || 'UPDATE';

          if (['COURSE', 'SCENARIO', 'RESOURCE', 'QUIZ', 'CENTRE'].includes(ch.entityType) && !isInstructorOrAdmin(user)) {
            return sendError(res, 403, `کاربر با نقش ${user.role} مجاز به ویرایش ${ch.entityType} نیست.`);
          }

          if (ch.entityType === 'RESOURCE') {
            const existing = db.prepare(`SELECT * FROM resources WHERE uuid = ?`).get(uuid);
            if (existing && clientVer < Number(existing.version)) {
              conflicts.push({
                entityType: 'RESOURCE',
                uuid,
                title: existing.title,
                serverVersion: Number(existing.version),
                serverUpdatedAt: Number(existing.updated_at),
                serverPayloadJson: JSON.stringify(resourceRowToDto(existing)),
                reason: 'VERSION_CONFLICT'
              });
              continue;
            }
            const nextVer = existing ? Math.max(clientVer, Number(existing.version)) + 1 : clientVer;
            if (op === 'DELETE' || payload.isDeleted) {
              if (existing) {
                db.prepare(`UPDATE resources SET is_deleted = 1, version = ?, updated_at = ? WHERE uuid = ?`).run(nextVer, now, uuid);
              }
            } else if (existing) {
              db.prepare(`
                UPDATE resources SET
                  title = ?, description = ?, scope = ?, province = ?, allow_download = ?,
                  file_type = ?, file_name = ?, file_size = ?, version = ?, updated_at = ?
                WHERE uuid = ?
              `).run(
                String(payload.title ?? existing.title),
                String(payload.description ?? existing.description),
                String(payload.scope ?? existing.scope),
                String(payload.province ?? existing.province),
                payload.allowDownload === undefined ? existing.allow_download : (payload.allowDownload ? 1 : 0),
                String(payload.fileType ?? existing.file_type),
                String(payload.fileName ?? existing.file_name),
                String(payload.fileSize ?? existing.file_size),
                nextVer,
                now,
                uuid
              );
            } else {
              const fileId = payload.fileId || generateUuid('file');
              db.prepare(`
                INSERT INTO resources
                (id, uuid, file_id, instructor_national_code, instructor_name, province, scope, title, description, file_type, file_name, mime_type, size_bytes, file_size, storage_path, file_url, checksum_sha256, allow_download, download_count, upload_date, version, is_deleted, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, '', ?, '', ?, 0, ?, ?, 0, ?, ?)
              `).run(
                uuid,
                uuid,
                fileId,
                String(payload.instructorNationalCode || user.national_code),
                String(payload.instructorName || user.full_name),
                String(payload.province || user.activity_province),
                String(payload.scope || 'PROVINCIAL'),
                String(payload.title || 'فایل آموزشی'),
                String(payload.description || ''),
                String(payload.fileType || 'PDF'),
                String(payload.fileName || 'resource.pdf'),
                String(payload.mimeType || 'application/pdf'),
                String(payload.fileSize || '0 KB'),
                `/api/files/${fileId}/download`,
                payload.allowDownload === false ? 0 : 1,
                String(payload.uploadDate || new Date(now).toISOString().slice(0, 10)),
                nextVer,
                now,
                now
              );
            }
            appendSyncLog(db, { entityType: 'RESOURCE', entityUuid: uuid, operation: op, actorUserId: user.id, platform, version: nextVer, updatedAt: now });
            applied.push({ entityType: 'RESOURCE', uuid, serverId: uuid, newVersion: nextVer });
          } else if (ch.entityType === 'QUIZ') {
            const existing = db.prepare(`SELECT * FROM quizzes WHERE uuid = ?`).get(uuid);
            if (existing && clientVer < Number(existing.version)) {
              conflicts.push({
                entityType: 'QUIZ',
                uuid,
                title: existing.title,
                serverVersion: Number(existing.version),
                serverUpdatedAt: Number(existing.updated_at),
                serverPayloadJson: JSON.stringify({ ...quizRowToDto(existing), questionsJson: existing.questions_json }),
                reason: 'VERSION_CONFLICT'
              });
              continue;
            }
            const nextVer = existing ? Math.max(clientVer, Number(existing.version)) + 1 : clientVer;
            if (op === 'DELETE' || payload.isDeleted) {
              if (existing) {
                db.prepare(`UPDATE quizzes SET is_deleted = 1, version = ?, updated_at = ? WHERE uuid = ?`).run(nextVer, now, uuid);
              }
            } else if (existing) {
              db.prepare(`
                UPDATE quizzes SET title = ?, description = ?, scope = ?, questions_json = ?, is_active = ?, is_premium = ?, price_rials = ?, version = ?, updated_at = ? WHERE uuid = ?
              `).run(
                String(payload.title ?? existing.title),
                String(payload.description ?? existing.description),
                String(payload.scope ?? existing.scope),
                String(payload.questionsJson ?? existing.questions_json),
                payload.isActive === undefined ? existing.is_active : (payload.isActive ? 1 : 0),
                payload.isPremium === undefined ? existing.is_premium : (payload.isPremium ? 1 : 0),
                Number(payload.priceRials ?? existing.price_rials),
                nextVer,
                now,
                uuid
              );
            } else {
              db.prepare(`
                INSERT INTO quizzes
                (id, uuid, instructor_id, instructor_name, instructor_province, scope, title, description, category, time_limit_minutes, pass_threshold, questions_json, is_active, is_premium, price_rials, version, is_deleted, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?)
              `).run(
                uuid,
                uuid,
                String(payload.instructorId || user.national_code),
                String(payload.instructorName || user.full_name),
                String(payload.instructorProvince || user.activity_province),
                String(payload.scope || 'PROVINCIAL'),
                String(payload.title || 'آزمون'),
                String(payload.description || ''),
                String(payload.category || 'تخصصی'),
                Number(payload.timeLimitMinutes || 15),
                Number(payload.passThreshold || 60),
                String(payload.questionsJson || '[]'),
                payload.isActive === false ? 0 : 1,
                payload.isPremium ? 1 : 0,
                Number(payload.priceRials || 0),
                nextVer,
                now,
                now
              );
            }
            appendSyncLog(db, { entityType: 'QUIZ', entityUuid: uuid, operation: op, actorUserId: user.id, platform, version: nextVer, updatedAt: now });
            applied.push({ entityType: 'QUIZ', uuid, serverId: uuid, newVersion: nextVer });
          } else if (ch.entityType === 'CENTRE') {
            const existing = db.prepare(`SELECT * FROM red_crescent_centres WHERE uuid = ?`).get(uuid);
            const nextVer = existing ? Number(existing.version) + 1 : 1;
            if (!existing) {
              db.prepare(`
                INSERT INTO red_crescent_centres
                (id, uuid, province, city, title, address, phone, is_24h, latitude, longitude, emergency_type, added_by_instructor_code, version, is_deleted, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?, ?)
              `).run(
                uuid,
                uuid,
                String(payload.province || 'تهران'),
                String(payload.city || 'تهران'),
                String(payload.title || ''),
                String(payload.address || ''),
                String(payload.phone || ''),
                payload.is24h === false ? 0 : 1,
                Number(payload.latitude ?? 35.6892),
                Number(payload.longitude ?? 51.3890),
                String(payload.emergencyType || 'پایگاه امداد'),
                String(payload.addedByInstructorCode || user.national_code),
                now,
                now
              );
            } else {
              db.prepare(`UPDATE red_crescent_centres SET title = ?, address = ?, phone = ?, is_deleted = ?, version = ?, updated_at = ? WHERE uuid = ?`)
                .run(String(payload.title ?? existing.title), String(payload.address ?? existing.address), String(payload.phone ?? existing.phone), payload.isDeleted ? 1 : 0, nextVer, now, uuid);
            }
            appendSyncLog(db, { entityType: 'CENTRE', entityUuid: uuid, operation: op, actorUserId: user.id, platform, version: nextVer, updatedAt: now });
            applied.push({ entityType: 'CENTRE', uuid, serverId: uuid, newVersion: nextVer });
          } else if (ch.entityType === 'SMS_TEMPLATE') {
            const existing = db.prepare(`SELECT * FROM sms_templates WHERE uuid = ?`).get(uuid);
            const nextVer = existing ? Number(existing.version) + 1 : 1;
            if (op === 'DELETE' || payload.isDeleted) {
              if (existing) {
                db.prepare(`UPDATE sms_templates SET is_deleted = 1, version = ?, updated_at = ? WHERE uuid = ?`).run(nextVer, now, uuid);
              }
            } else if (existing) {
              db.prepare(`UPDATE sms_templates SET title = ?, category = ?, severity = ?, message_body = ?, victim_status_hint = ?, version = ?, updated_at = ? WHERE uuid = ?`)
                .run(
                  String(payload.title ?? existing.title),
                  String(payload.category ?? existing.category),
                  String(payload.severity ?? existing.severity),
                  String(payload.messageBody ?? existing.message_body),
                  String(payload.victimStatusHint ?? existing.victim_status_hint),
                  nextVer,
                  now,
                  uuid
                );
            } else {
              db.prepare(`
                INSERT INTO sms_templates
                (id, uuid, title, category, severity, message_body, victim_status_hint, target_number, is_custom, usage_count, version, is_deleted, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?)
              `).run(
                uuid,
                uuid,
                String(payload.title || 'الگوی پیامک'),
                String(payload.category || 'سفارشی'),
                String(payload.severity || 'CRITICAL'),
                String(payload.messageBody || ''),
                String(payload.victimStatusHint || '۱ مصدوم'),
                String(payload.targetNumber || '112'),
                payload.isCustom ? 1 : 0,
                Number(payload.usageCount || 0),
                now
              );
            }
            appendSyncLog(db, { entityType: 'SMS_TEMPLATE', entityUuid: uuid, operation: op, actorUserId: user.id, platform, version: nextVer, updatedAt: now });
            applied.push({ entityType: 'SMS_TEMPLATE', uuid, serverId: uuid, newVersion: nextVer });
          } else if (ch.entityType === 'ATTEMPT') {
            const existing = db.prepare(`SELECT * FROM quiz_attempts WHERE id = ?`).get(uuid);
            if (!existing) {
              // Recompute from the stored answer key; client scores are ignored.
              const quiz = db.prepare(`SELECT * FROM quizzes WHERE id = ? AND is_deleted = 0`).get(String(payload.examId || ''));
              const questions = quiz ? safeParseArray(quiz.questions_json) : [];
              let answers = {};
              try {
                answers = typeof payload.answersJson === 'string' ? JSON.parse(payload.answersJson) : (payload.answers || {});
              } catch (_) {
                answers = {};
              }
              let correctCount = 0;
              for (const q of questions) {
                if (Number(answers[String(q.id)]) === Number(q.correctOptionIndex)) correctCount++;
              }
              const totalCount = questions.length;
              const scorePercentage = totalCount > 0 ? Math.floor((correctCount * 100) / totalCount) : 0;
              const passed = totalCount > 0 && scorePercentage >= Number((quiz && quiz.pass_threshold) || 60);
              db.prepare(`
                INSERT INTO quiz_attempts
                (id, exam_id, exam_title, user_id, user_national_code, score_percentage, correct_count, total_count, passed, answers_json, platform, completed_at, version, is_deleted, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?)
              `).run(
                uuid,
                quiz ? quiz.id : String(payload.examId || ''),
                quiz ? quiz.title : String(payload.examTitle || ''),
                user.id,
                user.national_code,
                scorePercentage,
                correctCount,
                totalCount,
                passed ? 1 : 0,
                JSON.stringify(answers),
                String(payload.platform || platform),
                now,
                now
              );
              appendSyncLog(db, { entityType: 'ATTEMPT', entityUuid: uuid, operation: 'INSERT', actorUserId: user.id, platform, version: 1, updatedAt: now });
            }
            applied.push({ entityType: 'ATTEMPT', uuid, serverId: uuid, newVersion: existing ? Number(existing.version) : 1 });
          }
        }

        const respBody = {
          success: conflicts.length === 0,
          serverTimestamp: now,
          serverVersion: getServerVersion(db),
          applied,
          conflicts
        };

        if (conflicts.length > 0 && applied.length === 0) {
          return sendJson(res, 409, respBody);
        }

        db.prepare(`INSERT OR IGNORE INTO idempotency_keys (request_id, user_id, response_json, created_at) VALUES (?, ?, ?, ?)`)
          .run(requestId, user.id, JSON.stringify(respBody), now);

        return sendJson(res, conflicts.length > 0 ? 409 : 200, respBody);
      }

      // File Metadata & Authenticated Download
      if (req.method === 'GET' && pathname.startsWith('/api/files/') && pathname.endsWith('/metadata')) {
        const fileId = decodeURIComponent(pathname.slice('/api/files/'.length, -'/metadata'.length));
        const resRow = db.prepare(`SELECT * FROM resources WHERE (file_id = ? OR id = ?) AND is_deleted = 0`).get(fileId, fileId);
        if (!resRow) return sendError(res, 404, 'فایل درخواستی یافت نشد.');
        const signed = signFileDownloadToken(resRow.file_id, 600);
        return sendJson(res, 200, {
          fileId: resRow.file_id,
          fileName: resRow.file_name,
          mimeType: resRow.mime_type,
          sizeBytes: Number(resRow.size_bytes),
          checksumSha256: resRow.checksum_sha256,
          downloadUrl: `/api/files/${resRow.file_id}/download?token=${signed}`,
          updatedAt: Number(resRow.updated_at)
        });
      }

      if (req.method === 'GET' && pathname.startsWith('/api/files/') && pathname.endsWith('/download')) {
        const fileId = decodeURIComponent(pathname.slice('/api/files/'.length, -'/download'.length));
        const resRow = db.prepare(`SELECT * FROM resources WHERE (file_id = ? OR id = ?) AND is_deleted = 0`).get(fileId, fileId);
        if (!resRow) return sendError(res, 404, 'فایل یافت نشد.');

        const bearerUser = extractBearerUser(req);
        const signedToken = urlObj.searchParams.get('token');
        const hasValidSignedToken = signedToken ? verifyFileDownloadToken(signedToken, resRow.file_id) : false;

        if (!bearerUser && !hasValidSignedToken) {
          return sendError(res, 401, 'دسترسی غیرمجاز؛ توکن دانلود معتبر نیست.');
        }

        if (!resRow.allow_download && (!bearerUser || !isInstructorOrAdmin(bearerUser))) {
          return sendError(res, 403, 'مجوز دانلود این فایل توسط مربی غیرفعال شده است.');
        }

        const safeTarget = path.resolve(resolvedStorageDir, resRow.storage_path || '');
        if (!resRow.storage_path || !safeTarget.startsWith(resolvedStorageDir + path.sep) || !fs.existsSync(safeTarget)) {
          return sendError(res, 404, 'فایل فیزیکی روی سرور موجود نیست.');
        }

        db.prepare(`UPDATE resources SET download_count = download_count + 1 WHERE id = ?`).run(resRow.id);
        const stat = fs.statSync(safeTarget);
        res.writeHead(200, {
          'Content-Type': resRow.mime_type || 'application/octet-stream',
          'Content-Length': stat.size,
          'Content-Disposition': `attachment; filename="${encodeURIComponent(resRow.file_name)}"`,
          ETag: `"${resRow.checksum_sha256}"`
        });
        fs.createReadStream(safeTarget).pipe(res);
        return;
      }

      return sendError(res, 404, 'مسیر سرویس یافت نشد.');
    } catch (err) {
      if (err && err.message === 'INVALID_JSON') {
        return sendError(res, 400, 'ساختار JSON درخواست معتبر نیست.');
      }
      if (err && err.message === 'PAYLOAD_TOO_LARGE') {
        return sendError(res, 413, 'حجم فایل یا درخواست بیش از حد مجاز است.');
      }
      return sendError(res, 500, 'خطای داخلی سرور رخ داد.');
    }
  });

  return { server, db, storageDir: resolvedStorageDir };
}

// Start directly when executed as main module
if (process.argv[1] && path.resolve(process.argv[1]) === __filename) {
  const port = Number(process.env.PORT || 3000);
  const { server } = createAppServer();
  server.listen(port, '0.0.0.0', () => {
    console.log(`Helal Ahmar Unified API listening on http://0.0.0.0:${port}`);
  });
}
