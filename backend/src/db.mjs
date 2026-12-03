import { DatabaseSync } from 'node:sqlite';
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';

export function createDatabase(dbPath) {
  const dir = path.dirname(dbPath);
  if (dbPath !== ':memory:' && !fs.existsSync(dir)) {
    fs.mkdirSync(dir, { recursive: true });
  }
  const db = new DatabaseSync(dbPath);
  db.exec('PRAGMA journal_mode = WAL;');
  db.exec('PRAGMA foreign_keys = ON;');

  db.exec(`
    CREATE TABLE IF NOT EXISTS users (
      id TEXT PRIMARY KEY,
      national_code TEXT NOT NULL UNIQUE,
      mobile_number TEXT NOT NULL UNIQUE,
      password_hash TEXT,
      full_name TEXT NOT NULL,
      birth_place TEXT NOT NULL DEFAULT 'تهران',
      activity_province TEXT NOT NULL DEFAULT 'تهران',
      role TEXT NOT NULL DEFAULT 'STUDENT',
      license_id TEXT DEFAULT '',
      blood_group TEXT NOT NULL DEFAULT 'نامشخص',
      emergency_contact TEXT NOT NULL DEFAULT '',
      special_notes TEXT NOT NULL DEFAULT '',
      total_points INTEGER NOT NULL DEFAULT 0,
      unlocked_badges_json TEXT NOT NULL DEFAULT '[]',
      completed_lessons_json TEXT NOT NULL DEFAULT '[]',
      version INTEGER NOT NULL DEFAULT 1,
      is_deleted INTEGER NOT NULL DEFAULT 0,
      created_at INTEGER NOT NULL,
      updated_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS refresh_tokens (
      token_hash TEXT PRIMARY KEY,
      user_id TEXT NOT NULL,
      expires_at INTEGER NOT NULL,
      revoked INTEGER NOT NULL DEFAULT 0,
      created_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS categories (
      id TEXT PRIMARY KEY,
      title TEXT NOT NULL,
      description TEXT NOT NULL DEFAULT '',
      icon_name TEXT NOT NULL DEFAULT 'kit',
      priority_order INTEGER NOT NULL DEFAULT 0,
      is_emergency_critical INTEGER NOT NULL DEFAULT 0,
      version INTEGER NOT NULL DEFAULT 1,
      is_deleted INTEGER NOT NULL DEFAULT 0,
      updated_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS courses (
      id TEXT PRIMARY KEY,
      uuid TEXT NOT NULL UNIQUE,
      title TEXT NOT NULL,
      short_desc TEXT NOT NULL,
      category TEXT NOT NULL,
      icon_name TEXT NOT NULL DEFAULT 'med',
      points INTEGER NOT NULL DEFAULT 50,
      overview TEXT NOT NULL,
      steps_json TEXT NOT NULL DEFAULT '[]',
      dos_json TEXT NOT NULL DEFAULT '[]',
      donts_json TEXT NOT NULL DEFAULT '[]',
      emergency_tips_json TEXT NOT NULL DEFAULT '[]',
      image_url TEXT,
      video_url TEXT,
      version INTEGER NOT NULL DEFAULT 1,
      is_deleted INTEGER NOT NULL DEFAULT 0,
      created_at INTEGER NOT NULL,
      updated_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS scenarios (
      id TEXT PRIMARY KEY,
      uuid TEXT NOT NULL UNIQUE,
      title TEXT NOT NULL,
      subtitle TEXT NOT NULL,
      target_group TEXT NOT NULL,
      icon_name TEXT NOT NULL,
      severity TEXT NOT NULL DEFAULT 'CRITICAL',
      priority_action TEXT NOT NULL,
      overview TEXT NOT NULL,
      steps_json TEXT NOT NULL DEFAULT '[]',
      warning_notes_json TEXT NOT NULL DEFAULT '[]',
      call_number TEXT NOT NULL DEFAULT '112',
      category TEXT NOT NULL DEFAULT 'فوریت حیاتی',
      version INTEGER NOT NULL DEFAULT 1,
      is_deleted INTEGER NOT NULL DEFAULT 0,
      created_at INTEGER NOT NULL,
      updated_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS quizzes (
      id TEXT PRIMARY KEY,
      uuid TEXT NOT NULL UNIQUE,
      instructor_id TEXT NOT NULL DEFAULT '',
      instructor_name TEXT NOT NULL DEFAULT '',
      instructor_province TEXT NOT NULL DEFAULT 'تهران',
      scope TEXT NOT NULL DEFAULT 'NATIONWIDE',
      title TEXT NOT NULL,
      description TEXT NOT NULL DEFAULT '',
      category TEXT NOT NULL DEFAULT 'تخصصی',
      time_limit_minutes INTEGER NOT NULL DEFAULT 15,
      pass_threshold INTEGER NOT NULL DEFAULT 60,
      questions_json TEXT NOT NULL DEFAULT '[]',
      is_active INTEGER NOT NULL DEFAULT 1,
      is_premium INTEGER NOT NULL DEFAULT 0,
      price_rials INTEGER NOT NULL DEFAULT 0,
      version INTEGER NOT NULL DEFAULT 1,
      is_deleted INTEGER NOT NULL DEFAULT 0,
      created_at INTEGER NOT NULL,
      updated_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS quiz_attempts (
      id TEXT PRIMARY KEY,
      exam_id TEXT NOT NULL,
      exam_title TEXT NOT NULL,
      user_id TEXT NOT NULL,
      user_national_code TEXT NOT NULL,
      score_percentage INTEGER NOT NULL,
      correct_count INTEGER NOT NULL,
      total_count INTEGER NOT NULL,
      passed INTEGER NOT NULL,
      answers_json TEXT NOT NULL DEFAULT '{}',
      platform TEXT NOT NULL DEFAULT 'WEB',
      completed_at INTEGER NOT NULL,
      version INTEGER NOT NULL DEFAULT 1,
      is_deleted INTEGER NOT NULL DEFAULT 0,
      updated_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS resources (
      id TEXT PRIMARY KEY,
      uuid TEXT NOT NULL UNIQUE,
      file_id TEXT NOT NULL,
      instructor_national_code TEXT NOT NULL,
      instructor_name TEXT NOT NULL,
      province TEXT NOT NULL,
      scope TEXT NOT NULL DEFAULT 'PROVINCIAL',
      title TEXT NOT NULL,
      description TEXT NOT NULL,
      file_type TEXT NOT NULL,
      file_name TEXT NOT NULL,
      mime_type TEXT NOT NULL DEFAULT 'application/octet-stream',
      size_bytes INTEGER NOT NULL DEFAULT 0,
      file_size TEXT NOT NULL DEFAULT '0 KB',
      storage_path TEXT NOT NULL DEFAULT '',
      file_url TEXT NOT NULL DEFAULT '',
      checksum_sha256 TEXT NOT NULL DEFAULT '',
      allow_download INTEGER NOT NULL DEFAULT 1,
      download_count INTEGER NOT NULL DEFAULT 0,
      upload_date TEXT NOT NULL,
      version INTEGER NOT NULL DEFAULT 1,
      is_deleted INTEGER NOT NULL DEFAULT 0,
      created_at INTEGER NOT NULL,
      updated_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS red_crescent_centres (
      id TEXT PRIMARY KEY,
      uuid TEXT NOT NULL UNIQUE,
      province TEXT NOT NULL,
      city TEXT NOT NULL,
      title TEXT NOT NULL,
      address TEXT NOT NULL,
      phone TEXT NOT NULL,
      is_24h INTEGER NOT NULL DEFAULT 1,
      latitude REAL NOT NULL,
      longitude REAL NOT NULL,
      emergency_type TEXT NOT NULL,
      added_by_instructor_code TEXT NOT NULL DEFAULT '',
      version INTEGER NOT NULL DEFAULT 1,
      is_deleted INTEGER NOT NULL DEFAULT 0,
      created_at INTEGER NOT NULL,
      updated_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS sms_templates (
      id TEXT PRIMARY KEY,
      uuid TEXT NOT NULL UNIQUE,
      title TEXT NOT NULL,
      category TEXT NOT NULL,
      severity TEXT NOT NULL DEFAULT 'CRITICAL',
      message_body TEXT NOT NULL,
      victim_status_hint TEXT NOT NULL DEFAULT '۱ مصدوم',
      target_number TEXT NOT NULL DEFAULT '112',
      is_custom INTEGER NOT NULL DEFAULT 0,
      usage_count INTEGER NOT NULL DEFAULT 0,
      version INTEGER NOT NULL DEFAULT 1,
      is_deleted INTEGER NOT NULL DEFAULT 0,
      updated_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS sync_log (
      seq INTEGER PRIMARY KEY AUTOINCREMENT,
      entity_type TEXT NOT NULL,
      entity_uuid TEXT NOT NULL,
      operation TEXT NOT NULL,
      actor_user_id TEXT NOT NULL DEFAULT '',
      platform TEXT NOT NULL DEFAULT 'SYSTEM',
      version INTEGER NOT NULL DEFAULT 1,
      updated_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS idempotency_keys (
      request_id TEXT PRIMARY KEY,
      user_id TEXT NOT NULL,
      response_json TEXT NOT NULL,
      created_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS server_meta (
      key TEXT PRIMARY KEY,
      value TEXT NOT NULL
    );
  `);

  seedInitialContent(db);
  return db;
}

export function bumpServerVersion(db) {
  const row = db.prepare(`SELECT value FROM server_meta WHERE key = 'server_version'`).get();
  const next = (row ? Number(row.value) : 0) + 1;
  db.prepare(`INSERT INTO server_meta(key, value) VALUES ('server_version', ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value`)
    .run(String(next));
  return next;
}

export function getServerVersion(db) {
  const row = db.prepare(`SELECT value FROM server_meta WHERE key = 'server_version'`).get();
  return row ? Number(row.value) : 1;
}

export function appendSyncLog(db, { entityType, entityUuid, operation, actorUserId = '', platform = 'SYSTEM', version = 1, updatedAt = Date.now() }) {
  db.prepare(
    `INSERT INTO sync_log (entity_type, entity_uuid, operation, actor_user_id, platform, version, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?)`
  ).run(entityType, entityUuid, operation, actorUserId, platform, version, updatedAt);
  return bumpServerVersion(db);
}

function seedInitialContent(db) {
  const existingMeta = db.prepare(`SELECT value FROM server_meta WHERE key = 'seeded_v2'`).get();
  if (existingMeta) return;

  const now = 1700000000000;

  const categories = [
    ['cat_cpr', 'احیای قلبی و تنفسی', 'توقف تنفس، ایست قلبی و عملیات احیای پایه (CPR)', 'cpr', 1, 1],
    ['cat_airway', 'انسداد تنفسی', 'خفگی بزرگسالان و نوزادان، مانور هایملیک و باز کردن راه هوایی', 'choking', 2, 1],
    ['cat_bleeding', 'تروما و خونریزی', 'مهار خونریزی شدید، پانسمان فشاری و بستن تورنیکه', 'bleeding', 3, 1],
    ['cat_unconscious', 'بیهوشی و ریکاوری', 'بررسی هوشیاری، وضعیت بهبودی و پایش تنفس', 'unconscious', 4, 1],
    ['cat_burns', 'سوختگی و حوادث حرارتی', 'سوختگی حرارتی و شیمیایی، گرمازدگی و سرمازدگی', 'burns', 5, 0],
    ['cat_fracture', 'تروما و شکستگی', 'بی‌حرکت‌سازی مفصل، آتل‌بندی ایمن و آسیب‌های اسکلتی', 'fracture', 6, 0],
    ['cat_poisoning', 'فوریت‌های مسمومیت', 'مسمومیت خوراکی، گاز مونوکسید کربن و گزش‌ها', 'poisoning', 7, 0],
    ['cat_preparedness', 'تجهیزات و آمادگی', 'اقلام کیت کمک‌های اولیه و آمادگی خانوادگی', 'kit', 8, 0]
  ];
  const insertCat = db.prepare(
    `INSERT OR IGNORE INTO categories (id, title, description, icon_name, priority_order, is_emergency_critical, version, is_deleted, updated_at) VALUES (?, ?, ?, ?, ?, ?, 1, 0, ?)`
  );
  for (const c of categories) {
    insertCat.run(...c, now);
  }

  const courses = [
    {
      id: 'cpr_topic',
      title: 'احیای قلبی ریوی (CPR)',
      shortDesc: 'آموزش گام‌به‌گام نجات جان مصدوم در ایست قلبی و تنفسی',
      category: 'احیای قلبی و تنفسی',
      iconName: 'cpr',
      points: 100,
      overview: 'عملیات احیای قلبی ریوی (CPR) جریان خون و اکسیژن به مغز و قلب را تا رسیدن اورژانس حفظ می‌کند.',
      steps: [
        'ایمنی صحنه را بررسی کنید و هوشیاری مصدوم را با صدای بلند بسنجید.',
        'فوراً با ۱۱۵ یا ۱۱۲ تماس بگیرید و گوشی را روی بلندگو قرار دهید.',
        'پاشنه دست را در مرکز جناغ سینه بگذارید و با عمق ۵ تا ۶ سانتی‌متر و سرعت ۱۰۰ تا ۱۲۰ در دقیقه فشار دهید.',
        'پس از هر ۳۰ ماساژ، راه هوایی را باز کرده و ۲ تنفس نجات‌بخش ۱ ثانیه‌ای بدهید.'
      ],
      dos: ['شروع سریع ماساژ قلبی روی سطح سفت', 'اجازه بازگشت کامل قفسه سینه پس از هر فشار'],
      donts: ['تاخیر در تماس با اورژانس', 'خم کردن آرنج‌ها هنگام ماساژ'],
      emergencyTips: ['ریتم استاندارد ۱۱۰ ضربه در دقیقه است؛ در صورت در دسترس بودن از دستگاه AED استفاده کنید.']
    },
    {
      id: 'choking_topic',
      title: 'رفع خفگی و مانور هایملیک',
      shortDesc: 'مدیریت انسداد کامل راه هوایی در بزرگسالان، کودکان و نوزادان',
      category: 'انسداد تنفسی',
      iconName: 'choking',
      points: 80,
      overview: 'در انسداد کامل، مصدوم قادر به صحبت کردن، سرفه مؤثر یا تنفس نیست و نیاز به مداخله فوری دارد.',
      steps: [
        'علائم خفگی کامل را تایید کنید (علامت گرفتن گلو با دو دست).',
        '۵ ضربه محکم با پاشنه دست بین دو کتف مصدوم وارد کنید.',
        '۵ فشار شکمی سریع (مانور هایملیک) بالای ناف و زیر جناغ سینه به سمت داخل و بالا انجام دهید.',
        'در صورت بیهوشی مصدوم، فوراً CPR را شروع کنید.'
      ],
      dos: ['تناوب ۵ ضربه بین کتف و ۵ فشار شکمی'],
      donts: ['فشار شکمی برای نوزادان زیر یک سال ممنوع است'],
      emergencyTips: ['برای نوزاد زیر یک سال: ۵ ضربه بین کتف روی ساعد و سپس ۵ فشار قفسه سینه.']
    },
    {
      id: 'bleeding_topic',
      title: 'مهار خونریزی شدید و شوک',
      shortDesc: 'پانسمان فشاری استاندارد و کاربرد صحیح تورنیکه (شریان‌بند)',
      category: 'تروما و خونریزی',
      iconName: 'bleeding',
      points: 80,
      overview: 'کنترل فوری خونریزی‌های سرخرگی و جلوگیری از شوک هیپوولمیک از اولویت‌های حیاتی صحنه حادثه است.',
      steps: [
        'دستکش بپوشید و با گاز استریل یا پارچه تمیز فشار مستقیم و پیوسته روی زخم وارد کنید.',
        'در صورت آغشته شدن گاز اول، آن را برندارید و لایه جدید روی آن ببندید.',
        'در خونریزی مرگبار اندام که با فشار کنترل نمی‌شود، تورنیکه را ۵ تا ۷ سانتی‌متر بالاتر از زخم ببندید.'
      ],
      dos: ['ثبت دقیق زمان بستن تورنیکه', 'گرم نگه داشتن مصدوم برای پیشگیری از شوک'],
      donts: ['خارج کردن جسم فرورفته در زخم اکیداً ممنوع است'],
      emergencyTips: ['بلافاصله پس از کنترل اولیه خونریزی، با ۱۱۵ یا ۱۱۲ تماس بگیرید.']
    },
    {
      id: 'burns_topic',
      title: 'مراقبت‌های اورژانسی سوختگی',
      shortDesc: 'خنک‌سازی صحیح با آب جاری و پانسمان غیراستحکاکی',
      category: 'سوختگی و حوادث حرارتی',
      iconName: 'burns',
      points: 60,
      overview: 'اقدام صحیح در دقایق اولیه سوختگی عمق آسیب بافتی و خطر عفونت را به شدت کاهش می‌دهد.',
      steps: [
        'محل سوختگی را ۱۰ تا ۲۰ دقیقه زیر آب خنک و ملایم شیر قرار دهید.',
        'قبل از شروع تورم، ساعت، انگشتر و لباس‌های غیرچسبیده را خارج کنید.',
        'روی سوختگی را با گاز استریل مرطوب یا سلفون تمیز بپوشانید.'
      ],
      dos: ['استفاده از آب خنک معمولی (نه یخ)'],
      donts: ['ترکاندن تاول‌ها و مالیدن خمیردندان یا روغن ممنوع است'],
      emergencyTips: ['در سوختگی صورت، راه هوایی و سوختگی وسیع فوراً به اورژانس مراجعه کنید.']
    },
    {
      id: 'fracture_topic',
      title: 'شکستگی‌ها و آتل‌بندی ایمن',
      shortDesc: 'اصول بی‌حرکت‌سازی مفصل بالا و پایین و پیشگیری از آسیب عصبی',
      category: 'تروما و شکستگی',
      iconName: 'fracture',
      points: 70,
      overview: 'حرکت دادن عضو شکسته بدون آتل می‌تواند باعث پارگی رگ‌های خونی و آسیب به اعصاب شود.',
      steps: [
        'عضو آسیب‌دیده را در همان وضعیت موجود بی‌حرکت نگه دارید.',
        'یک مفصل بالاتر و یک مفصل پایین‌تر از محل شکستگی را آتل‌بندی کنید.',
        'پس از بستن آتل، رنگ، گرما و نبض انگشتان را بررسی کنید.'
      ],
      dos: ['پر کردن فضاهای خالی زیر آتل با پد نرم'],
      donts: ['هرگز سعی در جا انداختن استخوان شکسته نکنید'],
      emergencyTips: ['در احتمال آسیب ستون فقرات، مصدوم را بدون تخته بک‌برد جابه‌جا نکنید.']
    }
  ];

  const insertCourse = db.prepare(`
    INSERT OR IGNORE INTO courses
    (id, uuid, title, short_desc, category, icon_name, points, overview, steps_json, dos_json, donts_json, emergency_tips_json, version, is_deleted, created_at, updated_at)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 0, ?, ?)
  `);
  for (const c of courses) {
    insertCourse.run(
      c.id,
      c.id,
      c.title,
      c.shortDesc,
      c.category,
      c.iconName,
      c.points,
      c.overview,
      JSON.stringify(c.steps),
      JSON.stringify(c.dos),
      JSON.stringify(c.donts),
      JSON.stringify(c.emergencyTips),
      now,
      now
    );
  }

  const scenarios = [
    {
      id: 'em_choking',
      title: 'خفگی‌ها (انسداد راه هوایی)',
      subtitle: 'اقدامات فوری در انسداد راه تنفس در بزرگسالان و نوزادان',
      targetGroup: 'بزرگسالان، کودکان، نوزادان',
      iconName: 'em_choking',
      severity: 'CRITICAL',
      priorityAction: 'اگر فرد نمی‌تواند صحبت کند یا سرفه مؤثر بزند، بلافاصله ۵ ضربه بین کتف و ۵ فشار شکمی انجام دهید.',
      overview: 'انسداد کامل راه هوایی اورژانس فوری تنفسی است.',
      steps: [
        'علائم را ارزیابی کنید: آیا مصدوم می‌تواند صحبت کند؟',
        '۵ ضربه محکم بین دو کتف با پاشنه دست وارد کنید.',
        '۵ فشار شکمی سریع (مانور هایملیک) بالای ناف انجام دهید.',
        'در صورت بیهوشی مصدوم، تماس با ۱۱۲/۱۱۵ و شروع فوری CPR.'
      ],
      warningNotes: ['برای نوزادان زیر یک سال از فشار شکمی استفاده نکنید.'],
      category: 'انسداد تنفسی'
    },
    {
      id: 'em_unresponsive_abnormal_breathing',
      title: 'تنفس غیر طبیعی یا قطع تنفس (CPR)',
      subtitle: 'عملیات احیای قلبی ریوی و فشردن قفسه سینه با ریتم ۱۱۰ ضربه در دقیقه',
      targetGroup: 'ایست قلبی ناگهانی - شرایط بحرانی',
      iconName: 'em_unresponsive_abnormal_breathing',
      severity: 'CRITICAL',
      priorityAction: 'خس‌خس کردن یا تنفس منقطع تنفس طبیعی نیست! فوراً ماساژ قلبی را آغاز کنید.',
      overview: 'هر ثانیه تاخیر در شروع ماساژ قلبی شانس بقا را کاهش می‌دهد.',
      steps: [
        'ایمنی صحنه و تماس فوری با ۱۱۵ یا ۱۱۲ (روی بلندگو).',
        'قرار دادن پاشنه دست در مرکز قفسه سینه و قفل کردن انگشتان.',
        '۳۰ ماساژ قلبی با سرعت ۱۱۰ در دقیقه و عمق ۵ تا ۶ سانتی‌متر.',
        'دادن ۲ تنفس نجات‌بخش و استفاده از AED در صورت دسترسی.'
      ],
      warningNotes: ['برای حفظ ریتم استاندارد از مترونوم ۱۱۰ BPM برنامه استفاده کنید.'],
      category: 'احیای قلبی و تنفسی'
    },
    {
      id: 'em_severe_bleeding',
      title: 'خونریزی شدید و جهنده',
      subtitle: 'مهار سریع خونریزی با فشار مستقیم، پانسمان فشاری و تورنیکه',
      targetGroup: 'تروما، تصادفات و بریدگی‌های عمیق',
      iconName: 'em_severe_bleeding',
      severity: 'CRITICAL',
      priorityAction: 'فشار مستقیم و پیوسته با گاز استریل اولین و مؤثرترین اقدام نجات‌بخش است.',
      overview: 'کنترل خونریزی سرخرگی قبل از بروز شوک حیاتی است.',
      steps: [
        'فشار مستقیم با دو دست روی محل زخم.',
        'بستن پانسمان فشاری بدون برداشتن گاز قبلی.',
        'بستن تورنیکه ۵ سانتی‌متر بالاتر از زخم در خونریزی مهارنشدنی اندام و ثبت ساعت.'
      ],
      warningNotes: ['هرگز جسم فرورفته در بدن را خارج نکنید.'],
      category: 'تروما و خونریزی'
    },
    {
      id: 'em_unresponsive_breathing',
      title: 'عدم پاسخگویی با تنفس طبیعی',
      subtitle: 'قرار دادن مصدوم در وضعیت بهبودی و ریکاوری (Recovery Position)',
      targetGroup: 'تمام سنین غیر پاسخگو با تنفس سالم',
      iconName: 'em_unresponsive_breathing',
      severity: 'HIGH',
      priorityAction: 'برای جلوگیری از انسداد راه هوایی با زبان یا استفراغ، مصدوم را به پهلو قرار دهید.',
      overview: 'پایش مداوم تنفس تا رسیدن تیم امداد الزامی است.',
      steps: [
        'بررسی پاسخگویی و تنفس به مدت ۱۰ ثانیه.',
        'قرار دادن دست نزدیک با زاویه ۹۰ درجه و دست دورتر زیر گونه.',
        'خم کردن زانوی دورتر و چرخاندن آرام مصدوم به پهلو.'
      ],
      warningNotes: ['در شک به آسیب ستون فقرات مصدوم را تکان ندهید مگر راه هوایی در خطر باشد.'],
      category: 'بیهوشی و ریکاوری'
    }
  ];

  const insertScenario = db.prepare(`
    INSERT OR IGNORE INTO scenarios
    (id, uuid, title, subtitle, target_group, icon_name, severity, priority_action, overview, steps_json, warning_notes_json, call_number, category, version, is_deleted, created_at, updated_at)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '112', ?, 1, 0, ?, ?)
  `);
  for (const s of scenarios) {
    insertScenario.run(
      s.id,
      s.id,
      s.title,
      s.subtitle,
      s.targetGroup,
      s.iconName,
      s.severity,
      s.priorityAction,
      s.overview,
      JSON.stringify(s.steps),
      JSON.stringify(s.warningNotes),
      s.category,
      now,
      now
    );
  }

  const quizzes = [
    {
      id: 'quiz_cpr_standard',
      title: 'آزمون جامع احیای قلبی ریوی (CPR)',
      description: 'ارزیابی دانش استاندارد عملیات احیا و کار با دفیبریلاتور AED',
      category: 'احیای قلبی و تنفسی',
      timeLimitMinutes: 10,
      passThreshold: 60,
      questions: [
        {
          id: 1,
          questionText: 'سرعت استاندارد فشار قفسه سینه (ماساژ قلبی) در بزرگسالان چند بار در دقیقه است؟',
          options: ['۶۰ تا ۸۰ بار', '۱۰۰ تا ۱۲۰ بار', '۱۴۰ تا ۱۶۰ بار', '۴۰ تا ۶۰ بار'],
          correctOptionIndex: 1,
          explanation: 'بر اساس آخرین دستورالعمل‌های احیا، ریتم استاندارد ۱۰۰ تا ۱۲۰ فشار در دقیقه است.'
        },
        {
          id: 2,
          questionText: 'نسبت استاندارد ماساژ قلبی به تنفس نجات‌بخش در بزرگسالان توسط یک امدادگر چیست؟',
          options: ['۱۵ به ۲', '۳۰ به ۲', '۵ به ۱', '۱۰ به ۲'],
          correctOptionIndex: 1,
          explanation: 'چرخه استاندارد در بزرگسالان ۳۰ فشار قفسه سینه و ۲ تنفس نجات‌بخش است.'
        },
        {
          id: 3,
          questionText: 'در مواجهه با فرد بیهوش با تنفس بریده و خس‌خس (Gasping) اولین اقدام چیست؟',
          options: ['قرار دادن در وضعیت بهبودی و صبر کردن', 'تماس با ۱۱۵/۱۱۲ و شروع فوری CPR', 'دادن آب قند', 'پاشیدن آب به صورت'],
          correctOptionIndex: 1,
          explanation: 'تنفس منقطع نشانه ایست قلبی است و نیاز به شروع فوری CPR دارد.'
        }
      ]
    },
    {
      id: 'quiz_bleeding_burns',
      title: 'آزمون مهار خونریزی، شکستگی و سوختگی',
      description: 'ارزیابی اقدامات فوری در تروما، تورنیکه و سوختگی حرارتی',
      category: 'تروما و خونریزی',
      timeLimitMinutes: 10,
      passThreshold: 60,
      questions: [
        {
          id: 1,
          questionText: 'اگر گاز استریل اول روی زخم شدید کاملاً خیس از خون شد، چه باید کرد؟',
          options: ['آن را برداریم و گاز جدید بگذاریم', 'گاز جدید را روی همان گاز قبلی قرار داده و فشار دهیم', 'زخم را با آب داغ بشوییم', 'باند را باز بگذاریم'],
          correctOptionIndex: 1,
          explanation: 'برداشتن پانسمان اول باعث کنده شدن لخته‌های در حال تشکیل و تشدید خونریزی می‌شود.'
        },
        {
          id: 2,
          questionText: 'بهترین اقدام فوری در سوختگی درجه یک و دو حرارتی چیست؟',
          options: ['مالیدن خمیردندان', 'قرار دادن یخ مستقیم', 'شستشو زیر آب خنک جاری ۱۰ تا ۲۰ دقیقه', 'ترکاندن تاول‌ها'],
          correctOptionIndex: 2,
          explanation: 'خنک کردن با آب خنک جاری عمق سوختگی را محدود کرده و درد را کاهش می‌دهد.'
        }
      ]
    }
  ];

  const insertQuiz = db.prepare(`
    INSERT OR IGNORE INTO quizzes
    (id, uuid, instructor_id, instructor_name, instructor_province, scope, title, description, category, time_limit_minutes, pass_threshold, questions_json, is_active, is_premium, price_rials, version, is_deleted, created_at, updated_at)
    VALUES (?, ?, 'system', 'کمیته آموزش جمعیت هلال احمر', 'تهران', 'NATIONWIDE', ?, ?, ?, ?, ?, ?, 1, 0, 0, 1, 0, ?, ?)
  `);
  for (const q of quizzes) {
    insertQuiz.run(q.id, q.id, q.title, q.description, q.category, q.timeLimitMinutes, q.passThreshold, JSON.stringify(q.questions), now, now);
  }

  const centres = [
    ['c_tehran', 'تهران', 'تهران', 'مرکز کنترل و هماهنگی عملیات (EOC) استان تهران', 'تهران، خیابان سپهبد قرنی، بالاتر از طالقانی، نبش کوچه سوسن', '021-88997000', 1, 35.7055, 51.4166, 'ستاد مرکزی فرماندهی و هماهنگی عملیات امداد'],
    ['c_isfahan', 'اصفهان', 'اصفهان', 'جمعیت هلال احمر استان اصفهان - ستاد عملیات نجات', 'اصفهان، خیابان میرداماد، جنب بیمارستان شریعتی', '031-36688888', 1, 32.6546, 51.6680, 'پایگاه امداد و نجات کوهستان و شهری'],
    ['c_khorasan', 'خراسان رضوی', 'مشهد', 'پایگاه امداد و نجات مرکزی هلال احمر مشهد', 'مشهد، بلوار سجاد، چهارراه بزرگمهر', '051-37654000', 1, 36.2972, 59.6067, 'مرکز واکنش سریع امدادی'],
    ['c_fars', 'فارس', 'شیراز', 'مرکز عملیات اضطراری هلال احمر شیراز', 'شیراز، بلوار سیبویه، جنب آرامگاه شاهداعی‌الله', '071-37380000', 1, 29.5918, 52.5837, 'پایگاه نجات جاده‌ای و هوایی'],
    ['c_alborz', 'البرز', 'کرج', 'پایگاه فرماندهی امداد و نجات استان البرز', 'کرج، رجایی‌شهر، خیابان مطهری', '026-34450000', 1, 35.8327, 50.9915, 'پایگاه نجات کوهستان و محور چالوس']
  ];
  const insertCentre = db.prepare(`
    INSERT OR IGNORE INTO red_crescent_centres
    (id, uuid, province, city, title, address, phone, is_24h, latitude, longitude, emergency_type, added_by_instructor_code, version, is_deleted, created_at, updated_at)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'system', 1, 0, ?, ?)
  `);
  for (const ct of centres) {
    insertCentre.run(ct[0], ct[0], ct[1], ct[2], ct[3], ct[4], ct[5], ct[6], ct[7], ct[8], ct[9], now, now);
  }

  const smsTemplates = [
    ['tpl_road_accident', 'تصادف جاده‌ای و مصدوم محبوس', 'ترافیکی', 'CRITICAL', 'تصادف شدید خودرو رخ داده و مصدوم در خودرو محبوس یا دچار آسیب جدی شده است. نیاز فوری به تیم نجات جاده‌ای داریم.', '۱ تا ۲ مصدوم', '112'],
    ['tpl_cardiac_unconscious', 'بیهوشی و ایست قلبی تنفسی', 'پزشکی', 'CRITICAL', 'فرد دچار کاهش هوشیاری ناگهانی و ایست قلبی شده است. در حال انجام CPR و نیازمند اعزام فوری تیم امداد هستیم.', '۱ مصدوم بدحال', '112'],
    ['tpl_mountain_lost', 'گم‌شدن یا مصدومیت در کوهستان', 'کوهستان', 'CRITICAL', 'در مسیر کوهستانی دچار حادثه/مصدومیت شده‌ایم. درخواست اعزام تیم جستجو و نجات کوهستان هلال احمر.', 'نیاز به تیم کوهستان', '112'],
    ['tpl_earthquake_collapse', 'ریزش آوار / زلزله', 'حوادث طبیعی', 'CRITICAL', 'بر اثر زلزله یا ریزش آوار، افراد در محل گرفتار شده‌اند. نیاز فوری به تیم آواربرداری و نجات است.', 'چند مصدوم احتمالی', '112']
  ];
  const insertSms = db.prepare(`
    INSERT OR IGNORE INTO sms_templates
    (id, uuid, title, category, severity, message_body, victim_status_hint, target_number, is_custom, usage_count, version, is_deleted, updated_at)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, 1, 1, 0, ?)
  `);
  for (const tpl of smsTemplates) {
    insertSms.run(tpl[0], tpl[0], ...tpl.slice(1), now);
  }

  db.prepare(`INSERT OR REPLACE INTO server_meta(key, value) VALUES ('server_version', '1')`).run();
  db.prepare(`INSERT OR REPLACE INTO server_meta(key, value) VALUES ('seeded_v2', '1')`).run();
}

export function serializeUserDto(row) {
  if (!row) return null;
  return {
    id: row.id,
    nationalCode: row.national_code,
    mobileNumber: row.mobile_number,
    fullName: row.full_name,
    birthPlace: row.birth_place,
    activityProvince: row.activity_province,
    role: row.role,
    licenseId: row.license_id || null,
    bloodGroup: row.blood_group || 'نامشخص',
    emergencyContact: row.emergency_contact || '',
    specialNotes: row.special_notes || '',
    totalPoints: Number(row.total_points || 0),
    unlockedBadgeIds: safeParseArray(row.unlocked_badges_json),
    completedLessonIds: safeParseArray(row.completed_lessons_json),
    version: Number(row.version || 1),
    updatedAt: Number(row.updated_at || Date.now())
  };
}

export function safeParseArray(raw) {
  try {
    const parsed = JSON.parse(raw || '[]');
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function generateUuid(prefix = '') {
  const id = crypto.randomUUID();
  return prefix ? `${prefix}_${id}` : id;
}
