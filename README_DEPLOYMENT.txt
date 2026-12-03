================================================================================
README_DEPLOYMENT.txt
راهنمای کامل استقرار سامانه یکپارچه کمک‌های اولیه هلال احمر (Helal-Ahmar)
دامنه‌ها: https://mt-dev.ir (API & Storage) | https://app.mt-dev.ir (Web PWA)
ساختار مسیر هاست: /home/mtdir/
================================================================================

ساختار دقیق پوشه‌ها روی هاست (/home/mtdir/):
--------------------------------------------------------------------------------
/home/mtdir/
├── app.mt-dev.ir/              <-- وب‌اپلیکیشن PWA (محتویات web-app/)
├── Helal-Ahmar/                <-- خارج از public_html
│   ├── backend/                <-- فایل‌های Node.js (server.js, package.json, .env, src/, sql/)
│   └── data/                   <-- فایل دیتابیس SQLite (مجوز 750)
├── Helal-storage/
│   └── resources/              <-- فضای ذخیره امن فایل‌های آموزشی (مجوز 750)
└── public_html/
    ├── .htaccess               <-- تنظیم مسیردهی api/ و storage/ روی دامنه اصلی mt-dev.ir
    └── api/                    <-- (جایگزین PHP API در صورت نبود Setup Node.js App در cPanel)


================================================================================
مرحله ۱: ساخت دیتابیس در cPanel و اختصاص کاربر
================================================================================
1. وارد کنترل‌پنل cPanel شوید و بخش **MySQL Databases** را باز کنید.
2. در بخش **Create New Database** یک دیتابیس جدید بسازید، برای مثال:
     `mtdir_Helal_Ahmar`
3. در بخش **MySQL Users -> Add New User** یک کاربر جدید بسازید، برای مثال:
     `mtdir_Helal_usr`
   و یک رمز عبور تصادفی قوی (حداقل ۲۴ کاراکتر) برای آن تعیین کنید.
4. در بخش **Add User To Database** کاربر `mtdir_Helal_usr` و دیتابیس
   `mtdir_Helal_Ahmar` را انتخاب کرده، روی **Add** بزنید و تیک **ALL PRIVILEGES**
   را فعال کرده و ذخیره کنید.
5. وارد **Databases -> phpMyAdmin** شوید:
   - از ستون سمت چپ، دیتابیس `mtdir_Helal_Ahmar` را انتخاب کنید.
   - به تب **Import** بروید و فایل **`backend/sql/schema.mysql.sql`**
     (یا برای دریافت داده‌های اولیه، فایل **`backend/sql/cpanel_init_and_seed.sql`**)
     را انتخاب کرده و روی **Go** کلیک کنید.
   - تمام جداول (`users`, `categories`, `courses`, `scenarios`, `quizzes`,
     `quiz_attempts`, `resources`, `red_crescent_centres`, `sms_templates`,
     `sync_log`, `idempotency_keys`) با کلید اصلی `UUID` (بدون `AUTO_INCREMENT`)
     و کدبندی `utf8mb4_unicode_ci` ایجاد می‌شوند.


================================================================================
مرحله ۲: اعمال تغییرات در فایل .env
================================================================================
1. محتویات پوشه `backend/` را در مسیر `/home/mtdir/Helal-Ahmar/backend/` قرار دهید.
2. در File Manager وارد Settings شوید و تیک **Show Hidden Files** را بزنید.
3. فایل `backend/.env.example` را با نام **`.env`** در مسیر زیر کپی کنید:
     `/home/mtdir/Helal-Ahmar/backend/.env`
4. دو کلید تصادفی ۶۴ کاراکتری مجزا با دستور زیر تولید کنید (در Terminal cPanel یا CMD ویندوز):
     node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"
5. مقادیر فایل `.env` را دقیقاً به شکل زیر تنظیم کرده و مجوز فایل را روی **600** بگذارید:

     NODE_ENV=production
     PORT=3000
     HOST=127.0.0.1

     JWT_SECRET=<کلید_تصادفی_۶۴_کاراکتری_اول>
     FILE_SIGN_SECRET=<کلید_تصادفی_۶۴_کاراکتری_دوم>

     DB_PATH=/home/mtdir/Helal-Ahmar/data/Helal_Ahmar.sqlite
     STORAGE_DIR=/home/mtdir/Helal-storage/resources
     WEB_APP_DIR=/home/mtdir/app.mt-dev.ir

     MYSQL_HOST=127.0.0.1
     MYSQL_PORT=3306
     MYSQL_DATABASE=mtdir_Helal_Ahmar
     MYSQL_USER=mtdir_Helal_usr
     MYSQL_PASSWORD=<رمز_عبور_دیتابیس_MySQL>

   (همین مقدارها را در ویندوز نیز با اجرای `backend/setup_windows.bat` می‌توانید خودکار بسازید.)


================================================================================
مرحله ۳: نحوه نصب وابستگی‌های Node.js با دستور npm install
================================================================================
الف) روی هاست (در بخش Terminal سی‌پنل یا SSH):
   1. پوشه‌های داده و ذخیره‌سازی را خارج از `public_html` بسازید و مجوز `750` بدهید:
        mkdir -p /home/mtdir/Helal-Ahmar/data
        mkdir -p /home/mtdir/Helal-storage/resources
        chmod 750 /home/mtdir/Helal-Ahmar/data /home/mtdir/Helal-storage /home/mtdir/Helal-storage/resources
   2. وارد مسیر بک‌اند شوید و وابستگی‌های تولید (`express`, `cors`, `dotenv`, `jsonwebtoken`, `multer`) را نصب کنید:
        cd /home/mtdir/Helal-Ahmar/backend
        npm install --omit=dev
   3. تست سلامت پروژه را اجرا کنید:
        npm test
   4. اگر در cPanel بخش **Setup Node.js App** فعال است:
      - Node.js version: `22.x`
      - Application mode: `Production`
      - Application root: `Helal-Ahmar/backend`
      - Application URL: `mt-dev.ir`
      - Application startup file: `server.js`
      سپس روی **Run NPM Install** و **Start App** بزنید.

ب) روی ویندوز (در صورت نبود Setup Node.js App یا برای اجرا/تست روی ویندوز):
   1. Node.js 22 LTS را روی ویندوز نصب کنید.
   2. در پوشه `backend\` فایل **`setup_windows.bat`** را اجرا کنید (دستور `npm install --omit=dev`
      و ساخت خودکار `.env` را انجام می‌دهد) و سپس **`start_windows.bat`** را اجرا کنید.
   * توجه: اگر هاست اشتراکی cPanel شما گزینه Node.js ندارد، آپلود کردن `node_modules`
     از ویندوز به‌تنهایی `server.js` را روی Apache اجرا نمی‌کند؛ در این حالت از روش PHP API
     در پوشه `php-api/` مطابق مرحله ۴ (حالت ب) استفاده کنید.


================================================================================
مرحله ۴: تنظیمات نهایی فایل .htaccess برای مسیردهی صحیح به api/
================================================================================
بسته به اینکه سرور شما از Node.js یا PHP API استفاده می‌کند، تنظیم `.htaccess` را اعمال کنید:

حالت الف) اگر سرور Node.js روی پورت 3000 فعال است (Node.js Reverse Proxy):
   در فایل **`/home/mtdir/public_html/.htaccess`** محتوای زیر را قرار دهید:

     RewriteEngine On

     # هدایت اجباری به HTTPS (الزامی برای اندروید ۹+ و PWA)
     RewriteCond %{HTTPS} !=on
     RewriteRule ^ https://%{HTTP_HOST}%{REQUEST_URI} [L,R=301]

     # هدایت درخواست‌های /api/* و /storage/* به سرور Express.js روی پورت 3000
     RewriteCond %{REQUEST_URI} ^/(api|storage)/ [NC]
     RewriteRule ^(.*)$ http://127.0.0.1:3000/$1 [P,L]

حالت ب) اگر "Setup Node.js App" در cPanel موجود نیست (استفاده از نسخه آماده `php-api/`):
   1. محتویات پوشه `php-api/` (`index.php`, `.htaccess`, `config.example.php`, `lib/`)
      را داخل **`/home/mtdir/public_html/api/`** آپلود کنید و `config.example.php` را به
      `config.php` (با مجوز `600` و اطلاعات MySQL مرحله ۱) تغییر نام دهید.
   2. فایل **`/home/mtdir/public_html/api/.htaccess`** به‌صورت خودکار هدر `Authorization`
      را حفظ کرده و تمام مسیرهای `/api/*` را به `index.php` هدایت می‌کند:

        Options -Indexes
        <IfModule mod_authz_core.c>
          CGIPassAuth On
        </IfModule>
        RewriteEngine On
        RewriteCond %{HTTP:Authorization} ^(.*)
        RewriteRule .* - [E=HTTP_AUTHORIZATION:%1]
        <FilesMatch "^(config\.php|config\.example\.php)$">
          Require all denied
        </FilesMatch>
        RewriteCond %{REQUEST_FILENAME} !-f
        RewriteCond %{REQUEST_FILENAME} !-d
        RewriteRule ^(.*)$ index.php [QSA,L]

   3. در فایل **`/home/mtdir/public_html/.htaccess`** نیز قواعد زیر را قرار دهید تا
      HTTPS اجباری شود و مسیر `/storage/resources/*` نیز به `api/index.php` هدایت گردد:

        RewriteEngine On
        RewriteCond %{HTTPS} !=on
        RewriteRule ^ https://%{HTTP_HOST}%{REQUEST_URI} [L,R=301]
        RewriteRule ^storage/(.*)$ /api/index.php [QSA,L]

   4. بررسی نهایی پس از استقرار:
      - سلامت API:       https://mt-dev.ir/api/health  -> {"status":"OK",...}
      - وب‌اپلیکیشن PWA: https://app.mt-dev.ir
================================================================================
