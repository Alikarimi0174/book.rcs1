/**
 * Helal Ahmar First-Aid Unified Express.js Server (mt-dev.ir & app.mt-dev.ir)
 * -----------------------------------------------------------------------------
 * Production-ready Express 5 REST API & Static Storage Server adhering to the
 * unified schema (backend/sql/schema.mysql.sql & backend/src/db.mjs).
 */

import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';
import dotenv from 'dotenv';
import express from 'express';
import cors from 'cors';
import jwt from 'jsonwebtoken';
import multer from 'multer';
import {
  createDatabase,
  appendSyncLog,
  getServerVersion,
  serializeUserDto,
  safeParseArray,
  generateUuid
} from './src/db.mjs';
import {
  normalizeDigits,
  isValidIranianNationalCode,
  isValidIranianMobile,
  hashPassword,
  verifyPassword,
  sha256Hex
} from './src/auth.mjs';
import { buildOpenApiSpec } from './src/openapi.mjs';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

dotenv.config({ path: path.resolve(__dirname, '.env'), quiet: true });

const EPHEMERAL_FALLBACK_JWT_SECRET = crypto.randomBytes(32).toString('hex');

function getJwtSecret() {
  const secret = process.env.JWT_SECRET;
  return secret && secret.length >= 16 ? secret : EPHEMERAL_FALLBACK_JWT_SECRET;
}

function getFileSignSecret() {
  const secret = process.env.FILE_SIGN_SECRET;
  return secret && secret.length >= 16 ? secret : getJwtSecret();
}

const ALLOWED_ORIGINS = new Set([
  'https://app.mt-dev.ir',
  'https://mt-dev.ir',
  'https://www.mt-dev.ir',
  'http://localhost:3000',
  'http://127.0.0.1:3000',
  'http://localhost:5173',
  'http://127.0.0.1:5173'
]);

function sanitizeFilename(name = 'file.bin') {
  return String(name).replace(/[^a-zA-Z0-9._\-\u0600-\u06FF]/g, '_').slice(0, 96) || 'file.bin';
}

function formatByteSize(bytes) {
  if (!bytes || bytes <= 0) return 'کمتر از ۱ کیلوبایت';
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

function logEvent(level, message, meta = {}) {
  const entry = {
    ts: new Date().toISOString(),
    level,
    message,
    ...meta
  };
  const line = JSON.stringify(entry);
  if (level === 'error') {
    console.error(line);
  } else {
    console.log(line);
  }
}

export function createExpressServer({
  dbPath = process.env.DB_PATH || path.resolve(__dirname, 'data/Helal_Ahmar.sqlite'),
  storageDir = process.env.STORAGE_DIR || path.resolve(__dirname, 'storage/resources'),
  webAppDir = process.env.WEB_APP_DIR || path.resolve(__dirname, '../web-app')
} = {}) {
  const resolvedStorageDir = path.resolve(storageDir);
  if (!fs.existsSync(resolvedStorageDir)) {
    fs.mkdirSync(resolvedStorageDir, { recursive: true });
  }

  const resolvedWebAppDir = path.resolve(webAppDir);
  const db = createDatabase(dbPath);
  const app = express();
  app.disable('x-powered-by');
  app.set('trust proxy', 1);

  // Structured production request logger (never logs Authorization headers or payloads)
  app.use((req, res, next) => {
    const start = Date.now();
    res.on('finish', () => {
      if (process.env.NODE_ENV !== 'test') {
        logEvent('info', 'http_request', {
          method: req.method,
          path: req.path,
          status: res.statusCode,
          durationMs: Date.now() - start,
          ip: req.ip
        });
      }
    });
    next();
  });

  // Security headers + strict CORS allowlist
  app.use((req, res, next) => {
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('X-Frame-Options', 'DENY');
    res.setHeader('Referrer-Policy', 'strict-origin-when-cross-origin');
    next();
  });

  app.use(
    cors({
      origin(origin, callback) {
        if (
          !origin ||
          ALLOWED_ORIGINS.has(origin) ||
          origin.startsWith('http://localhost:') ||
          origin.startsWith('http://127.0.0.1:')
        ) {
          return callback(null, true);
        }
        return callback(null, false);
      },
      credentials: true,
      methods: ['GET', 'POST', 'PUT', 'DELETE', 'OPTIONS'],
      allowedHeaders: ['Content-Type', 'Authorization', 'X-Request-Id']
    })
  );

  app.use(express.json({ limit: '4mb' }));

  const upload = multer({
    storage: multer.memoryStorage(),
    limits: { fileSize: 25 * 1024 * 1024 }
  });

  // JWT Helpers
  function signAccessJwt(userRow) {
    return jwt.sign(
      {
        sub: userRow.id,
        nationalCode: userRow.national_code,
        role: userRow.role,
        type: 'access'
      },
      getJwtSecret(),
      { algorithm: 'HS256', expiresIn: '1h' }
    );
  }

  function signDownloadJwt(fileId) {
    return jwt.sign(
      { sub: fileId, scope: 'file_download' },
      getFileSignSecret(),
      { algorithm: 'HS256', expiresIn: '10m' }
    );
  }

  function verifyDownloadJwt(token, expectedFileId) {
    try {
      const claims = jwt.verify(token, getFileSignSecret(), { algorithms: ['HS256'] });
      return claims && claims.scope === 'file_download' && claims.sub === expectedFileId;
    } catch {
      return false;
    }
  }

  function extractBearerUser(req) {
    const authHeader = req.headers.authorization || '';
    if (!authHeader.startsWith('Bearer ')) return null;
    const token = authHeader.slice(7).trim();
    try {
      const claims = jwt.verify(token, getJwtSecret(), { algorithms: ['HS256'] });
      if (!claims || claims.type !== 'access') return null;
      const user = db.prepare(`SELECT * FROM users WHERE id = ? AND is_deleted = 0`).get(claims.sub);
      return user || null;
    } catch {
      return null;
    }
  }

  function authenticateJwt(req, res, next) {
    const user = extractBearerUser(req);
    if (!user) {
      return res.status(401).json({ success: false, message: 'احراز هویت الزامی است یا توکن منقضی شده است.' });
    }
    req.user = user;
    next();
  }

  function requireInstructorOrAdmin(req, res, next) {
    if (!req.user || (req.user.role !== 'INSTRUCTOR' && req.user.role !== 'ADMIN')) {
      return res.status(403).json({ success: false, message: 'دسترسی فقط برای مربیان یا مدیر سامانه مجاز است.' });
    }
    next();
  }

  function issueSessionTokens(userRow) {
    const accessToken = signAccessJwt(userRow);
    const refreshRaw = crypto.randomBytes(32).toString('hex');
    const refreshHash = sha256Hex(refreshRaw);
    const now = Date.now();
    db.prepare(
      `INSERT INTO refresh_tokens (token_hash, user_id, expires_at, revoked, created_at) VALUES (?, ?, ?, 0, ?)`
    ).run(refreshHash, userRow.id, now + 30 * 24 * 3600 * 1000, now);
    return { accessToken, refreshToken: refreshRaw };
  }

  // DTO Mappers (aligned with backend/sql/schema.mysql.sql & Android Retrofit DTOs)
  const courseRowToDto = (r) => ({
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
  });

  const scenarioRowToDto = (r) => ({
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
  });

  const quizRowToDto = (r) => ({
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
  });

  const resourceRowToDto = (r) => ({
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
  });

  const centreRowToDto = (r) => ({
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
  });

  const smsRowToDto = (r) => ({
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
  });

  const attemptRowToDto = (r) => ({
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
  });

  // ===========================================================================
  // Health & OpenAPI Documentation
  // ===========================================================================
  app.get('/api/health', (_req, res) => {
    res.json({
      status: 'OK',
      host: 'mt-dev.ir',
      webAppUrl: 'https://app.mt-dev.ir',
      serverTime: Date.now(),
      version: '2.0.0'
    });
  });

  app.get('/api/openapi.json', (_req, res) => {
    res.json(buildOpenApiSpec());
  });

  app.get('/api/docs', (_req, res) => {
    res.type('html').send(
      '<!DOCTYPE html><html lang="en"><head><meta charset="utf-8"><title>mt-dev.ir API Docs</title></head><body style="font-family:sans-serif;padding:24px"><h1>Helal Ahmar Unified API (mt-dev.ir)</h1><p>OpenAPI Spec: <a href="/api/openapi.json">/api/openapi.json</a></p></body></html>'
    );
  });

  // ===========================================================================
  // Auth Endpoints (JWT + Refresh Tokens + Profile)
  // ===========================================================================
  app.post('/api/auth/check-duplicate', (req, res) => {
    const cleanNat = normalizeDigits(req.body?.nationalCode);
    const cleanMob = normalizeDigits(req.body?.mobileNumber);
    const natExists = Boolean(db.prepare(`SELECT 1 FROM users WHERE national_code = ? AND is_deleted = 0`).get(cleanNat));
    const mobExists = Boolean(db.prepare(`SELECT 1 FROM users WHERE mobile_number = ? AND is_deleted = 0`).get(cleanMob));
    res.json({
      isNationalCodeDuplicate: natExists,
      isMobileDuplicate: mobExists,
      message: natExists || mobExists ? 'کد ملی یا شماره همراه قبلاً ثبت شده است.' : 'قابل ثبت‌نام'
    });
  });

  app.post('/api/auth/register', (req, res) => {
    const body = req.body || {};
    const cleanNat = normalizeDigits(body.nationalCode);
    const cleanMob = normalizeDigits(body.mobileNumber);
    const fullName = String(body.fullName || '').trim();
    const role = body.role === 'INSTRUCTOR' ? 'INSTRUCTOR' : 'STUDENT';

    if (!isValidIranianNationalCode(cleanNat)) {
      return res.status(400).json({ success: false, message: 'کد ملی ۱۰ رقمی معتبر نیست.' });
    }
    if (!isValidIranianMobile(cleanMob)) {
      return res.status(400).json({ success: false, message: 'شماره موبایل معتبر نیست (باید ۱۱ رقم و با ۰۹ شروع شود).' });
    }
    if (!fullName) {
      return res.status(400).json({ success: false, message: 'نام و نام خانوادگی الزامی است.' });
    }
    if (role === 'INSTRUCTOR' && String(body.licenseId || '').trim().length < 4) {
      return res.status(400).json({ success: false, message: 'شناسه مدرسی مربی باید حداقل ۴ کاراکتر باشد.' });
    }

    const existingByNat = db.prepare(`SELECT * FROM users WHERE national_code = ?`).get(cleanNat);
    const existingByMob = db.prepare(`SELECT * FROM users WHERE mobile_number = ?`).get(cleanMob);

    if (existingByNat && existingByNat.mobile_number === cleanMob) {
      if (existingByNat.password_hash) {
        const supplied = String(body.password || '');
        if (!supplied || !verifyPassword(supplied, existingByNat.password_hash)) {
          return res.status(401).json({ success: false, message: 'برای بروزرسانی این حساب رمز عبور صحیح لازم است.' });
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
      return res.status(200).json({
        success: true,
        token: accessToken,
        refreshToken,
        message: 'حساب کاربری بروزرسانی شد.',
        user: serializeUserDto(updated)
      });
    }

    if (existingByNat || existingByMob) {
      return res.status(409).json({ success: false, message: 'کد ملی یا شماره همراه قبلاً در سامانه ثبت شده است.' });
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
    return res.status(201).json({
      success: true,
      token: accessToken,
      refreshToken,
      message: 'ثبت‌نام با موفقیت در mt-dev.ir انجام شد.',
      user: serializeUserDto(created)
    });
  });

  app.post('/api/auth/login', (req, res) => {
    const body = req.body || {};
    const cleanNat = normalizeDigits(body.nationalCode);
    const cleanMob = normalizeDigits(body.mobileNumber);
    const requestedRole = body.role;

    const user = db.prepare(`SELECT * FROM users WHERE national_code = ? AND mobile_number = ? AND is_deleted = 0`).get(cleanNat, cleanMob);
    if (!user) {
      return res.status(401).json({ success: false, message: 'کاربری با این کد ملی و شماره موبایل یافت نشد.' });
    }
    if (requestedRole && user.role !== requestedRole && user.role !== 'ADMIN') {
      return res.status(403).json({ success: false, message: 'نقش کاربری انتخاب‌شده با حساب ثبت‌شده مطابقت ندارد.' });
    }
    if (user.password_hash) {
      const supplied = String(body.password || '');
      if (!supplied || !verifyPassword(supplied, user.password_hash)) {
        return res.status(401).json({ success: false, message: 'رمز عبور نادرست است.' });
      }
    }

    const { accessToken, refreshToken } = issueSessionTokens(user);
    return res.json({
      success: true,
      token: accessToken,
      refreshToken,
      message: 'ورود موفق',
      user: serializeUserDto(user)
    });
  });

  app.post('/api/auth/refresh', (req, res) => {
    const rawRefresh = String(req.body?.refreshToken || '');
    const hash = sha256Hex(rawRefresh);
    const tokenRow = db.prepare(`SELECT * FROM refresh_tokens WHERE token_hash = ? AND revoked = 0`).get(hash);
    if (!tokenRow || Number(tokenRow.expires_at) < Date.now()) {
      return res.status(401).json({ success: false, message: 'نشست نامعتبر یا منقضی شده است.' });
    }
    const user = db.prepare(`SELECT * FROM users WHERE id = ? AND is_deleted = 0`).get(tokenRow.user_id);
    if (!user) {
      return res.status(401).json({ success: false, message: 'کاربر یافت نشد.' });
    }
    db.prepare(`UPDATE refresh_tokens SET revoked = 1 WHERE token_hash = ?`).run(hash);
    const { accessToken, refreshToken } = issueSessionTokens(user);
    return res.json({
      success: true,
      token: accessToken,
      refreshToken,
      message: 'توکن با موفقیت تمدید شد.',
      user: serializeUserDto(user)
    });
  });

  app.get('/api/auth/me', authenticateJwt, (req, res) => {
    res.json(serializeUserDto(req.user));
  });

  app.put('/api/auth/profile', authenticateJwt, (req, res) => {
    const user = req.user;
    const body = req.body || {};
    const now = Date.now();
    const nextVer = Number(user.version) + 1;
    db.prepare(`
      UPDATE users SET
        full_name = ?, birth_place = ?, activity_province = ?, blood_group = ?,
        emergency_contact = ?, special_notes = ?, license_id = ?, version = ?, updated_at = ?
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
    res.json(serializeUserDto(updated));
  });

  // ===========================================================================
  // Content Endpoints (Categories, Courses, Scenarios, Centres, Quizzes, Resources)
  // ===========================================================================
  app.get('/api/categories', (_req, res) => {
    const rows = db.prepare(`SELECT * FROM categories WHERE is_deleted = 0 ORDER BY priority_order ASC`).all();
    res.json(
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
  });

  app.get(['/api/courses', '/api/topics'], (_req, res) => {
    const rows = db.prepare(`SELECT * FROM courses WHERE is_deleted = 0 ORDER BY updated_at DESC`).all();
    res.json(rows.map(courseRowToDto));
  });

  app.get('/api/courses/:id', (req, res) => {
    const row = db.prepare(`SELECT * FROM courses WHERE id = ? AND is_deleted = 0`).get(req.params.id);
    if (!row) return res.status(404).json({ success: false, message: 'دوره یافت نشد.' });
    res.json(courseRowToDto(row));
  });

  app.post('/api/courses', authenticateJwt, requireInstructorOrAdmin, (req, res) => {
    const body = req.body || {};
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
    appendSyncLog(db, { entityType: 'COURSE', entityUuid: uuid, operation: 'INSERT', actorUserId: req.user.id, platform: 'WEB', version: 1, updatedAt: now });
    res.status(201).json(courseRowToDto(db.prepare(`SELECT * FROM courses WHERE id = ?`).get(id)));
  });

  app.put('/api/courses/:id', authenticateJwt, requireInstructorOrAdmin, (req, res) => {
    const existing = db.prepare(`SELECT * FROM courses WHERE id = ?`).get(req.params.id);
    if (!existing) return res.status(404).json({ success: false, message: 'دوره یافت نشد.' });
    const body = req.body || {};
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
      req.params.id
    );
    appendSyncLog(db, { entityType: 'COURSE', entityUuid: existing.uuid, operation: 'UPDATE', actorUserId: req.user.id, platform: 'WEB', version: nextVer, updatedAt: now });
    res.json(courseRowToDto(db.prepare(`SELECT * FROM courses WHERE id = ?`).get(req.params.id)));
  });

  app.delete('/api/courses/:id', authenticateJwt, requireInstructorOrAdmin, (req, res) => {
    const existing = db.prepare(`SELECT * FROM courses WHERE id = ?`).get(req.params.id);
    if (!existing) return res.status(404).json({ success: false, message: 'دوره یافت نشد.' });
    const now = Date.now();
    const nextVer = Number(existing.version) + 1;
    db.prepare(`UPDATE courses SET is_deleted = 1, version = ?, updated_at = ? WHERE id = ?`).run(nextVer, now, req.params.id);
    appendSyncLog(db, { entityType: 'COURSE', entityUuid: existing.uuid, operation: 'DELETE', actorUserId: req.user.id, platform: 'WEB', version: nextVer, updatedAt: now });
    res.status(204).end();
  });

  app.get(['/api/scenarios', '/api/emergencies'], (_req, res) => {
    const rows = db.prepare(`SELECT * FROM scenarios WHERE is_deleted = 0 ORDER BY updated_at DESC`).all();
    res.json(rows.map(scenarioRowToDto));
  });

  app.get('/api/scenarios/:id', (req, res) => {
    const row = db.prepare(`SELECT * FROM scenarios WHERE id = ? AND is_deleted = 0`).get(req.params.id);
    if (!row) return res.status(404).json({ success: false, message: 'سناریو یافت نشد.' });
    res.json(scenarioRowToDto(row));
  });

  app.post('/api/scenarios', authenticateJwt, requireInstructorOrAdmin, (req, res) => {
    const body = req.body || {};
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
    appendSyncLog(db, { entityType: 'SCENARIO', entityUuid: uuid, operation: 'INSERT', actorUserId: req.user.id, platform: 'WEB', version: 1, updatedAt: now });
    res.status(201).json(scenarioRowToDto(db.prepare(`SELECT * FROM scenarios WHERE id = ?`).get(id)));
  });

  app.put('/api/scenarios/:id', authenticateJwt, requireInstructorOrAdmin, (req, res) => {
    const existing = db.prepare(`SELECT * FROM scenarios WHERE id = ?`).get(req.params.id);
    if (!existing) return res.status(404).json({ success: false, message: 'سناریو یافت نشد.' });
    const body = req.body || {};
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
      req.params.id
    );
    appendSyncLog(db, { entityType: 'SCENARIO', entityUuid: existing.uuid, operation: 'UPDATE', actorUserId: req.user.id, platform: 'WEB', version: nextVer, updatedAt: now });
    res.json(scenarioRowToDto(db.prepare(`SELECT * FROM scenarios WHERE id = ?`).get(req.params.id)));
  });

  app.delete('/api/scenarios/:id', authenticateJwt, requireInstructorOrAdmin, (req, res) => {
    const existing = db.prepare(`SELECT * FROM scenarios WHERE id = ?`).get(req.params.id);
    if (!existing) return res.status(404).json({ success: false, message: 'سناریو یافت نشد.' });
    const now = Date.now();
    const nextVer = Number(existing.version) + 1;
    db.prepare(`UPDATE scenarios SET is_deleted = 1, version = ?, updated_at = ? WHERE id = ?`).run(nextVer, now, req.params.id);
    appendSyncLog(db, { entityType: 'SCENARIO', entityUuid: existing.uuid, operation: 'DELETE', actorUserId: req.user.id, platform: 'WEB', version: nextVer, updatedAt: now });
    res.status(204).end();
  });

  app.get('/api/centres', (_req, res) => {
    const rows = db.prepare(`SELECT * FROM red_crescent_centres WHERE is_deleted = 0 ORDER BY created_at DESC`).all();
    res.json(rows.map(centreRowToDto));
  });

  app.post('/api/centres', authenticateJwt, requireInstructorOrAdmin, (req, res) => {
    const body = req.body || {};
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
      req.user.national_code,
      now,
      now
    );
    appendSyncLog(db, { entityType: 'CENTRE', entityUuid: id, operation: 'INSERT', actorUserId: req.user.id, platform: 'WEB', version: 1, updatedAt: now });
    res.status(201).json(centreRowToDto(db.prepare(`SELECT * FROM red_crescent_centres WHERE id = ?`).get(id)));
  });

  // Resources (Read + Multipart Upload via Multer into STORAGE_DIR)
  app.get('/api/resources', (req, res) => {
    const province = req.query.province ? String(req.query.province) : '';
    const rows = province
      ? db.prepare(`SELECT * FROM resources WHERE is_deleted = 0 AND (scope = 'NATIONWIDE' OR province = ?) ORDER BY updated_at DESC`).all(province)
      : db.prepare(`SELECT * FROM resources WHERE is_deleted = 0 ORDER BY updated_at DESC`).all();
    res.json(rows.map(resourceRowToDto));
  });

  app.post('/api/resources', authenticateJwt, requireInstructorOrAdmin, upload.any(), (req, res) => {
    let meta = {};
    if (req.body?.metadata) {
      try {
        meta = JSON.parse(req.body.metadata);
      } catch {
        meta = {};
      }
    } else {
      meta = { ...(req.body || {}) };
    }

    const uploadedFile = Array.isArray(req.files) && req.files.length > 0 ? req.files[0] : null;
    let fileBuffer;
    let fileName;
    let mimeType;

    if (uploadedFile) {
      fileBuffer = uploadedFile.buffer;
      fileName = sanitizeFilename(uploadedFile.originalname);
      mimeType = uploadedFile.mimetype || 'application/octet-stream';
    } else if (meta.fileBase64 && meta.fileName) {
      fileBuffer = Buffer.from(meta.fileBase64, 'base64');
      fileName = sanitizeFilename(meta.fileName);
      mimeType = meta.mimeType || 'application/octet-stream';
    } else {
      fileBuffer = Buffer.from(String(meta.description || meta.title || 'Helal Ahmar Resource'), 'utf8');
      fileName = sanitizeFilename(meta.fileName || `${meta.id || 'resource'}.txt`);
      mimeType = meta.mimeType || 'text/plain; charset=utf-8';
    }

    const now = Date.now();
    const id = meta.id || generateUuid('res');
    const fileId = meta.fileId || generateUuid('file');
    const checksum = sha256Hex(fileBuffer);
    const diskFileName = `${fileId}_${fileName}`;
    const diskPath = path.resolve(resolvedStorageDir, diskFileName);

    if (!diskPath.startsWith(resolvedStorageDir + path.sep)) {
      return res.status(400).json({ success: false, message: 'مسیر ذخیره فایل نامعتبر است.' });
    }
    fs.writeFileSync(diskPath, fileBuffer);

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
      req.user.national_code,
      String(meta.instructorName || req.user.full_name),
      String(meta.province || req.user.activity_province || 'تهران'),
      meta.scope === 'NATIONWIDE' ? 'NATIONWIDE' : 'PROVINCIAL',
      String(meta.title || fileName),
      String(meta.description || ''),
      String(meta.fileType || 'DOCUMENT'),
      fileName,
      mimeType,
      sizeBytes,
      sizeLabel,
      diskFileName,
      `/api/files/${fileId}/download`,
      checksum,
      meta.allowDownload === false || meta.allowDownload === 'false' ? 0 : 1,
      uploadDate,
      now,
      now
    );
    appendSyncLog(db, { entityType: 'RESOURCE', entityUuid: id, operation: 'INSERT', actorUserId: req.user.id, platform: 'WEB', version: 1, updatedAt: now });
    res.status(201).json(resourceRowToDto(db.prepare(`SELECT * FROM resources WHERE id = ?`).get(id)));
  });

  // Quizzes & Shared Exam Engine
  app.get('/api/quizzes', (_req, res) => {
    const rows = db.prepare(`SELECT * FROM quizzes WHERE is_deleted = 0 ORDER BY updated_at DESC`).all();
    res.json(rows.map(quizRowToDto));
  });

  app.post('/api/quizzes', authenticateJwt, requireInstructorOrAdmin, (req, res) => {
    const body = req.body || {};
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
      req.user.national_code,
      String(body.instructorName || req.user.full_name),
      String(body.instructorProvince || req.user.activity_province || 'تهران'),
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
    appendSyncLog(db, { entityType: 'QUIZ', entityUuid: uuid, operation: 'INSERT', actorUserId: req.user.id, platform: 'WEB', version: 1, updatedAt: now });
    res.status(201).json(quizRowToDto(db.prepare(`SELECT * FROM quizzes WHERE id = ?`).get(id)));
  });

  app.put('/api/quizzes/:id', authenticateJwt, requireInstructorOrAdmin, (req, res) => {
    const existing = db.prepare(`SELECT * FROM quizzes WHERE id = ?`).get(req.params.id);
    if (!existing) return res.status(404).json({ success: false, message: 'آزمون یافت نشد.' });
    const body = req.body || {};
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
      req.params.id
    );
    appendSyncLog(db, { entityType: 'QUIZ', entityUuid: existing.uuid, operation: 'UPDATE', actorUserId: req.user.id, platform: 'WEB', version: nextVer, updatedAt: now });
    res.json(quizRowToDto(db.prepare(`SELECT * FROM quizzes WHERE id = ?`).get(req.params.id)));
  });

  app.get('/api/quizzes/:id', (req, res) => {
    const row = db.prepare(`SELECT * FROM quizzes WHERE id = ? AND is_deleted = 0`).get(req.params.id);
    if (!row) return res.status(404).json({ success: false, message: 'آزمون یافت نشد.' });
    res.json(quizRowToDto(row));
  });

  app.post('/api/quizzes/:id/submit', authenticateJwt, (req, res) => {
    const quiz = db.prepare(`SELECT * FROM quizzes WHERE id = ? AND is_deleted = 0`).get(req.params.id);
    if (!quiz) return res.status(404).json({ success: false, message: 'آزمون یافت نشد.' });

    const body = req.body || {};
    const attemptId = body.attemptUuid || generateUuid('att');
    const existingAttempt = db.prepare(`SELECT * FROM quiz_attempts WHERE id = ?`).get(attemptId);
    if (existingAttempt) {
      if (String(existingAttempt.user_id) !== String(req.user.id)) {
        return res.status(403).json({ success: false, message: 'این شناسه تلاش متعلق به کاربر دیگری است.' });
      }
      return res.json(attemptRowToDto(existingAttempt));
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
      req.user.id,
      req.user.national_code,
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
      const nextPoints = Number(req.user.total_points || 0) + 50;
      db.prepare(`UPDATE users SET total_points = ?, version = version + 1, updated_at = ? WHERE id = ?`).run(nextPoints, now, req.user.id);
    }
    appendSyncLog(db, { entityType: 'ATTEMPT', entityUuid: attemptId, operation: 'INSERT', actorUserId: req.user.id, platform, version: 1, updatedAt: now });
    res.json(attemptRowToDto(db.prepare(`SELECT * FROM quiz_attempts WHERE id = ?`).get(attemptId)));
  });

  app.get('/api/users/:id/attempts', authenticateJwt, (req, res) => {
    const targetId = req.params.id;
    if (
      req.user.id !== targetId &&
      req.user.national_code !== targetId &&
      req.user.role !== 'INSTRUCTOR' &&
      req.user.role !== 'ADMIN'
    ) {
      return res.status(403).json({ success: false, message: 'عدم مجوز دسترسی به کارنامه کاربر دیگر.' });
    }
    const rows = db
      .prepare(`SELECT * FROM quiz_attempts WHERE is_deleted = 0 AND (user_id = ? OR user_national_code = ?) ORDER BY completed_at DESC`)
      .all(targetId, targetId);
    res.json(rows.map(attemptRowToDto));
  });

  // ===========================================================================
  // Bidirectional Sync Endpoints (version, pull, idempotent push + 409 Conflict)
  // ===========================================================================
  app.get('/api/sync/version', (_req, res) => {
    res.json({
      serverVersion: getServerVersion(db),
      serverTimestamp: Date.now()
    });
  });

  app.get('/api/sync/pull', (req, res) => {
    const rawSince = req.query.since;
    let since = 0;
    if (rawSince !== undefined && String(rawSince).trim() !== '') {
      const str = String(rawSince).trim();
      if (/^\d+$/.test(str)) {
        since = Number(str);
      } else {
        const parsedMs = Date.parse(str);
        if (Number.isNaN(parsedMs)) {
          return res.status(400).json({
            success: false,
            message: 'پارامتر since نامعتبر است؛ مقدار عددی میلی‌ثانیه یا تاریخ ISO-8601 ارسال کنید.'
          });
        }
        since = parsedMs;
      }
    }
    if (!Number.isFinite(since) || since < 0) {
      return res.status(400).json({ success: false, message: 'پارامتر since باید نامنفی باشد.' });
    }

    const limit = Math.min(Math.max(Number(req.query.limit || 500), 1), 1000);
    const reqUser = extractBearerUser(req);
    if (!reqUser) {
      return res.status(401).json({ success: false, message: 'برای همگام‌سازی وارد حساب خود شوید.' });
    }
    const now = Date.now();

    const categories = db
      .prepare(`SELECT * FROM categories WHERE updated_at > ? ORDER BY priority_order ASC LIMIT ?`)
      .all(since, limit)
      .map((r) => ({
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
    const courses = db
      .prepare(`SELECT * FROM courses WHERE updated_at > ? ORDER BY updated_at ASC LIMIT ?`)
      .all(since, limit)
      .map(courseRowToDto);
    const scenarios = db
      .prepare(`SELECT * FROM scenarios WHERE updated_at > ? ORDER BY updated_at ASC LIMIT ?`)
      .all(since, limit)
      .map(scenarioRowToDto);
    const resources = db
      .prepare(`SELECT * FROM resources WHERE updated_at > ? ORDER BY updated_at ASC LIMIT ?`)
      .all(since, limit)
      .map(resourceRowToDto);
    const quizzes = db
      .prepare(`SELECT * FROM quizzes WHERE updated_at > ? ORDER BY updated_at ASC LIMIT ?`)
      .all(since, limit)
      .map(quizRowToDto);
    const centres = db
      .prepare(`SELECT * FROM red_crescent_centres WHERE updated_at > ? ORDER BY updated_at ASC LIMIT ?`)
      .all(since, limit)
      .map(centreRowToDto);
    const smsTemplates = db
      .prepare(`SELECT * FROM sms_templates WHERE updated_at > ? ORDER BY updated_at ASC LIMIT ?`)
      .all(since, limit)
      .map(smsRowToDto);
    const attempts = db
      .prepare(
        `SELECT * FROM quiz_attempts WHERE updated_at > ? AND (user_id = ? OR user_national_code = ?) ORDER BY updated_at ASC LIMIT ?`
      )
      .all(since, reqUser.id, reqUser.national_code, limit)
      .map(attemptRowToDto);
    const syncLog = db
      .prepare(
        `SELECT seq, entity_type, entity_uuid, operation, platform, version, updated_at FROM sync_log WHERE updated_at > ? ORDER BY updated_at ASC LIMIT ?`
      )
      .all(since, limit)
      .map((r) => ({
        seq: Number(r.seq),
        entityType: r.entity_type,
        entityUuid: r.entity_uuid,
        operation: r.operation,
        platform: r.platform,
        version: Number(r.version),
        updatedAt: Number(r.updated_at)
      }));

    const allTimestamps = [
      ...categories,
      ...courses,
      ...scenarios,
      ...resources,
      ...quizzes,
      ...centres,
      ...smsTemplates,
      ...attempts
    ].map((item) => Number(item.updatedAt || 0));

    const totalChanges =
      categories.length +
      courses.length +
      scenarios.length +
      resources.length +
      quizzes.length +
      centres.length +
      smsTemplates.length +
      attempts.length;

    const nextSince = allTimestamps.length > 0 ? Math.max(...allTimestamps) : since;

    res.json({
      sinceTimestamp: since,
      nextSince,
      totalChanges,
      serverTimestamp: now,
      serverVersion: getServerVersion(db),
      categories,
      courses,
      scenarios,
      resources,
      quizzes,
      centres,
      smsTemplates,
      attempts,
      syncLog
    });
  });

  app.post('/api/sync/push', authenticateJwt, (req, res) => {
    const user = req.user;
    const body = req.body || {};
    const requestId = String(body.requestId || req.headers['x-request-id'] || '').trim();
    if (!requestId) {
      return res.status(400).json({ success: false, message: 'شناسه یکتا (requestId) الزامی است.' });
    }

    const cachedIdemp = db.prepare(`SELECT response_json FROM idempotency_keys WHERE request_id = ?`).get(requestId);
    if (cachedIdemp) {
      return res.status(200).type('application/json').send(cachedIdemp.response_json);
    }

    const changes = Array.isArray(body.changes) ? body.changes : [];
    const platform = body.clientPlatform === 'WEB' ? 'WEB' : 'ANDROID';
    const applied = [];
    const conflicts = [];
    const now = Date.now();
    const isInstructor = user.role === 'INSTRUCTOR' || user.role === 'ADMIN';

    for (const ch of changes) {
      const payload = typeof ch.payloadJson === 'string' ? JSON.parse(ch.payloadJson || '{}') : (ch.payload || {});
      const uuid = ch.uuid || payload.id;
      const clientVer = Number(ch.version || 1);
      const op = ch.operationType || 'UPDATE';

      if (['COURSE', 'SCENARIO', 'RESOURCE', 'QUIZ', 'CENTRE'].includes(ch.entityType) && !isInstructor) {
        return res.status(403).json({
          success: false,
          message: `کاربر با نقش ${user.role} مجاز به ویرایش ${ch.entityType} نیست.`
        });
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
      return res.status(409).json(respBody);
    }

    db.prepare(`INSERT OR IGNORE INTO idempotency_keys (request_id, user_id, response_json, created_at) VALUES (?, ?, ?, ?)`)
      .run(requestId, user.id, JSON.stringify(respBody), now);

    return res.status(conflicts.length > 0 ? 409 : 200).json(respBody);
  });

  // ===========================================================================
  // File Metadata, Authenticated Download & Static Serving from STORAGE_DIR
  // ===========================================================================
  app.get('/api/files/:id/metadata', (req, res) => {
    const fileId = req.params.id;
    const resRow = db.prepare(`SELECT * FROM resources WHERE (file_id = ? OR id = ?) AND is_deleted = 0`).get(fileId, fileId);
    if (!resRow) return res.status(404).json({ success: false, message: 'فایل درخواستی یافت نشد.' });
    const signed = signDownloadJwt(resRow.file_id);
    res.json({
      fileId: resRow.file_id,
      fileName: resRow.file_name,
      mimeType: resRow.mime_type,
      sizeBytes: Number(resRow.size_bytes),
      checksumSha256: resRow.checksum_sha256,
      downloadUrl: `/api/files/${resRow.file_id}/download?token=${signed}`,
      updatedAt: Number(resRow.updated_at)
    });
  });

  app.get('/api/files/:id/download', (req, res) => {
    const fileId = req.params.id;
    const resRow = db.prepare(`SELECT * FROM resources WHERE (file_id = ? OR id = ?) AND is_deleted = 0`).get(fileId, fileId);
    if (!resRow) return res.status(404).json({ success: false, message: 'فایل یافت نشد.' });

    const bearerUser = extractBearerUser(req);
    const signedToken = req.query.token ? String(req.query.token) : '';
    const hasValidSignedToken = signedToken ? verifyDownloadJwt(signedToken, resRow.file_id) : false;

    if (!bearerUser && !hasValidSignedToken) {
      return res.status(401).json({ success: false, message: 'دسترسی غیرمجاز؛ توکن دانلود معتبر نیست.' });
    }
    if (!resRow.allow_download && (!bearerUser || (bearerUser.role !== 'INSTRUCTOR' && bearerUser.role !== 'ADMIN'))) {
      return res.status(403).json({ success: false, message: 'مجوز دانلود این فایل توسط مربی غیرفعال شده است.' });
    }

    const safeTarget = path.resolve(resolvedStorageDir, resRow.storage_path || '');
    if (!resRow.storage_path || !safeTarget.startsWith(resolvedStorageDir + path.sep) || !fs.existsSync(safeTarget)) {
      return res.status(404).json({ success: false, message: 'فایل فیزیکی روی سرور موجود نیست.' });
    }

    db.prepare(`UPDATE resources SET download_count = download_count + 1 WHERE id = ?`).run(resRow.id);
    res.setHeader('ETag', `"${resRow.checksum_sha256}"`);
    res.setHeader('Content-Type', resRow.mime_type || 'application/octet-stream');
    res.setHeader('Content-Disposition', `attachment; filename="${encodeURIComponent(resRow.file_name)}"`);
    return res.sendFile(safeTarget);
  });

  // Path-confined Express static handler for STORAGE_DIR
  function storageGuardMiddleware(req, res, next) {
    const relPath = decodeURIComponent(req.path || '').replace(/^\/+/, '');
    if (!relPath || relPath.includes('\0') || relPath.includes('..')) {
      return res.status(403).json({ success: false, message: 'مسیر فایل غیرمجاز است.' });
    }
    const targetPath = path.resolve(resolvedStorageDir, relPath);
    if (!targetPath.startsWith(resolvedStorageDir + path.sep)) {
      return res.status(403).json({ success: false, message: 'دسترسی خارج از STORAGE_DIR مجاز نیست.' });
    }
    const resRow = db
      .prepare(`SELECT file_id, allow_download FROM resources WHERE storage_path = ? AND is_deleted = 0 LIMIT 1`)
      .get(path.basename(targetPath));
    if (resRow && !resRow.allow_download) {
      const bearerUser = extractBearerUser(req);
      const signedToken = req.query.token ? String(req.query.token) : '';
      const isInstructor = bearerUser && (bearerUser.role === 'INSTRUCTOR' || bearerUser.role === 'ADMIN');
      if (!isInstructor && !(signedToken && verifyDownloadJwt(signedToken, resRow.file_id))) {
        return res.status(403).json({ success: false, message: 'مجوز دانلود این فایل محدود شده است.' });
      }
    }
    next();
  }

  const staticStorageOpts = { dotfiles: 'deny', fallthrough: false, maxAge: '1d' };
  app.use('/storage/resources', storageGuardMiddleware, express.static(resolvedStorageDir, staticStorageOpts));
  app.use('/storage', storageGuardMiddleware, express.static(resolvedStorageDir, staticStorageOpts));

  // Unmatched /api/* routes return JSON 404
  app.use('/api', (_req, res) => {
    res.status(404).json({ success: false, message: 'مسیر سرویس API یافت نشد.' });
  });

  // Serve Web App (app.mt-dev.ir) static files & SPA fallback
  if (fs.existsSync(resolvedWebAppDir)) {
    app.use(express.static(resolvedWebAppDir, { index: 'index.html' }));
    app.use((req, res, next) => {
      if (req.method !== 'GET') return next();
      const indexHtml = path.join(resolvedWebAppDir, 'index.html');
      if (fs.existsSync(indexHtml)) {
        return res.sendFile(indexHtml);
      }
      return next();
    });
  }

  // Centralized Express production error handler
  app.use((err, req, res, _next) => {
    if (err instanceof multer.MulterError && err.code === 'LIMIT_FILE_SIZE') {
      return res.status(413).json({ success: false, message: 'حجم فایل بیشتر از سقف مجاز ۲۵ مگابایت است.' });
    }
    if (err?.type === 'entity.parse.failed' || err instanceof SyntaxError) {
      return res.status(400).json({ success: false, message: 'ساختار JSON درخواست نامعتبر است.' });
    }
    logEvent('error', 'unhandled_express_error', {
      method: req.method,
      path: req.path,
      error: err?.message || 'Unknown error'
    });
    const status = Number(err?.status || err?.statusCode || 500);
    return res.status(status).json({
      success: false,
      message: status >= 500 ? 'خطای داخلی سرور رخ داد.' : (err?.message || 'درخواست نامعتبر است.')
    });
  });

  return { app, db, storageDir: resolvedStorageDir };
}

// Direct server startup (`node server.js` or cPanel Phusion Passenger)
if (process.argv[1] && path.resolve(process.argv[1]) === __filename) {
  const port = Number(process.env.PORT || 3000);
  const host = process.env.HOST || '0.0.0.0';
  const { app, db, storageDir } = createExpressServer();
  const server = app.listen(port, host, () => {
    logEvent('info', 'server_started', {
      url: `http://${host}:${port}`,
      storageDir,
      nodeEnv: process.env.NODE_ENV || 'development'
    });
  });

  const shutdown = (signal) => {
    logEvent('info', 'server_shutting_down', { signal });
    server.close(() => {
      try {
        db.close();
      } catch {
        // Ignore db close error on shutdown
      }
      process.exit(0);
    });
  };

  process.on('SIGINT', () => shutdown('SIGINT'));
  process.on('SIGTERM', () => shutdown('SIGTERM'));
}
