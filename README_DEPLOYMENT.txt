================================================================================
README_DEPLOYMENT.txt
Hilal Ahmar First-Aid Express.js Backend — Iranian cPanel Deployment Guide
Domains: https://mt-dev.ir (API & Storage) | https://app.mt-dev.ir (Web PWA)
================================================================================

OVERVIEW
--------
This guide provides step-by-step instructions to deploy the unified Node.js /
Express.js backend (`backend/server.js`) and web frontend (`web-app/`) onto an
Iranian cPanel shared hosting environment with MySQL/MariaDB and SSL enabled.


STEP 1 — DATABASE SETUP VIA PHPMYADMIN
--------------------------------------
1. Log in to your cPanel control panel.
2. Open **Databases -> MySQL Databases**:
   a) Create a new database, for example: `mtdevir_hilal_ahmar`
   b) Create a new database user, for example: `mtdevir_hilal_usr` with a strong
      random password (24+ characters).
   c) Under **Add User To Database**, select the user and database and grant
      **ALL PRIVILEGES**.
3. Open **Databases -> phpMyAdmin**:
   a) Select `mtdevir_hilal_ahmar` in the left navigation tree.
   b) Click the **Import** tab at the top.
   c) Upload `backend/sql/schema.mysql.sql` and click **Go**.
      (Note: If shared cPanel phpMyAdmin restricts `CREATE DATABASE`, remove lines
      4-8 `CREATE DATABASE ...` and `USE ...` first since the database is already
      selected.)
   d) Verify all tables (`users`, `refresh_tokens`, `categories`, `courses`,
      `scenarios`, `quizzes`, `quiz_attempts`, `resources`, `red_crescent_centres`,
      `sms_templates`, `sync_log`, `idempotency_keys`) are created with
      `utf8mb4_unicode_ci` collation.


STEP 2 — ENVIRONMENT VARIABLES CONFIGURATION (.env)
-------------------------------------------------
1. Upload the `backend/` folder to a non-public directory outside `public_html`,
   for example:
     `/home/<CPANEL_USER>/hilal-ahmar/backend/`
2. Enable **Show Hidden Files** in cPanel File Manager (Settings -> Show Hidden Files).
3. Copy `backend/.env.example` to `/home/<CPANEL_USER>/hilal-ahmar/backend/.env`.
4. Generate two independent 64-character random secrets in cPanel Terminal:
     node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"
5. Fill in `.env` with your production credentials (NEVER commit `.env` to Git):

     NODE_ENV=production
     PORT=3000
     HOST=127.0.0.1

     JWT_SECRET=<REPLACE_WITH_64_CHAR_RANDOM_HEX_1>
     FILE_SIGN_SECRET=<REPLACE_WITH_64_CHAR_RANDOM_HEX_2>

     DB_PATH=/home/<CPANEL_USER>/hilal-ahmar/data/hilal_ahmar.sqlite
     STORAGE_DIR=/home/<CPANEL_USER>/hilal-storage/resources
     WEB_APP_DIR=/home/<CPANEL_USER>/public_html/app.mt-dev.ir

     MYSQL_HOST=127.0.0.1
     MYSQL_PORT=3306
     MYSQL_DATABASE=mtdevir_hilal_ahmar
     MYSQL_USER=mtdevir_hilal_usr
     MYSQL_PASSWORD=<YOUR_STRONG_MYSQL_PASSWORD>


STEP 3 — INSTALLING DEPENDENCIES WITH `npm install`
---------------------------------------------------
1. Open **cPanel -> Advanced -> Terminal** (or connect via SSH).
2. Navigate to the backend directory and install production npm dependencies
   (`express`, `cors`, `dotenv`, `jsonwebtoken`, `multer`):
     cd /home/<CPANEL_USER>/hilal-ahmar/backend
     npm install --omit=dev
   *Note:* If using cPanel's Node.js App UI (Step 4), you can also click the
   **"Run NPM Install"** button directly inside the Setup Node.js App panel
   after creating the application.
3. Optional quick verification before starting Passenger:
     npm test


STEP 4 — SETTING UP THE NODE.JS APP USING CPANEL'S "SETUP NODE.JS APP" TOOL
---------------------------------------------------------------------------
1. Enable AutoSSL first in **cPanel -> Security -> SSL/TLS Status** for both
   `mt-dev.ir` and `app.mt-dev.ir` (Android 9+ requires HTTPS).
2. Create the subdomain `app.mt-dev.ir` in **Domains** pointing to
   `/home/<CPANEL_USER>/public_html/app.mt-dev.ir` and upload all files from
   `web-app/` (including `web-app/.htaccess`).
3. Open **cPanel -> Software -> Setup Node.js App** and click **Create Application**:
   - **Node.js version:** `22.x` (Node 22+ is required for `node:sqlite`)
   - **Application mode:** `Production`
   - **Application root:** `hilal-ahmar/backend`
   - **Application URL:** `mt-dev.ir`
   - **Application startup file:** `server.js`
4. Scroll down to **Environment Variables** in the same cPanel form and add:
   - `NODE_ENV` = `production`
   - `JWT_SECRET` = (same secret as `.env`)
   - `FILE_SIGN_SECRET` = (same secret as `.env`)
   - `STORAGE_DIR` = `/home/<CPANEL_USER>/hilal-storage/resources`
   - `DB_PATH` = `/home/<CPANEL_USER>/hilal-ahmar/data/hilal_ahmar.sqlite`
   - `WEB_APP_DIR` = `/home/<CPANEL_USER>/public_html/app.mt-dev.ir`
5. Click **Create**, run **Run NPM Install** if not done in Step 3, then click
   **Start App** (or **Restart**).
6. If your main domain `mt-dev.ir` uses an Apache landing site in `public_html`,
   add the `/api/` reverse proxy rules from `backend/.htaccess.example` to your
   `public_html/.htaccess`.


STEP 5 — CONFIGURING FILE PERMISSIONS FOR THE STORAGE FOLDER
------------------------------------------------------------
1. Create the storage and database folders outside `public_html` so uploaded
   media cannot bypass Express JWT/token checks:
     mkdir -p /home/<CPANEL_USER>/hilal-storage/resources
     mkdir -p /home/<CPANEL_USER>/hilal-ahmar/data
2. Set directory and file permissions so only your cPanel user (the Node.js
   process owner) can read/write them, preventing public/other-tenant access:
     chmod 750 /home/<CPANEL_USER>/hilal-storage
     chmod 750 /home/<CPANEL_USER>/hilal-storage/resources
     chmod 750 /home/<CPANEL_USER>/hilal-ahmar/data
     chmod 600 /home/<CPANEL_USER>/hilal-ahmar/backend/.env
   (In cPanel File Manager, right-click -> **Change Permissions**: set `750`
   on folders and `600` on `.env`.)
3. Never place `STORAGE_DIR` inside `public_html` if you rely on `allow_download`
   instructor restrictions. Express serves authorized requests safely via:
   - `GET /api/files/:id/metadata` & `GET /api/files/:id/download`
   - `GET /storage/resources/<filename>` (path-traversal protected)


POST-DEPLOYMENT VERIFICATION
----------------------------
- Health Check:   https://mt-dev.ir/api/health  -> {"status":"OK",...}
- OpenAPI Docs:   https://mt-dev.ir/api/docs
- Web App (PWA):  https://app.mt-dev.ir
- Android App:    Already configured to sync with https://mt-dev.ir/api/
================================================================================
