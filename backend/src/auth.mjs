import crypto from 'node:crypto';

const EPHEMERAL_FALLBACK_SECRET = crypto.randomBytes(32).toString('hex');

function getJwtSecret() {
  return process.env.JWT_SECRET && process.env.JWT_SECRET.length >= 16
    ? process.env.JWT_SECRET
    : EPHEMERAL_FALLBACK_SECRET;
}

export function normalizeDigits(input = '') {
  const persian = '۰۱۲۳۴۵۶۷۸۹';
  const arabic = '٠١٢٣٤٥٦٧٨٩';
  let out = '';
  for (const ch of String(input)) {
    const pIdx = persian.indexOf(ch);
    if (pIdx >= 0) {
      out += String(pIdx);
      continue;
    }
    const aIdx = arabic.indexOf(ch);
    if (aIdx >= 0) {
      out += String(aIdx);
      continue;
    }
    if (ch >= '0' && ch <= '9') {
      out += ch;
    }
  }
  return out;
}

export function isValidIranianNationalCode(code) {
  const clean = normalizeDigits(code);
  if (!/^\d{10}$/.test(clean)) return false;
  if (/^(\d)\1{9}$/.test(clean)) return false;
  const check = Number(clean[9]);
  let sum = 0;
  for (let i = 0; i < 9; i++) {
    sum += Number(clean[i]) * (10 - i);
  }
  const rem = sum % 11;
  return rem < 2 ? check === rem : check === 11 - rem;
}

export function isValidIranianMobile(mobile) {
  const clean = normalizeDigits(mobile);
  return /^09\d{9}$/.test(clean);
}

export function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString('hex');
  const derived = crypto.scryptSync(String(password), salt, 64).toString('hex');
  return `${salt}:${derived}`;
}

export function verifyPassword(password, storedHash) {
  if (!storedHash || !storedHash.includes(':')) return false;
  const [salt, keyHex] = storedHash.split(':');
  const derived = crypto.scryptSync(String(password), salt, 64);
  const keyBuf = Buffer.from(keyHex, 'hex');
  if (derived.length !== keyBuf.length) return false;
  return crypto.timingSafeEqual(derived, keyBuf);
}

export function sha256Hex(value) {
  return crypto.createHash('sha256').update(value).digest('hex');
}

function base64UrlEncode(input) {
  return Buffer.from(input)
    .toString('base64')
    .replace(/=/g, '')
    .replace(/\+/g, '-')
    .replace(/\//g, '_');
}

function base64UrlDecode(str) {
  const padded = str + '==='.slice((str.length + 3) % 4);
  return Buffer.from(padded.replace(/-/g, '+').replace(/_/g, '/'), 'base64').toString('utf8');
}

export function signJwt(payload, expiresInSeconds = 3600) {
  const header = { alg: 'HS256', typ: 'JWT' };
  const nowSec = Math.floor(Date.now() / 1000);
  const claims = {
    ...payload,
    iat: nowSec,
    exp: nowSec + expiresInSeconds
  };
  const encodedHeader = base64UrlEncode(JSON.stringify(header));
  const encodedBody = base64UrlEncode(JSON.stringify(claims));
  const data = `${encodedHeader}.${encodedBody}`;
  const sig = base64UrlEncode(
    crypto.createHmac('sha256', getJwtSecret()).update(data).digest()
  );
  return `${data}.${sig}`;
}

export function verifyJwt(token) {
  if (!token || typeof token !== 'string') return null;
  const parts = token.split('.');
  if (parts.length !== 3) return null;
  const [encodedHeader, encodedBody, encodedSig] = parts;
  const data = `${encodedHeader}.${encodedBody}`;
  const expectedSig = base64UrlEncode(
    crypto.createHmac('sha256', getJwtSecret()).update(data).digest()
  );
  const sigBuf = Buffer.from(encodedSig);
  const expBuf = Buffer.from(expectedSig);
  if (sigBuf.length !== expBuf.length || !crypto.timingSafeEqual(sigBuf, expBuf)) {
    return null;
  }
  try {
    const claims = JSON.parse(base64UrlDecode(encodedBody));
    if (claims.exp && Math.floor(Date.now() / 1000) > Number(claims.exp)) {
      return null;
    }
    return claims;
  } catch {
    return null;
  }
}

export function signFileDownloadToken(fileId, ttlSeconds = 300) {
  return signJwt({ sub: fileId, scope: 'file_download' }, ttlSeconds);
}

export function verifyFileDownloadToken(token, expectedFileId) {
  const claims = verifyJwt(token);
  if (!claims) return false;
  return claims.scope === 'file_download' && claims.sub === expectedFileId;
}
