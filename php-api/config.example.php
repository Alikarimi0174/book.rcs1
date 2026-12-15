<?php
/**
 * تنظیمات اتصال دیتابیس MySQL و کلیدهای امنیتی نسخه PHP API برای هاست cPanel (mt-dev.ir)
 * -----------------------------------------------------------------------------------------
 * این فایل را روی هاست در مسیر /home/mtdir/public_html/api/config.php کپی و تکمیل کنید.
 * هرگز این فایل یا کلیدهای واقعی را در گیت قرار ندهید و دسترسی فایل را روی 600 یا 640 بگذارید.
 */

return [
    'db_host' => '127.0.0.1',
    'db_port' => 3306,
    'db_name' => 'mtdir_Helal_Ahmar',
    'db_user' => 'mtdir_Helal_usr',
    'db_pass' => 'CHANGE_ME_MYSQL_PASSWORD',

    // دو رشته تصادفی مجزا و حداقل ۶۴ کاراکتری قرار دهید
    'jwt_secret'       => 'CHANGE_ME_TO_A_LONG_RANDOM_64_CHAR_SECRET',
    'file_sign_secret' => 'CHANGE_ME_TO_ANOTHER_LONG_RANDOM_64_CHAR_SECRET',

    // کلید Gemini فقط روی سرور نگهداری می‌شود و هرگز در اپلیکیشن قرار نمی‌گیرد.
    'gemini_api_key'   => 'CHANGE_ME_GEMINI_API_KEY',

    // مسیر پوشه امن فایل‌ها خارج از public_html
    'storage_dir' => '/home/mtdir/Helal-storage/resources',
];
