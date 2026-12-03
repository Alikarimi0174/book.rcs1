# راهنمای جامع راه‌اندازی دیتابیس MySQL و تنظیمات اولیه پروژه در هاست cPanel ایران

این مستند شامل **تمام اسکریپت‌ها، فایل‌های تنظیمات و مراحل دقیق** برای استقرار کامل سامانه یکپارچه هلال احمر (`mt-dev.ir` و `app.mt-dev.ir`) روی هاست اشتراکی یا اختصاصی cPanel ایران است.

---

## بخش اول: فهرست فایل‌های تنظیمات اولیه و اسکریپت‌های آماده

| فایل در مخزن | کاربرد در هاست cPanel |
| --- | --- |
| `backend/sql/cpanel_init_and_seed.sql` | **اسکریپت پیشنهادی phpMyAdmin**: ساخت تمام جداول MySQL + داده‌های اولیه (بدون `CREATE DATABASE` جهت سازگاری با هاست اشتراکی) |
| `backend/sql/schema.mysql.sql` | اسکریپت کامل شامل `CREATE DATABASE` (مناسب VPS یا سرور اختصاصی با دسترسی root) |
| `backend/.env.example` | الگوی متغیرهای محیطی تولید (باید به `backend/.env` کپی و تکمیل شود) |
| `backend/package.json` | تعریف وابستگی‌ها (`express`، `cors`، `dotenv`، `jsonwebtoken`، `multer`) و دستور اجرا |
| `backend/server.js` | فایل اجرایی Express.js (شامل JWT Middleware، اندپوینت‌های Auth/Content/Sync و سرو فایل از `STORAGE_DIR`) |
| `backend/.htaccess.example` | نمونه فایل `.htaccess` برای هدایت مسیر `/api/*` در سرورهای Apache/LiteSpeed |
| `web-app/.htaccess` | فایل `.htaccess` زیردامنه `app.mt-dev.ir` (اجبار HTTPS، تنظیم کش `sw.js` و SPA Fallback) |

---

## بخش دوم: راه‌اندازی گام‌به‌گام دیتابیس MySQL در cPanel

### ۱. ساخت دیتابیس و کاربر در cPanel
1. وارد cPanel شوید و بخش **MySQL Databases** را باز کنید.
2. در قسمت **Create New Database** نام دیتابیس را بسازید (برای مثال: `mtdir_Helal_Ahmar`).
3. در قسمت **MySQL Users -> Add New User** یک نام کاربری و رمز عبور تصادفی قوی (حداقل ۲۴ کاراکتر، ترکیبی از حروف و اعداد) بسازید.
4. در قسمت **Add User To Database** کاربر جدید را به دیتابیس متصل کرده و تیک **ALL PRIVILEGES** را بزنید.

### ۲. ایمپورت اسکریپت اولیه جداول و داده‌ها در phpMyAdmin
1. در cPanel وارد **phpMyAdmin** شوید.
2. از ستون سمت چپ، نام دیتابیس ساخته‌شده (`mtdir_Helal_Ahmar`) را انتخاب کنید.
3. از منوی بالا روی **Import** بزنید، فایل **`backend/sql/schema.mysql.sql`** (یا `cpanel_init_and_seed.sql` برای داده‌های نمونه) را انتخاب کرده و **Go** را بزنید.
4. پس از اجرا مطمئن شوید جداول زیر ایجاد شده‌اند (همگی با کلید اصلی `UUID` بدون `AUTO_INCREMENT`) و Collation تمام آن‌ها `utf8mb4_unicode_ci` است:
   - `users`, `refresh_tokens`
   - `categories`, `courses`, `lessons`, `lesson_steps`
   - `scenarios`, `scenario_steps`
   - `quizzes`, `questions`, `options`, `quiz_attempts`, `answers`
   - `resources`, `red_crescent_centres`, `sms_templates`
   - `sync_log`, `idempotency_keys`

---

## بخش سوم: پیکربندی فایل `.env` و تنظیمات اولیه بک‌اند

1. محتویات پوشه `backend/` را در مسیری **خارج از `public_html`** آپلود کنید:
   `/home/mtdir/Helal-Ahmar/backend/`
2. دو پوشه زیر را با دستور Terminal یا File Manager بسازید و مجوز `750` بدهید:
   ```bash
   mkdir -p /home/mtdir/Helal-storage/resources
   mkdir -p /home/mtdir/Helal-Ahmar/data
   chmod 750 /home/mtdir/Helal-storage /home/mtdir/Helal-storage/resources /home/mtdir/Helal-Ahmar/data
   ```
3. فایل `backend/.env.example` را به `backend/.env` کپی کنید و با مجوز `600` ذخیره نمایید:
   ```ini
   NODE_ENV=production
   PORT=3000
   HOST=127.0.0.1

   # تولید رشته تصادفی با دستور: node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"
   JWT_SECRET=<کلید_۶۴_کاراکتری_۱>
   FILE_SIGN_SECRET=<کلید_۶۴_کاراکتری_۲>

   DB_PATH=/home/mtdir/Helal-Ahmar/data/Helal_Ahmar.sqlite
   STORAGE_DIR=/home/mtdir/Helal-storage/resources
   WEB_APP_DIR=/home/mtdir/app.mt-dev.ir

   MYSQL_HOST=127.0.0.1
   MYSQL_PORT=3306
   MYSQL_DATABASE=mtdir_Helal_Ahmar
   MYSQL_USER=mtdir_Helal_usr
   MYSQL_PASSWORD=<رمز_دیتابیس_MySQL>
   ```
   ```bash
   chmod 600 /home/mtdir/Helal-Ahmar/backend/.env
   ```

---

## بخش چهارم: نصب وابستگی‌ها و فعال‌سازی Node.js App در cPanel

1. در **Setup Node.js App**:
   - **Node.js version:** `22.x`
   - **Application mode:** `Production`
   - **Application root:** `Helal-Ahmar/backend`
   - **Application URL:** `mt-dev.ir`
   - **Application startup file:** `server.js`
2. روی **Create** بزنید، سپس روی **Run NPM Install** کلیک کنید (یا در Terminal دستور زیر را بزنید):
   ```bash
   cd /home/mtdir/Helal-Ahmar/backend
   npm install --omit=dev
   ```
3. متغیرهای `.env` را در بخش **Environment Variables** پنل Node.js App نیز ثبت کرده و سرویس را **Start** کنید.
4. فایل‌های `web-app/` (شامل `web-app/.htaccess`) را در `/home/mtdir/app.mt-dev.ir/` نگه دارید و گواهی SSL را با **AutoSSL** برای هر دو دامنه فعال نمایید. (در صورت نبود `Setup Node.js App` در هاست، از پوشه `php-api/` در `/home/mtdir/public_html/api/` استفاده کنید.)

---

## بخش پنجم: بررسی همگام‌سازی افزایشی (`GET /api/sync/pull`)

پس از راه‌اندازی، اندپوینت همگام‌سازی افزایشی به شکل زیر کار می‌کند:
- **درخواست نمونه:** `GET https://mt-dev.ir/api/sync/pull?since=1735689600000` (یا تاریخ ISO-8601 مانند `?since=2026-01-01T00:00:00Z`)
- **خروجی استاندارد JSON:**
  - `sinceTimestamp`: زمان مبنای درخواست
  - `nextSince`: جدیدترین `updatedAt` برای درخواست همگام‌سازی بعدی
  - `totalChanges`: تعداد کل رکوردهای تغییریافته بعد از `since`
  - `serverTimestamp` و `serverVersion`
  - آرایه‌های تغییریافته (`categories`, `courses`, `scenarios`, `resources`, `quizzes`, `centres`, `smsTemplates`, `attempts`) شامل حذف‌های نرم (`isDeleted: true`) و `syncLog` تغییرات.
