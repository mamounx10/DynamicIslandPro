# بناء APK من الهاتف فقط

هذا المشروع يحتوي على سير عمل GitHub Actions لبناء APK على خوادم GitHub، لذلك لا تحتاج إلى Android Studio أو كمبيوتر.

1. أنشئ حساباً على https://github.com إن لم يكن لديك حساب.
2. من المتصفح افتح GitHub واختر New repository. سمّه DynamicIslandPro، واجعله Private إذا رغبت، ثم أنشئ المستودع.
3. افتح المستودع ثم Add file > Upload files.
4. فك ضغط ملف المشروع على الهاتف. ارفع محتويات مجلد DynamicIslandPro إلى جذر المستودع (يجب أن يكون build.gradle وsettings.gradle ومجلد app في الجذر، وكذلك مجلد .github).
5. اضغط Commit changes.
6. افتح تبويب Actions، واختر Build Dynamic Island Pro APK، ثم Run workflow إذا لم يبدأ تلقائياً.
7. انتظر حتى تظهر علامة نجاح خضراء. افتح عملية التشغيل الناجحة، وانزل إلى Artifacts، ثم نزّل DynamicIslandPro-debug-apk.
8. فك ضغط ملف Artifact، وستجد app-debug.apk. افتحه على الهاتف وثبّته.

ملاحظات:
- قد يحتاج أول بناء عدة دقائق.
- هذا ينتج Debug APK للتجربة، وليس إصداراً نهائياً منشوراً على المتجر.
- نجاح البناء لا يعني أن كل الميزات اختُبرت على جهازك؛ يجب تجربة الصلاحيات والجزيرة على الهاتف.
