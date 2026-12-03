# راهنمای استقرار یکپارچه روی هاست ایران (cPanel) و دامنه `mt-dev.ir` / `app.mt-dev.ir`

این سند معماری استقرار سامانه یکپارچه کمک‌های اولیه هلال احمر را برای سرور اصلی (`mt-dev.ir`)، وب‌اپلیکیشن (`app.mt-dev.ir`)، پایگاه‌داده MySQL/MariaDB و فضای ذخیره‌سازی فایل‌ها تشریح می‌کند.

---

## ۱. توپولوژی دامنه‌ها و SSL

| دامنه / زیردامنه | نقش | مسیر سرویس |
| --- | --- | --- |
| `https://mt-dev.ir/api/*` | REST API مشترک و همگام‌سازی | Node.js Application (`backend/src/server.mjs`) |
| `https://mt-dev.ir/storage/resources/*` | فضای ذخیره‌سازی PDF، تصویر، صوت و اسلاید | دایرکتوری خارج از `public_html` با دانلود امضاشده |
| `https://app.mt-dev.ir` | وب‌اپلیکیشن پیش‌رونده (PWA) | پوشه `web-app/` |

> **الزام امنیتی:** گواهینامه **Let's Encrypt / AutoSSL** را در cPanel برای هر دو دامنه `mt-dev.ir` و `app.mt-dev.ir` فعال کنید و ریدایرکت اجباری `HTTP -> HTTPS` را تنظیم نمایید. اندروید ۹+ بدون HTTPS اجازه ارتباط عادی با API را نمی‌دهد.

---

## ۲. راه‌اندازی پایگاه‌داده MySQL / MariaDB در cPanel

1. در بخش **MySQL Databases** یک دیتابیس جدید با نام نمونه `mtdev_hilal` بسازید.
2. یک کاربر دیتابیس تعریف کرده و دسترسی **ALL PRIVILEGES** را به دیتابیس بدهید.
3. وارد **phpMyAdmin** شوید و اسکریپت `backend/sql/schema.mysql.sql` را اجرا (Import) نمایید تا جداول `users`, `categories`, `courses`, `scenarios`, `resources`, `quizzes`, `quiz_attempts`, `red_crescent_centres`, `sms_templates`, `refresh_tokens`, `sync_log`, `idempotency_keys` ساخته شوند.
4. Charset کل جداول باید `utf8mb4_unicode_ci` باشد تا متن فارسی بدون خطا ذخیره شود.

---

## ۳. راه‌اندازی Node.js Backend روی cPanel (Application Manager / Phusion Passenger)

1. فایل‌های پوشه `backend/` و `web-app/` را در مسیر `/home/<cpanel_user>/hilal-ahmar/` آپلود کنید.
2. در cPanel وارد **Setup Node.js App** شوید:
   - **Node.js Version:** `20.x` یا `22.x`
   - **Application Mode:** `Production`
   - **Application Root:** `/home/<cpanel_user>/hilal-ahmar/backend`
   - **Application Startup File:** `src/server.mjs`
3. متغیرهای محیطی (Environment Variables) زیر را در پنل Node.js App تنظیم کنید (هرگز در کد قرار ندهید):
   - `NODE_ENV=production`
   - `PORT=3000`
   - `JWT_SECRET=<کلید تصادفی حداقل ۶۴ کاراکتری>`
   - `FILE_SIGN_SECRET=<کلید تصادفی مجزا برای لینک دانلود امضاشده>`
   - `DB_PATH=/home/<cpanel_user>/hilal-ahmar/data/hilal_ahmar.sqlite` (یا اتصال MySQL در نسخه متصل به درایور `mysql2`)
   - `STORAGE_DIR=/home/<cpanel_user>/hilal-storage/resources`
   - `WEB_APP_DIR=/home/<cpanel_user>/hilal-ahmar/web-app`
4. سرویس را **Start / Restart** کرده و سلامت را با درخواست زیر بررسی نمایید:
   `https://mt-dev.ir/api/health`

---

## ۴. تنظیم زیردامنه `app.mt-dev.ir` و Reverse Proxy

### روش الف: Nginx / Apache Reverse Proxy (پیشنهادی)
در تنظیمات VirtualHost یا `.htaccess` برای `mt-dev.ir`:
- درخواست‌های `/api/*` را به پورت سرویس Node.js (`127.0.0.1:3000`) هدایت کنید.
- برای `app.mt-dev.ir` فایل‌های ایستا (`index.html`, `styles.css`, `app.js`, `manifest.webmanifest`, `sw.js`, `icon.svg`) از `web-app/` سرو شوند و `sw.js` با هدر `Cache-Control: no-cache` ارسال شود تا آپدیت PWA سریع اعمال شود.

### هدرهای CORS
در `backend/src/server.mjs` لیست دامنه‌های مجاز فقط به دامنه‌های رسمی زیر محدود شده است:
- `https://app.mt-dev.ir`
- `https://mt-dev.ir`
- `https://www.mt-dev.ir`

---

## ۵. یکپارچه‌سازی با ArvanCloud CDN و فضای ابری برای فایل‌های حجیم

برای جلوگیری از پر شدن پهنای باند هاست اشتراکی هنگام پخش ویدئوهای آموزشی (احیا، آتل‌بندی، رهاسازی):
1. یک Bucket در **فضای ابری آروان‌کلود (ArvanCloud Object Storage)** بسازید.
2. فایل‌های ویدئویی MP4 و صوتی حجیم را در باکت آپلود کرده و لینک CDN (`https://cdn.mt-dev.ir/...`) را در فیلد `video_url` دوره یا فایل کلاسی ثبت کنید.
3. فایل‌های سبک‌تر (PDF، جزوه‌ها و فایل‌های آزمون مربیان) مستقیماً روی هاست `mt-dev.ir` ذخیره شده و از طریق `/api/files/{fileId}/metadata` (با چک‌سام SHA-256) و `/api/files/{fileId}/download?token=...` در اپلیکیشن اندروید و وب دانلود می‌شوند.

---

## ۶. بکاپ‌گیری خودکار (Cron Job در cPanel)

یک Cron Job روزانه در ساعت ۳ بامداد تعریف کنید:
```bash
mysqldump -u mtdev_user -p"$DB_PASS" mtdev_hilal | gzip > /home/<cpanel_user>/backups/hilal_$(date +\%F).sql.gz
tar -czf /home/<cpanel_user>/backups/storage_$(date +\%F).tar.gz /home/<cpanel_user>/hilal-storage/resources
```

---

## ۷. همگام‌سازی با اپلیکیشن اندروید

اپلیکیشن اندروید از پیش به نشانی‌های زیر متصل شده است:
- `BASE_URL = https://mt-dev.ir/api/`
- `WEBSITE_URL = https://app.mt-dev.ir`
- `STORAGE_BASE_URL = https://mt-dev.ir/storage/resources/`

توکن‌های JWT در اندروید داخل `AndroidKeyStore` (کلاس `SecureTokenStorage`) نگهداری شده و هر زمان کاربر وارد شبکه شود، `WorkManager` (`SyncWorker`) به صورت خودکار و افزایشی با سرور همگام‌سازی می‌شود.
