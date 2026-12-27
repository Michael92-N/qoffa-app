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
وبيتحفظ في الريبو على المسار `build/qoffa.apk`.

المسار ده فيه نسخة **release**: `minifyEnabled` و `shrinkResources` شغالين
مع `app/proguard-rules.pro`، فالملف أصغر وأسرع في الفتح من نسخة الـ debug.

النسخة موقّعة بمفتاح الـ debug اللي بيطلع مع كل build (مش مفتاح حقيقي)،
فبتتركب على الموبايل عادي بالـ sideload، لكن مش صالحة للرفع على Google Play —
الرفع هناك محتاج upload key.

ملاحظة: عشان كل build بيتوقّع بمفتاح debug جديد، لو فيه نسخة قديمة متثبتة
على الموبايل لازم تتشال الأول قبل تركيب النسخة الجديدة.
