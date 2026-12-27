# قُفّة — تطبيق الأندرويد (WebView)

تطبيق بسيط بيفتح https://qoffa.meethalfway.workers.dev جوه WebView.
مش محتاج كروم ولا أي متصفح تاني يكون متثبت على الموبايل.

## تحميل النسخة الجاهزة

https://raw.githubusercontent.com/Michael92-N/qoffa-app/main/build/qoffa.apk

## اللي التطبيق بيعمله

- JavaScript و DOM storage مفتوحين (التطبيق شغال كامل جوه الـ WebView).
- الكاميرا شغالة لمسح الباركود (`onPermissionRequest` + صلاحية CAMERA).
- اختيار ملفات لاستيراد CSV (`onShowFileChooser`).
- زرار الرجوع بيرجع في تاريخ الصفحة.
- أي لينك بره الدومين بيفتح في المتصفح الخارجي.
- صفحة "مفيش إنترنت" بالعربي لو النت قطع.

## الإعدادات

| حاجة | قيمة |
| --- | --- |
| package id | `dev.qoffa.app` |
| minSdk | 24 |
| targetSdk / compileSdk | 34 |
| الاتجاه | portrait |

## البناء

الـ APK بيتبني أوتوماتيك على GitHub Actions مع كل push على `main`،
وبيتحفظ في الريبو على المسار `build/qoffa.apk` (debug، مش موقّع للـ Play).

نسخة الـ release الموقّعة (keystore) محفوظة في الـ Vault لو احتجت تبني APK موقّع بعدين.
