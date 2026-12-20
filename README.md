# Animation Life — Fabric 26.3 (تحويل المشروع إلى .jar)

## ما الموجود داخل هذا الملف؟
- `src/main/java/com/example/animationlife/AnimationLife.java` (كسر الكريستال + 64 شظية + ظهور Herobrine + تجهيز 20 دقيقة)
- `src/main/java/com/example/animationlife/QuestManager.java` (4 قلاع في كل عالم بالنذر + الأختام + الصمود 45 ثانية + Entity 303)
- `src/main/resources/` (جميع الموارد والبيانات والوصفات والخامات و `build_castle.mcfunction` النسبي)
- ملفات Gradle: `settings.gradle` و `gradle.properties` و `build.gradle`

## طريقة التحويل إلى `.jar` على جهازك
1. فك ضغط هذا الأرشيف.
2. ضع ملف `ModContent.java` الأصلي من مشروعك داخل:
   `src/main/java/com/example/animationlife/ModContent.java`
3. تأكد من تثبيت **JDK 25** و **Gradle** (أو انسخ ملفات `src/` إلى مشروع Fabric Template الجاهز).
4. شغّل الأمر داخل مجلد المشروع:
   - Windows: `gradlew.bat build`
   - Linux/macOS: `./gradlew build`
5. ستجد ملف الـ `.jar` الناتج داخل:
   `build/libs/animationlife-0.2.0.jar`
