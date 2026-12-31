# WAW Android Port — Infinix build

تحويل **Call of Duty: World at War (Xbox 360)** إلى تطبيق Android أصلي ARM64 بإعادة الترجمة الثابتة (XenonRecomp)، مع تطويرات خاصة بهاتف Infinix X6885 (MediaTek Helio G200 / Mali-G57 MC2 / Android 16).

> مشروع غير رسمي، غير مرتبط بـ Activision أو Treyarch أو Microsoft. **لا يحتوي أي ملفات لعبة** — اللعبة تُبنى من قرصك الخاص (`.iso`).

## البنية

| المسار | المحتوى |
|---|---|
| `source/` | كود المشروع (فرعنا من `yassinsolim/waw-recomp`، رخصة GPL-3.0) — التطبيق (Kotlin) + Runtime (C++) + إعدادات XenonRecomp + الأدوات |
| `github/challenges.json` | قائمة التحديات التي يقرأها التطبيق من GitHub مباشرة |
| `github/README_ar.md` | تعليمات التحديات ونشر التحديثات |
| `AGENTS.md` | دستور الوكيل وقواعد العمل الكاملة |
| `PROJECT_STATUS.md` | الحالة الحية، القياسات، الخطوة القادمة |
| `PROJECT_PLAN.md` | المهام والمراحل ومعايير القبول |
| `PROJECT_RESOURCES.md` | الأدوات والموارد وحالة التثبيت |
| `PROJECT_MEMORY.md` | التجارب والقرارات والدروس |
| `REPORT_REFERENCE_PROJECT.md` | التقرير العربي الكامل لدراسة المشروع المرجعي |

## التعديلات المضافة على المشروع المرجعي (فرع `infinix-custom`)

1. **مركز الأداء** — `source/android/app/src/main/java/com/mw2/recomp/PerfCenterActivity.kt`
   شاشة واحدة تعرض معلومات الهاتف والشريحة، وتتيح اختيار التدرّج الرسومي (الأقل/موفّر الطاقة/متوازن/تلقائي/أفضل مظهر) وحد الإطارات (تلقائي/60/45/30) بضغطة، بالعربية والإنجليزية.
2. **التحديات** — `source/android/app/src/main/java/com/mw2/recomp/ChallengesActivity.kt`
   تجلب القائمة من `https://raw.githubusercontent.com/abde00037-lang/waw-port/main/challenges.json`، تخزّنها محليًا للعمل بلا إنترنت، وتحفظ ما أنجزه اللاعب على الهاتف فقط.
3. **التحديث الذاتي من مستودعنا** — `UPDATE_REPO = abde00037-lang/waw-port` في `source/android/app/build.gradle.kts`.
4. **بناء بدون سائق Turnip المرفق** (`-PwithoutBundledDriver=true`) لأنه لشرائح Adreno فقط.

## البناء

```bash
cd source/android
ANDROID_HOME=<sdk> JAVA_HOME=<jdk17> ./gradlew --no-daemon :app:assembleWawTu0Debug -PwithoutBundledDriver=true
```

- يتطلب: Android SDK (API 35) + NDK 28.2.13676358 + JDK 17.
- `source/XenonRecomp/` (commit `ddd128bc` + `source/patches/xenonrecomp-mw2.patch` + الوحدات الفرعية) يجب استنساخه داخل `source/` قبل البناء (غير مرفوع — مشروع خارجي).
- كود اللعبة نفسه يُبنى على الهاتف من قرصك (`.iso`) عبر حزمة الأدوات `com.recomp.toolchain`، ولا يُرفع أبدًا.

## النشر

- **تحديث التطبيق:** بناء بـ `MW2_VERSION_CODE` أعلى (متغيرات بيئة) ثم Release في `abde00037-lang/waw-port` بأصل `waw-recomp-vX.Y.Z.apk` وسطر `APK versionCode: N` في الوصف.
- **تحدٍّ جديد:** تعديل `github/challenges.json` (يظهر فورًا في التطبيق).

## الترخيص

`source/` مشتق من `yassinsolim/waw-recomp` ومرخّص **GPL-3.0-only** (انظر `source/LICENSE`). بقية الملفات التوثيقية للاستخدام الداخلي للمشروع.

## الجهاز المُقاس

Infinix X6885 — Android 16 (API 36) — MediaTek MT6789 — Mali-G57 MC2 (سائق r54p1، Vulkan 1.3.303) — 8 GB — القوائم ~117 إطارًا/ث، Zombies ‏25–40 إطارًا/ث (عنق الزجاجة GPU). التفاصيل في `PROJECT_STATUS.md`.
