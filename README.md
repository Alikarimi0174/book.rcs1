# کمک‌های اولیه — اپلیکیشن اندروید (Hilal Ahmar First Aid)

نسخه اندروید نرم‌افزار آموزشی و امدادی کمک‌های اولیه هلال احمر، متصل به API مرکزی `https://mt-dev.ir/api`.

## نسخه فعلی

| مورد | مقدار |
| --- | --- |
| Version name | **1.3.0** |
| Version code | 4 |
| Application ID | `com.aistudio.firstaid.qzpwnl` |
| Tag | [`v1.3.0`](https://github.com/Alikarimi0174/book.rcs1/releases/tag/v1.3.0) |
| حداقل اندروید | 7.0 (API 24) |

## دریافت بسته نصبی

از صفحه Releases:

- `FirstAid-1.3.0.apk` — نصب مستقیم (امضاشده)
- `FirstAid-1.3.0.aab` — آپلود در Google Play (امضاشده)

SHA-256:

```
APK 5c804fd7d8a9ee102f0fb6b329a99f93088c4fb792ff72a3c4b0ebb24ee07790
AAB ac468168e30fa6b3e6544221eb2321eaf38991159d7c2346f132deb2e7628a3e
```

## امکانات نسخه ۱.۳.۰

- سناریوهای کمک‌های اولیه با راهنمای گام‌به‌گام، صوت و مترونوم CPR
- دوره‌های آموزشی و آزمون (رایگان/پرداختی) با کارنامه
- ساخت دوره توسط مربی در «کلاس و آزمون» و انتشار فوری در سایت و اپ
- دسته‌بندی‌های زنده بر اساس دوره‌های موجود و نگاشت خودکار به سه گروه آموزشی
- همگام‌سازی دستی/خودکار با سرور و حالت آفلاین (Room)
- مراکز هلال احمر روی نقشه و مرتب‌سازی بر اساس فاصله
- SOS: تماس ۱۱۵/۱۱۲ و پیامک آماده با موقعیت
- پروفایل، نشان‌ها، کارت سلامت و تنظیمات

## ساخت

```bash
./gradlew assembleRelease     # APK
./gradlew bundleRelease       # AAB
```

امضای نسخه release از متغیرهای محیطی خوانده می‌شود (`STORE_PASSWORD`, `KEY_PASSWORD`, `KEYSTORE_PATH`, `KEY_ALIAS`). کلید امضا و رمزها در مخزن نیستند.

## ساختار

```
app/            کد اندروید (Kotlin + Compose + Room)
backend/        سرور نمونه Node (اختیاری برای توسعه محلی)
php-api/        نسخه PHP API (هم‌تراز با deploy/php-api در مخزن سایت)
web-app/        نسخه وب قدیمی (مرجع)
dist/store/     تصاویر و متن‌های فروشگاه (کافه‌بازار / Google Play)
docs/           مستندات
```

## مخزن سایت و نسخه وب

قالب، افزونه، API و PWA مستقل: [`Alikarimi0174/mt-dev-wp`](https://github.com/Alikarimi0174/mt-dev-wp) — نسخه `v1.6.1`.

نسخه وب مستقل: `https://app.mt-dev.ir`
