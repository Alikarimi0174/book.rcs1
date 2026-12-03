-- ============================================================================
-- اسکریپت جامع راه‌اندازی اولیه دیتابیس MySQL / MariaDB در phpMyAdmin (cPanel)
-- ویژه هاستینگ اشتراکی ایران (بدون دستور CREATE DATABASE جهت جلوگیری از خطای سطح دسترسی #1044)
-- پیش‌نیاز: ابتدا در cPanel -> MySQL Databases دیتابیس خود را ساخته، سپس در phpMyAdmin
--           روی نام دیتابیس کلیک کرده و این فایل را در تب Import اجرا کنید.
-- ============================================================================

SET NAMES utf8mb4;
SET time_zone = '+00:00';

-- ۱. جدول کاربران (فراگیر، مربی، مدیر) با کد ملی و موبایل یکتا
CREATE TABLE IF NOT EXISTS users (
  id CHAR(36) PRIMARY KEY,
  national_code VARCHAR(16) NOT NULL UNIQUE,
  mobile_number VARCHAR(20) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NULL,
  full_name VARCHAR(160) NOT NULL,
  birth_place VARCHAR(100) NOT NULL DEFAULT 'تهران',
  activity_province VARCHAR(100) NOT NULL DEFAULT 'تهران',
  role ENUM('STUDENT', 'INSTRUCTOR', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
  license_id VARCHAR(80) NULL,
  blood_group VARCHAR(16) NOT NULL DEFAULT 'نامشخص',
  emergency_contact VARCHAR(32) NOT NULL DEFAULT '',
  special_notes TEXT NOT NULL,
  total_points INT NOT NULL DEFAULT 0,
  unlocked_badges_json JSON NOT NULL,
  completed_lessons_json JSON NOT NULL,
  version INT NOT NULL DEFAULT 1,
  is_deleted TINYINT(1) NOT NULL DEFAULT 0,
  created_at_utc BIGINT NOT NULL,
  updated_at_utc BIGINT NOT NULL,
  INDEX idx_users_updated (updated_at_utc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ۲. توکن‌های تمدید نشست (Refresh Tokens)
CREATE TABLE IF NOT EXISTS refresh_tokens (
  token_hash CHAR(64) PRIMARY KEY,
  user_id CHAR(36) NOT NULL,
  expires_at_utc BIGINT NOT NULL,
  revoked TINYINT(1) NOT NULL DEFAULT 0,
  created_at_utc BIGINT NOT NULL,
  CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_refresh_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ۳. دسته‌بندی موضوعات کمک‌های اولیه
CREATE TABLE IF NOT EXISTS categories (
  id VARCHAR(64) PRIMARY KEY,
  uuid CHAR(36) NOT NULL UNIQUE,
  title VARCHAR(160) NOT NULL,
  description TEXT NOT NULL,
  icon_name VARCHAR(64) NOT NULL DEFAULT 'kit',
  priority_order INT NOT NULL DEFAULT 0,
  is_emergency_critical TINYINT(1) NOT NULL DEFAULT 0,
  version INT NOT NULL DEFAULT 1,
  is_deleted TINYINT(1) NOT NULL DEFAULT 0,
  created_at_utc BIGINT NOT NULL,
  updated_at_utc BIGINT NOT NULL,
  INDEX idx_categories_updated (updated_at_utc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ۴. دوره‌های آموزشی
CREATE TABLE IF NOT EXISTS courses (
  id VARCHAR(64) PRIMARY KEY,
  uuid VARCHAR(64) NOT NULL UNIQUE,
  category_id VARCHAR(64) NOT NULL,
  category_title VARCHAR(160) NOT NULL,
  title VARCHAR(255) NOT NULL,
  short_desc TEXT NOT NULL,
  overview LONGTEXT NOT NULL,
  icon_name VARCHAR(64) NOT NULL DEFAULT 'med',
  points INT NOT NULL DEFAULT 50,
  dos_json JSON NOT NULL,
  donts_json JSON NOT NULL,
  emergency_tips_json JSON NOT NULL,
  image_url VARCHAR(512) NULL,
  video_url VARCHAR(512) NULL,
  created_by_user_id CHAR(36) NULL,
  version INT NOT NULL DEFAULT 1,
  is_deleted TINYINT(1) NOT NULL DEFAULT 0,
  created_at_utc BIGINT NOT NULL,
  updated_at_utc BIGINT NOT NULL,
  INDEX idx_courses_updated (updated_at_utc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS lessons (
  id VARCHAR(64) PRIMARY KEY,
  course_id VARCHAR(64) NOT NULL,
  title VARCHAR(255) NOT NULL,
  summary TEXT NOT NULL,
  sort_order INT NOT NULL DEFAULT 1,
  version INT NOT NULL DEFAULT 1,
  is_deleted TINYINT(1) NOT NULL DEFAULT 0,
  created_at_utc BIGINT NOT NULL,
  updated_at_utc BIGINT NOT NULL,
  CONSTRAINT fk_lessons_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS lesson_steps (
  id VARCHAR(64) PRIMARY KEY,
  lesson_id VARCHAR(64) NOT NULL,
  step_number INT NOT NULL,
  title VARCHAR(255) NOT NULL,
  instruction LONGTEXT NOT NULL,
  caution TEXT NOT NULL,
  CONSTRAINT fk_lesson_steps_lesson FOREIGN KEY (lesson_id) REFERENCES lessons(id) ON DELETE CASCADE,
  UNIQUE KEY uq_lesson_step_order (lesson_id, step_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ۵. سناریوهای اورژانسی و مراحل اقدام سریع
CREATE TABLE IF NOT EXISTS scenarios (
  id VARCHAR(64) PRIMARY KEY,
  uuid VARCHAR(64) NOT NULL UNIQUE,
  category_id VARCHAR(64) NOT NULL,
  category_title VARCHAR(160) NOT NULL,
  title VARCHAR(255) NOT NULL,
  subtitle TEXT NOT NULL,
  target_group VARCHAR(160) NOT NULL,
  icon_name VARCHAR(64) NOT NULL,
  severity ENUM('CRITICAL', 'HIGH', 'MODERATE') NOT NULL DEFAULT 'CRITICAL',
  priority_action TEXT NOT NULL,
  overview LONGTEXT NOT NULL,
  warning_notes_json JSON NOT NULL,
  call_number VARCHAR(16) NOT NULL DEFAULT '112',
  version INT NOT NULL DEFAULT 1,
  is_deleted TINYINT(1) NOT NULL DEFAULT 0,
  created_at_utc BIGINT NOT NULL,
  updated_at_utc BIGINT NOT NULL,
  INDEX idx_scenarios_updated (updated_at_utc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS scenario_steps (
  id VARCHAR(64) PRIMARY KEY,
  scenario_id VARCHAR(64) NOT NULL,
  step_order INT NOT NULL,
  instruction LONGTEXT NOT NULL,
  is_critical TINYINT(1) NOT NULL DEFAULT 0,
  CONSTRAINT fk_scenario_steps_scenario FOREIGN KEY (scenario_id) REFERENCES scenarios(id) ON DELETE CASCADE,
  UNIQUE KEY uq_scenario_step_order (scenario_id, step_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ۶. موتور آزمون و کارنامه مشترک اندروید و وب
CREATE TABLE IF NOT EXISTS quizzes (
  id VARCHAR(64) PRIMARY KEY,
  uuid VARCHAR(64) NOT NULL UNIQUE,
  instructor_id VARCHAR(32) NOT NULL,
  instructor_name VARCHAR(160) NOT NULL,
  instructor_province VARCHAR(100) NOT NULL,
  scope ENUM('PROVINCIAL', 'NATIONWIDE') NOT NULL DEFAULT 'NATIONWIDE',
  title VARCHAR(255) NOT NULL,
  description TEXT NOT NULL,
  category VARCHAR(100) NOT NULL DEFAULT 'تخصصی',
  time_limit_minutes INT NOT NULL DEFAULT 15,
  pass_threshold INT NOT NULL DEFAULT 70,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  is_premium TINYINT(1) NOT NULL DEFAULT 0,
  price_rials BIGINT NOT NULL DEFAULT 0,
  version INT NOT NULL DEFAULT 1,
  is_deleted TINYINT(1) NOT NULL DEFAULT 0,
  created_at_utc BIGINT NOT NULL,
  updated_at_utc BIGINT NOT NULL,
  INDEX idx_quizzes_updated (updated_at_utc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS questions (
  id VARCHAR(64) PRIMARY KEY,
  quiz_id VARCHAR(64) NOT NULL,
  question_order INT NOT NULL,
  question_text TEXT NOT NULL,
  correct_option_index INT NOT NULL DEFAULT 0,
  explanation TEXT NOT NULL,
  CONSTRAINT fk_questions_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS options (
  id VARCHAR(64) PRIMARY KEY,
  question_id VARCHAR(64) NOT NULL,
  option_index INT NOT NULL,
  option_text TEXT NOT NULL,
  CONSTRAINT fk_options_question FOREIGN KEY (question_id) REFERENCES questions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS quiz_attempts (
  id VARCHAR(64) PRIMARY KEY,
  quiz_id VARCHAR(64) NOT NULL,
  quiz_title VARCHAR(255) NOT NULL,
  user_id CHAR(36) NOT NULL,
  user_national_code VARCHAR(16) NOT NULL,
  score_percentage INT NOT NULL,
  correct_count INT NOT NULL,
  total_count INT NOT NULL,
  passed TINYINT(1) NOT NULL DEFAULT 0,
  platform ENUM('ANDROID', 'WEB') NOT NULL DEFAULT 'ANDROID',
  completed_at_utc BIGINT NOT NULL,
  version INT NOT NULL DEFAULT 1,
  is_deleted TINYINT(1) NOT NULL DEFAULT 0,
  updated_at_utc BIGINT NOT NULL,
  INDEX idx_attempts_user (user_national_code, completed_at_utc),
  INDEX idx_attempts_updated (updated_at_utc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS answers (
  id VARCHAR(64) PRIMARY KEY,
  attempt_id VARCHAR(64) NOT NULL,
  question_id VARCHAR(64) NOT NULL,
  selected_option_index INT NOT NULL,
  is_correct TINYINT(1) NOT NULL DEFAULT 0,
  CONSTRAINT fk_answers_attempt FOREIGN KEY (attempt_id) REFERENCES quiz_attempts(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ۷. فایل‌های آموزشی مربیان، پایگاه‌های هلال احمر و پیامک ۱۱۲
CREATE TABLE IF NOT EXISTS resources (
  id VARCHAR(64) PRIMARY KEY,
  uuid VARCHAR(64) NOT NULL UNIQUE,
  file_id VARCHAR(64) NOT NULL,
  instructor_national_code VARCHAR(16) NOT NULL,
  instructor_name VARCHAR(160) NOT NULL,
  province VARCHAR(100) NOT NULL,
  scope ENUM('PROVINCIAL', 'NATIONWIDE') NOT NULL DEFAULT 'PROVINCIAL',
  title VARCHAR(255) NOT NULL,
  description TEXT NOT NULL,
  file_type VARCHAR(32) NOT NULL,
  file_name VARCHAR(255) NOT NULL,
  mime_type VARCHAR(160) NOT NULL,
  size_bytes BIGINT NOT NULL DEFAULT 0,
  file_size_label VARCHAR(40) NOT NULL,
  storage_path VARCHAR(512) NOT NULL DEFAULT '',
  file_url VARCHAR(512) NOT NULL DEFAULT '',
  checksum_sha256 CHAR(64) NOT NULL DEFAULT '',
  allow_download TINYINT(1) NOT NULL DEFAULT 1,
  download_count INT NOT NULL DEFAULT 0,
  upload_date VARCHAR(32) NOT NULL,
  version INT NOT NULL DEFAULT 1,
  is_deleted TINYINT(1) NOT NULL DEFAULT 0,
  created_at_utc BIGINT NOT NULL,
  updated_at_utc BIGINT NOT NULL,
  INDEX idx_resources_updated (updated_at_utc),
  INDEX idx_resources_file (file_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS red_crescent_centres (
  id VARCHAR(64) PRIMARY KEY,
  uuid VARCHAR(64) NOT NULL UNIQUE,
  province VARCHAR(100) NOT NULL,
  city VARCHAR(100) NOT NULL,
  title VARCHAR(255) NOT NULL,
  address TEXT NOT NULL,
  phone VARCHAR(64) NOT NULL,
  is_24h TINYINT(1) NOT NULL DEFAULT 1,
  latitude DOUBLE NOT NULL,
  longitude DOUBLE NOT NULL,
  emergency_type VARCHAR(255) NOT NULL,
  added_by_instructor_code VARCHAR(16) NOT NULL DEFAULT '',
  version INT NOT NULL DEFAULT 1,
  is_deleted TINYINT(1) NOT NULL DEFAULT 0,
  created_at_utc BIGINT NOT NULL,
  updated_at_utc BIGINT NOT NULL,
  INDEX idx_centres_updated (updated_at_utc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sms_templates (
  id VARCHAR(64) PRIMARY KEY,
  uuid VARCHAR(64) NOT NULL UNIQUE,
  title VARCHAR(255) NOT NULL,
  category VARCHAR(100) NOT NULL,
  severity ENUM('CRITICAL', 'HIGH') NOT NULL DEFAULT 'CRITICAL',
  message_body TEXT NOT NULL,
  victim_status_hint VARCHAR(120) NOT NULL,
  target_number VARCHAR(16) NOT NULL DEFAULT '112',
  is_custom TINYINT(1) NOT NULL DEFAULT 0,
  usage_count INT NOT NULL DEFAULT 0,
  version INT NOT NULL DEFAULT 1,
  is_deleted TINYINT(1) NOT NULL DEFAULT 0,
  created_at_utc BIGINT NOT NULL,
  updated_at_utc BIGINT NOT NULL,
  INDEX idx_sms_updated (updated_at_utc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ۸. لاگ تغییرات همگام‌سازی افزایشی (با شناسه UUID بدون Auto-Increment) و کلیدهای Idempotency
CREATE TABLE IF NOT EXISTS sync_log (
  id CHAR(36) PRIMARY KEY,
  entity_type VARCHAR(40) NOT NULL,
  entity_uuid VARCHAR(64) NOT NULL,
  operation ENUM('INSERT', 'UPDATE', 'DELETE') NOT NULL,
  actor_user_id VARCHAR(64) NOT NULL DEFAULT '',
  platform ENUM('ANDROID', 'WEB', 'SYSTEM') NOT NULL DEFAULT 'SYSTEM',
  version INT NOT NULL DEFAULT 1,
  updated_at_utc BIGINT NOT NULL,
  INDEX idx_synclog_updated (updated_at_utc),
  INDEX idx_synclog_entity (entity_type, entity_uuid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS idempotency_keys (
  request_id VARCHAR(64) PRIMARY KEY,
  user_id VARCHAR(64) NOT NULL,
  response_json LONGTEXT NOT NULL,
  created_at_utc BIGINT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- داده‌های اولیه (Seed) برای شروع فوری سامانه بدون تداخل تکراری
-- ============================================================================

INSERT IGNORE INTO categories (id, uuid, title, description, icon_name, priority_order, is_emergency_critical, version, is_deleted, created_at_utc, updated_at_utc) VALUES
  ('cat_cpr', '11111111-1111-4111-8111-000000000001', 'احیای قلبی و تنفسی', 'پروتکل احیای پایه (BLS) و ماساژ قلبی با ریتم ۱۱۰ ضربه در دقیقه', 'cpr', 1, 1, 1, 0, 1735689600000, 1735689600000),
  ('cat_bleeding', '11111111-1111-4111-8111-000000000002', 'کنترل خونریزی و شوک', 'فشار مستقیم، پانسمان فشاری و پیشگیری از شوک هموراژیک', 'bleeding', 2, 1, 1, 0, 1735689600000, 1735689600000),
  ('cat_burns', '11111111-1111-4111-8111-000000000003', 'سوختگی‌ها', 'خنک‌سازی فوری با آب جاری ۱۵ تا ۲۰ دقیقه و پوشش استریل', 'burns', 3, 0, 1, 0, 1735689600000, 1735689600000),
  ('cat_trauma', '11111111-1111-4111-8111-000000000004', 'شکستگی و تروما', 'بی‌حرکت‌سازی مفصل بالا و پایین و کنترل نبض انتهایی', 'fracture', 4, 0, 1, 0, 1735689600000, 1735689600000),
  ('cat_choking', '11111111-1111-4111-8111-000000000005', 'انسداد راه هوایی و خفگی', 'مانور هایملیک و ضربه بین دو کتف در بزرگسال و نوزاد', 'choking', 5, 1, 1, 0, 1735689600000, 1735689600000);

INSERT IGNORE INTO courses (id, uuid, category_id, category_title, title, short_desc, overview, icon_name, points, dos_json, donts_json, emergency_tips_json, version, is_deleted, created_at_utc, updated_at_utc) VALUES
  (
    'crs_bls_cpr',
    'crs_bls_cpr',
    'cat_cpr',
    'احیای قلبی و تنفسی',
    'احیای قلبی ریوی پایه (CPR)',
    'آموزش کامل زنجیره بقا، ۳۰ ماساژ قفسه سینه و ۲ تنفس نجات',
    'در ایست قلبی ناگهانی هر دقیقه تاخیر حدود ۱۰ درصد شانس بقا را کاهش می‌دهد. ایمنی صحنه، تماس با ۱۱۵ و شروع فوری ماساژ با عمق ۵ تا ۶ سانتی‌متر حیاتی است.',
    'cpr',
    100,
    JSON_ARRAY('بررسی امنیت صحنه و هوشیاری مصدوم', 'فشار در مرکز قفسه سینه با بازوان کشیده', 'اجازه بازگشت کامل قفسه سینه پس از هر فشار'),
    JSON_ARRAY('وقفه بیش از ۱۰ ثانیه در ماساژ قلبی', 'فشار بر دنده‌ها یا انتهای جناغ'),
    JSON_ARRAY('ریتم استاندارد: ۱۰۰ تا ۱۲۰ ضربه در دقیقه', 'در نبود مهارت تنفس، CPR فقط با دست ادامه یابد'),
    1, 0, 1735689600000, 1735689600000
  );

INSERT IGNORE INTO scenarios (id, uuid, category_id, category_title, title, subtitle, target_group, icon_name, severity, priority_action, overview, warning_notes_json, call_number, version, is_deleted, created_at_utc, updated_at_utc) VALUES
  (
    'scn_cardiac_arrest',
    'scn_cardiac_arrest',
    'cat_cpr',
    'احیای قلبی و تنفسی',
    'ایست قلبی و تنفسی ناگهانی',
    'عدم پاسخگویی و نبود تنفس طبیعی',
    'بزرگسالان',
    'cpr',
    'CRITICAL',
    'تماس فوری با ۱۱۵ و شروع بلافاصله ۳۰ ماساژ قلبی در مرکز قفسه سینه',
    'مصدوم را روی سطح صاف و سخت به پشت بخوابانید و ماساژ را با ریتم ۱۱۰ ضربه در دقیقه آغاز کنید.',
    JSON_ARRAY('برای بررسی نبض بیش از ۱۰ ثانیه زمان تلف نکنید'),
    '115',
    1, 0, 1735689600000, 1735689600000
  );

INSERT IGNORE INTO red_crescent_centres (id, uuid, province, city, title, address, phone, is_24h, latitude, longitude, emergency_type, version, is_deleted, created_at_utc, updated_at_utc) VALUES
  ('ctr_tehran_hq', 'ctr_tehran_hq', 'تهران', 'تهران', 'مرکز عملیات و شعب هلال احمر تهران', 'خیابان استاد نجات‌اللهی، تقاطع طالقانی', '021-88997000', 1, 35.7022, 51.4148, 'ستاد عملیات و پاسخگویی ۲۴ ساعته', 1, 0, 1735689600000, 1735689600000),
  ('ctr_mashhad_1', 'ctr_mashhad_1', 'خراسان رضوی', 'مشهد', 'پایگاه امداد و نجات هلال احمر مشهد', 'بلوار شهید کلاهدوز، نبش کلاهدوز ۱۰', '051-38424000', 1, 36.2880, 59.5890, 'امداد شهری و جاده‌ای', 1, 0, 1735689600000, 1735689600000);

INSERT IGNORE INTO sms_templates (id, uuid, title, category, severity, message_body, victim_status_hint, target_number, is_custom, usage_count, version, is_deleted, created_at_utc, updated_at_utc) VALUES
  ('tpl_road_112', 'tpl_road_112', 'تصادف جاده‌ای و مصدوم محبوس', 'ترافیکی', 'CRITICAL', 'تصادف شدید جاده‌ای رخ داده و مصدوم نیاز فوری به رهاسازی و امداد ۱۱۲ دارد.', '۱ تا ۲ مصدوم', '112', 0, 0, 1, 0, 1735689600000, 1735689600000),
  ('tpl_cardiac_112', 'tpl_cardiac_112', 'مشکوک به ایست قلبی / بی‌هوشی', 'فوریت پزشکی', 'CRITICAL', 'فرد دچار افت هوشیاری و تنگی نفس/ایست قلبی شده؛ نیاز فوری به اعزام تیم امداد.', '۱ مصدوم', '112', 0, 0, 1, 0, 1735689600000, 1735689600000);
