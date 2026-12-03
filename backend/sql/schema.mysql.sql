-- Unified MySQL 8 / MariaDB Schema for Helal Ahmar First-Aid (mt-dev.ir & app.mt-dev.ir)
-- All shared tables and sync_log use stable UUID primary keys (CHAR(36)/VARCHAR(64)) instead of AUTO_INCREMENT.
-- Safe for Iranian cPanel phpMyAdmin: select your database first, then Import this file.

SET NAMES utf8mb4;
SET time_zone = '+00:00';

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

CREATE TABLE IF NOT EXISTS refresh_tokens (
  token_hash CHAR(64) PRIMARY KEY,
  user_id CHAR(36) NOT NULL,
  expires_at_utc BIGINT NOT NULL,
  revoked TINYINT(1) NOT NULL DEFAULT 0,
  created_at_utc BIGINT NOT NULL,
  CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_refresh_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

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
