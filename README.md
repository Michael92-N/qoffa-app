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

النسخة موقّعة بمفتاح release ثابت (keystore) محفوظ في GitHub Actions secrets
بتاع الريبو (`KEYSTORE_BASE64` و `KEYSTORE_PASSWORD`)، والـ workflow بيفكّه
ويوقّع بيه وقت الـ build. يعني كل النسخ الجاية بنفس التوقيع وبتتركب فوق
النسخة اللي قبلها من غير ما تشيلها.

المفتاح ده صالح للـ sideload والـ Play كمان (upload key)، بس محفوظ كمان نسخة
منه في Drive وفي الـ Vault مع الباسورد.

مهم: النسخة اللي كانت متثبتة قبل كده كانت موقّعة بمفتاح debug مختلف،
فمحتاجة تتشال مرة واحدة بس قبل تركيب النسخة الجديدة دي.
