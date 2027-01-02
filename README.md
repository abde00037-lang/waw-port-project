# WAW Android Port — Infinix build

تحويل **Call of Duty: World at War (Xbox 360)** إلى تطبيق Android أصلي ARM64 بإعادة الترجمة الثابتة (XenonRecomp)، مع تطويرات خاصة بهاتف Infinix X6885 (MediaTek Helio G200 / Mali-G57 MC2 / Android 16).

> مشروع غير رسمي، غير مرتبط بـ Activision أو Treyarch أو Microsoft. **لا يحتوي أي ملفات لعبة** — اللعبة تُبنى من قرصك الخاص (`.iso`)، وحزم الخرائط/التحديث من جهازك الخاص.

## البنية

| المسار | المحتوى |
|---|---|
| `source/` | كود المشروع (فرعنا من `yassinsolim/waw-recomp`، رخصة GPL-3.0) — التطبيق (Kotlin) + Runtime (C++) + إعدادات XenonRecomp + الأدوات |
| `github/challenges.json` | قائمة التحديات التي يقرأها التطبيق من GitHub مباشرة |
| `github/README_ar.md` | تعليمات التحديات ونشر التحديثات |
| `screenshots/` | لقطات الشاشة لكل إصدار (القائمة، شاشة DLC، الخرائط) |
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
   تجلب القائمة من `https://raw.githubusercontent.com/abde00037-lang/waw-port-project/main/github/challenges.json`، تخزّنها محليًا للعمل بلا إنترنت، وتحفظ ما أنجزه اللاعب على الهاتف فقط.
3. **التحديث الذاتي من هذا المستودع** — `UPDATE_REPO = abde00037-lang/waw-port-project` في `source/android/app/build.gradle.kts`: التطبيق يفحص Releases هنا ويعرض الأحدث (أصل `waw-recomp-vX.Y.Z.apk` + سطر `APK versionCode: N` في الوصف)، والإصدارات الأقدم تبقى للرجوع.
4. **دعم Title Update 7 وخرائط DLC** (v0.1.15–v0.1.16):
   - إعدادات XenonRecomp لتنفيذيي TU7 (`config/WAW.tu7.toml` و`config/WAWMP.tu7.toml`) وبصمات الشجرة (`config/abi/wawtu7` و`wawmptu7`).
   - كتلتا `WAW_TITLE_TU7` في `runtime/title.h`، وتطبيق تحديث العنوان عند الإقلاع (`runtime/install/install.cpp`)، وتركيب حزمة التحديث كقرص `update:` (`runtime/kernel/content.cpp`).
   - التطبيق يبني كود اللعبة المحدَّث على الهاتف من القرص + حزمة التحديث (`KitTitle` بـ `updateFolder="waw/tu7"`، `LIBRARY_SP_UPDATE=wawtu7`، `LIBRARY_MP_UPDATE=wawmptu7`).
   - شاشة **إضافة محتوى DLC** جديدة: عمودان (الحالة والأزرار | بطاقات الحزم بأوسمة TU/MAP والاسم والنوع والحجم وملف العلامة)، ونصوص خاصة بـ WAW.
   - **مُتحقَّق على الهاتف:** `nazi_zombie_asylum` (Map Pack 1) و`nazi_zombie_sumpf` (Map Pack 2) و`nazi_zombie_factory` (Map Pack 3) مع تنفيذي الحملة المحدَّث، و`mp_subway`/`mp_drum` مع تنفيذي اللاعبين المحدَّث.
5. **بناء بدون سائق Turnip المرفق** (`-PwithoutBundledDriver=true`) لأنه لشرائح Adreno فقط.
6. **جاهز للمودات** (v0.1.17–v0.1.19):
   - **إطفاء فحوص XEX لـ WAW:** يُقبل أي تنفيذي Xbox 360 (`XEX2`) معدَّلًا كان أو لا، بلا فحوص SHA-256 أو إصدار أو بيان ABI (في الـ Runtime والتطبيق معًا)؛ تنفيذي التحديث قد يكون رقعة اللاعب أيضًا. عند تغيّر التنفيذي في مجلد اللعبة يُعاد بناء الشجرة والمكتبات على الجهاز تلقائيًا من التنفيذي الجديد.
   - **مجلد mods لـ WAW:** `<game>/mods/mods.txt` (اسم مجلد لكل سطر) و`<game>/mods/<name>/...`؛ ملفات التعديل (`.ff` خرائط/مناطق، `highmip/`، `sfx/`، `stream/`، إعدادات) تُقرأ مكان ملف اللعبة على القرص و`update:` و`mappack*:` قبل الأصل، والأول في القائمة يفوز. WAW لا يملك مترجم سكربتات (السكربتات داخل fastfiles).
   - التفاصيل في `source/docs/mods.md` (قسم World at War)، ونص «التعديلات» في التطبيق بـ 14 لغة.
   - **مُتحقَّق على الهاتف:** تنفيذي معدَّل (بايت في الترويسة) → إعادة بناء → شاشة العنوان 60 FPS؛ تعديل تجريبي بـ `dvar_defaults.cfg` → `mods: testmod replaces the game's file dvar_defaults.cfg` والقائمة الرئيسية تعمل.
7. **شاشة التعديلات المكتملة** (v0.1.20–v0.1.21):
   - قائمة المودات في `game/mods` بصفوف، ومود واحد مفعّل في المرة (نقرة على الصف)، والتغيير يدخل اللعبة عند بدئها من جديد.
   - **تثبيت مود من الهاتف:** مجلد كامل أو **أرشيف zip** من متصفح الملفات (يَعْرض الأرشيفات لهذه الشاشة)، مع تخطي التنفيذيات وحماية من مسارات `..`.
   - **`autoexec.cfg` للمود:** أسطر `set`/`seta` فقط تُدرج في كونسول اللعبة بعد بدئها بثوان (بعد ملفات config الخاصة بها حتى لا تُصفّرها) — `console::RunLater` في الـ Runtime.
   - **تفاصيل وحذف المود** بالضغط الطويل: الملفات بالأنواع وعدد الأوامر وreadme، وزر حذف بتأكيد.
   - **مُتحقَّق على الهاتف:** تثبيت zip بحوار إكمال سليم، حذف بتأكيد، وسلسلة autoexec كاملة من الملف إلى `Cbuf_AddText` (`console: queued "seta cg_drawFPS \"1\"" at 5.12 s`).
8. **مود «مستويات الزومبي»** (`zombie-levels`، v0.1.22–v0.1.23):
   - مود جاهز للتثبيت من شاشة التعديلات (zip): كل زومبي يقتله اللاعب يرفع مستواه درجة، والهيدشوت درجتين (عبر عدّي القتل والهيدشوت الرسميين في ذاكرة اللعبة — gclient +0x20BC/+0x20C0/+0x20D0 لنسخة الحملة).
   - المستوى يظهر **بالأخضر أعلى الشاشة** مع نبضة واهتزاز عند كل زيادة، و«أعلى مستوى» محفوظ عبر الجولات.
   - الماسح في الـ Runtime يلتقط النقاط بلا أي عنوان ثابت (قيمة البداية 500 ومضاعفات 10، ذاكرة الضيف big-endian تُقلب عند القراءة، وقفل فقط داخل مصفوفة اللاعبين مع دوران ذاتي يتجاوز المؤقتات) — التفاصيل في `source/docs/mods.md` (قسم Zombie levels).
   - **مُتحقَّق على الهاتف:** قفل على حقل اللاعب، `level 1 (score +70, kills +1)`، هيدشوت `level 3 (+2)`، أعلى مستوى محفوظ، والدوران الذاتي تجاوز مؤقّتًا زائفًا.

## البناء

```bash
cd source/android
ANDROID_HOME=<sdk> JAVA_HOME=<jdk17> MW2_VERSION_CODE=124 MW2_VERSION_NAME="0.1.24" \
  ./gradlew --no-daemon :app:assembleWawTu0Release -PwithoutBundledDriver=true
```

- يتطلب: Android SDK (API 35) + NDK 28.2.13676358 + JDK 17.
- `source/XenonRecomp/` (commit `ddd128bc` + `source/patches/xenonrecomp-mw2.patch` + الوحدات الفرعية) يجب استنساخه داخل `source/` قبل البناء (غير مرفوع — مشروع خارجي).
- كود اللعبة نفسه يُبنى على الهاتف من قرصك (`.iso`) عبر حزمة الأدوات `com.recomp.toolchain`، ولا يُرفع أبدًا. حزم الخرائط وتحديث العنوان (Title Update 7) من جهازك الخاص تُضاف من شاشة «إضافة محتوى DLC».

## النشر

- **تحديث التطبيق:** بناء بـ `MW2_VERSION_CODE` أعلى (متغيرات بيئة) ثم Release في هذا المستودع بأصل `waw-recomp-vX.Y.Z.apk` وسطر `APK versionCode: N` في الوصف.
- **تحدٍّ جديد:** تعديل `github/challenges.json` (يظهر فورًا في التطبيق).

## الترخيص

`source/` مشتق من `yassinsolim/waw-recomp` ومرخّص **GPL-3.0-only** (انظر `source/LICENSE`). بقية الملفات التوثيقية للاستخدام الداخلي للمشروع.

## الجهاز المُقاس

Infinix X6885 — Android 16 (API 36) — MediaTek MT6789 — Mali-G57 MC2 (سائق r54p1، Vulkan 1.3.303) — 8 GB — القوائم ~117 إطارًا/ث، Zombies ‏17–40 إطارًا/ث (عنق الزجاجة GPU). التفاصيل في `PROJECT_STATUS.md`.
