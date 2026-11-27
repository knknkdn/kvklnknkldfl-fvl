# TikLiveRec — بناء APK عبر GitHub Actions

هذا المشروع تطبيق Android أصلي مكتوب بـ Kotlin.

## طريقة بناء APK
1. ارفع محتويات مجلد `TikLiveRec` إلى مستودع GitHub جديد (لا ترفع ملف ZIP كما هو).
2. اجعل اسم الفرع `main` أو `master`، أو شغّل Workflow يدوياً من تبويب Actions.
3. افتح تبويب Actions واختر `Build Android APK`.
4. بعد نجاح البناء، افتح نتيجة التشغيل (Run) ثم قسم Artifacts.
5. نزّل `TikLiveRec-debug-apk` واستخرج منه `app-debug.apk`.

ملاحظة: نجاح البناء لا يضمن أن واجهات TikTok أو Instagram أو Snapchat غير الرسمية ستظل تعمل؛ قد تتغير هذه الخدمات أو تقيّد الطلبات.
