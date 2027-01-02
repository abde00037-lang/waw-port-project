# PROJECT_MEMORY.md

> سجل التجارب والقرارات. **لا تُكرَّر تجربة فاشلة دون سبب جديد واضح.**

## 1. القرارات التقنية

### D-004 — تعديلات النسخة المخصصة (المرحلة B) — 2026-12-31
- **ما عُدّل في الكود (من المصدر لا من التطبيق الجاهز):**
  1. شاشة جديدة `PerfCenterActivity` ("مركز الأداء"): تعرض معلومات الهاتف والشريحة (تقرأ `/sys/class/misc/mali0/device/gpuinfo` مثل الـ Runtime)، وتقدّم التدرّجات الخمسة وحد الإطارات (تلقائي/60/45/30) بضغطة واحدة، بالعربية والإنجليزية.
  2. مدخل جديد `entry_perf` في القائمة الرئيسية (`activity_main.xml` + `MainActivity`) والـ Manifest.
  3. نصوص جديدة `perf_*` في `values/strings.xml` و`values-ar/strings.xml` (متوافقة مع LocaleResourcesTest).
  4. البناء بـ `-PwithoutBundledDriver=true` (Turnip لـ Adreno فقط؛ عديم الفائدة على Mali ويوفّر ~13 MB).
- **لم يُعدَّل الـ Runtime** لأن سلوك Mali ‏r54p1 على الجهاز سليم (لا smaller-set ولا erratum)، والأداء ضمن المتوقع.
- **البناء على الحاسوب:** `:app:assembleWawTu0Debug` مع NDK 28.2.13676358 + JDK 17 — أول بناء كامل ~32 دقيقة، التزايدي ~3 دقائق.
- **معلومة مهمة:** كود اللعبة المبني على الهاتف يعيش في `/data/user/0/com.waw.recomp/files/game-code` — أي أن إزالة المشغّل تحذفه ويجب البناء من جديد (~9 دقائق).

### D-001 — اعتماد المشروع المرجعي أساسًا (2026-12-31)
- **القرار:** استخدام `yassinsolim/waw-recomp` كأساس بدل بناء نظام جديد.
- **السبب:** المشروع يحقق الهدف فعليًا (إعادة ترجمة ثابتة AOT + Runtime أصلي، بلا محاكي)، وهو مشتق من `mw2-recompiled` ومستخدم في ثلاثة أجهزة، ومرخّص GPL-3.0.
- **البديل المرفوض:** البناء من الصفر (غير مبرر)، أو استخدام Xenia/ReXGlue (محاكي/بلا هدف Android)، أو Wine/Box64 (محظور).
- **الأثر:** كل العمل يبدأ من استنساخ المشروع وتطويره، لا من مشروع جديد.

### D-002 — عدم تعديل أي شيء قبل قياس الجهاز (2026-12-31)
- **القرار:** المرحلة 0 هي التحقق فقط (تثبيت، سجل، قياس) بلا أي تغيير كود.
- **السبب:** جهاز المستهدف (Helio G200 / Mali-G57 MC2 / Android 16) غير مختبر في المشروع؛ القرارات ستُبنى على `device:` و`report:` الفعليين.

### D-003 — قراءة المستودع عبر API دون استنساخ (2026-12-31)
- **القرار:** فحص المصدر عبر GitHub API/raw (قراءة فقط) بدل `git clone`.
- **السبب:** احترام قاعدة الموافقة قبل التنزيل؛ والفحص كان كافيًا للتقرير.


### D-005 — تصميم القائمة (النموذج) وإزالة Discord — 2026-12-31
- **القرار:** إعادة بناء واجهة القائمة الرئيسية لتطابق نموذجًا أرسله المستخدم (شريط جانبي + hero + بطاقة تعريف + 3 بطاقات + شريط سفلي)، وحذف نظام Discord نهائيًا.
- **التنفيذ:** إبقاء كل معرفات (`@+id`) التي يستخدمها `MainActivity` كما هي لتفادي كسر الأكواد القائمة؛ نقل الإدخالات غير الموجودة في النموذج إلى بطاقة "خيارات إضافية" بقائمة قابلة للتمرير.
- **تعديل الكود اللازم:** تعطيل استدعاء `sizeLeftColumn()` (أوزانه المبنية على عدد الصفوف لا تلائم التخطيط الجديد)، وإضافة مستمعات للأزرار الجديدة (`tab_home`, `about_btn`, `quick_full_switch`)، وإضافة `Prefs.immersive`.
- **دروس:** (1) في RTL العمود الأول يظهر يمينًا — لذلك وُضع الشريط الجانبي كآخر طفل ليظهر يسارًا كما في النموذج. (2) أيقونة `drawableStart/End` داخل زر `match_parent` لا تلتصق بالنص؛ الحل `wrap_content` مع `layout_gravity="center_horizontal"` و`minWidth`. (3) استعادة أشرطة النظام بعد إخفائها بـ `WindowInsetsControllerCompat.show()` لم تعمل مع `targetSdk 35` على Android 16؛ استُخدمت أعلام `systemUiVisibility` الكلاسيكية ونجحت.

## 2. حقائق مُتحقَّق منها

- **فحص الجهاز (ADB، 2026-12-31):** Infinix **X6885**، Android 16 (API 36)، MT6789، 8 أنوية، 7.87 GB RAM، صفحة 4 KB، Vulkan **1.3.0**، **سائق Mali r54p1-12eac0**، شاشة 1080×2400 لكن مُتجاوَزة إلى **720×1600**، مساحة حرة **4.3 GB** فقط، لا SD.
- **سائق r54p1:** لا مسار `smaller-set`، نعم Dynamic Rendering + BC بالشريحة + ظل ذاكرة الضيف (~0.5 GB، يمكن إيقافه) + حفظ مخزن الأنابيب. لا خطأ 3809538.
- **على الهاتف:** `com.waw.recomp` نسخة **0.1.0-infinix debug** (بصمة مختلفة → يجب إزالتها)، `com.recomp.toolchain` **v3** (مطابق للمطلوب)، لا ISO، مجلد `game` فارغ.
- **الحاسوب:** SDK كامل (منصات 31–37.2، build-tools 34–36، NDK 28.2.13676358، JDK 17، CMake/Ninja 3.22.1)، Python 3.13 + Pillow، Git، Rust، Node. لا MSVC ولا malioc. D: به 73.9 GB حر، C: 2.3 GB.
- **تم تنزيله:** المستودع (clone كامل، 288 MB، commit `a06e637a`) + `waw-recomp-v0.1.6.apk` (15,649,211 بايت، موقّع بـ `CN=mw3-recomp releases`).
- **الـ ISO المحلي مطابق للقرص المرجعي:** 7,835,492,352 بايت، SHA-256 = `6064e91ab3acd7b7795d97df60b04e2cad1e0dbfaaa1653b1799cf6c195a8f3e`. (تحقق فعلي بـ `sha256sum`.)
- **لا محاكي في المسار:** إعادة ترجمة ثابتة + Runtime. الاستثناء الوحيد: ترجمة شيدرات Xenos→SPIR-V وقت التشغيل.
- **التطبيق لا يحمل كود لعبة:** حزمتان منفصلتان (التطبيق + كود اللعبة المبني محليًا).
- **`targetSdk=35`، `compileSdk=35`، `minSdk=26`، ABI ‏`arm64-v8a` فقط.**
- **v0.1.6 (2026-12-29)، APK ‏15.6 MB.**

## 2.1 عوائق مفتوحة

| # | العائق | القرار المطلوب |
|---|---|---|
| B1 | نسخة debug مثبتة ببصمة مختلفة تمنع تثبيت الرسمي | إزالة `com.waw.recomp` (بياناته فارغة) |
| B2 | 4.3 GB حرة فقط والمطلوب ~9 GB (ISO + بناء) | تفريغ مساحة (مثل ISO آخر في Download) أو بطاقة SD — **لا نحذف ملفات المستخدم** |

## 2.2 نتيجة اختبار نظام التحديات والتحديث الذاتي (2026-12-31) — ناجح بالكامل

| الخطوة | النتيجة |
|---|---|
| مستودع `abde00037-lang/waw-port` عام + `challenges.json` (6 تحديات) | ✅ أُنشئ ثم ❌ حُذف لاحقًا (نُقل كل شيء إلى `waw-port-project`) |
| Release ‏v0.1.8 بأصل `waw-recomp-v0.1.8.apk` + `APK versionCode: 108` | ✅ منشور |
| التطبيق (v0.1.7) اكتشف التحديث تلقائيًا | ✅ نافذة "يتوفر تحديث: v0.1.8 — البناء 107 → 108" |
| تنزيل من GitHub + مثبّت النظام + إعادة التشغيل | ✅ التطبيق الآن **vcode 108 · 0.1.8** |
| شاشة "التحديات": جلب من GitHub | ✅ "آخر تحديث للقائمة: 2026-12-31" + "منجز 0 من 6" |
| تحديد إنجاز | ✅ "منجز 1 من 6" (يُحفظ محليًا) |
| شاشة "مركز الأداء" | ✅ معلومات الهاتف + التدرّجات + حد الإطارات بالعربية |
| ملاحظة | gpuinfo غير مقروء للتطبيق (fallback: OpenGL ES 3.2) — غير حرج |

**كيف يُضاف تحديث/تحدٍّ جديد:**
- تحدٍّ جديد: تعديل `github/challenges.json` في **`waw-port-project`** (الرمز محفوظ في `github/token.txt`) — يظهر فورًا.

## 2.3 قرار المستخدم (2026-12-31 15:26) — المستودع الرسمي
- **`https://github.com/abde00037-lang/waw-port-project`** هو مستودع المشروع الرسمي الوحيد: منه يتلقى التطبيق **التحديثات** (Releases)، وفيه تُرفع المشاريع/الإصدارات، وفيه يبقى **الإصدار الأقدم للرجوع** إذا حدث خطأ كبير وطلب المستخدم الرجوع لإصدار أقدم.
- مستودع `waw-port` حُذف من الحساب؛ عُدّلت `UPDATE_REPO` و`ChallengesFeed.url` إلى `waw-port-project` (كوميت `36cbd87b`).
- **معلّق:** v0.1.8 المثبتة تحمل العنوان القديم → يلزم تثبيت v0.1.9 (109) يدويًا مرة واحدة من `waw-port-project`.
- تحديث تطبيق: بناء APK بـ `MW2_VERSION_CODE` أعلى (متغيرات بيئة!) ورفعه كـ Release باسم `waw-recomp-vX.Y.Z.apk` مع سطر `APK versionCode: N` في الوصف.


### D-006 — طلب "إضافة DLC" لـ WAW: النتيجة أن الطريق مسدود بلا Title Update (2026-12-31 19:05)
- **الفحص:** `Dlc.offered = !isBo1 && !isWaw && !isGhosts` (Dlc.kt:65) → واجهة DLC مُطفأة عمدًا لـ WAW. `UpdateNeeds.kt` يذكر صراحة أن WAW "plays the disc as it is and need none". لا توجد في `config/` إلا `WAW.toml` و`WAWMP.toml` (TU0 فقط) — لا `WAW.tuX.toml` كما في AW (`AWMP.tu17.toml`) وBO2 (`BO2.tu18.toml`). `LIBRARY_SP_UPDATE`/`LIBRARY_MP_UPDATE` فارغان لـ waw. `docs/WAW-BRINGUP.md` (سطر 44–50 و324–328) يقول: خرائط DLC (Verrückt/Shi No Numa/Der Riese + خرائط MP) تحتاج Title Update، والمنفذ لا يشغّل TU.
- **الخلاصة:** تفعيل زر "Add DLC" وحده سيقبل الحزم ويخزّنها لكن الخرائط لن تعمل، لأن التنفيذي المبني هو تنفيذي القرص (TU0) وليس المعدّل بالـ TU.
- **الطريق الكامل (مراحل):**
  1. الحصول من المستخدم على حزمة الـ TU (`Content\0000000000000000\4156081C\000B0000`) وحزم الخرائط (`00000002`) من جهازه.
  2. تطبيق `default.xexp` على `default.xex` (أداة `tools/xexpatch.cpp`/runtime patcher) → تنفيذي محدَّث.
  3. XenonAnalyse + XenonRecomp بإعداد جديد `WAW.tuX.toml` / `WAWMP.tuX.toml` + جداول القفز + `port_hooks.py --version tuX` + `fixbounds.py`.
  4. كتلة `WAW_TITLE_TU*` في `runtime/title.h` بعناوين الهوكات الجديدة (العمل الأثقل — كتلة TU0 وحدها ~1000 سطر).
  5. `KitTitle` بـ `updateFolder`، `LIBRARY_*_UPDATE`، مدخل في `UpdateNeeds`، `Dlc.offered = true` لـ WAW، خطوة DLC في الإعداد.
  6. اختبار فعلي بحزم الخرائط.
- **تجربة رخيصة قبل ذلك (إن توفّرت ملفات الخرائط):** نسخ ملفات `.ff` من حزمة DLC إلى مجلد اللعبة (مسار الإضافات) وتجربة `map nazi_zombie_asylum` في الكونسول — قد تعمل أو تفشل على TU0، لم تُجرَّب.

## 3. تجارب فاشلة / أخطاء متكررة (من المشروع المرجعي — لا تُعاد)

| # | التجربة | السبب | الدرس |
|---|---|---|---|
| F-001 | تشغيل Mali-G57/G77/G610 على سائق r32p1 | السائق يُرجع صفرًا من مصفوفة 65,536 صورة | يُستخدم مسار `smaller-set` (32,768) تلقائيًا بعد نجاح الاختبار الذاتي |
| F-002 | تحميل Turnip على Mali | Turnip لـ Adreno فقط | على Mali يُستخدم سائق النظام دائمًا |
| F-003 | حفظ نقطة تفتيش بداية المستوى | نصف العميل لم يكن مكتوبًا (رأس بطول 0) | `checkpoint_gate.h` + `kernel/save_mend.cpp` |
| F-004 | تشغيل Mali-G52/G76 | لا Descriptor Indexing | يُرفض عند الإقلاع، والاختبار الأول يمنع نسخ الـ ISO |
| F-005 | انتظار خيوط العاملين بـ spin في MP | استهلاك ~85% من نواة لكل عامل | مفتوح؛ يحتاج قياسًا |
| F-006 | `MW2_NO_MSAA` مع alpha-to-coverage | أوراق الشجر تُرسم خاطئة | سبب آخر وُجد على `waw-ocean` (kill vector) |

## 4. أخطاء متكررة يجب تجنّبها

- الخلط بين `MW2_*` (أسماء تاريخية) و`WAW` — المتغيرات القديمة ما زالت تُقرأ في الكود المشترك.
- الاعتماد على `TESTING-MALI.md` كمصدر وحيد — إنه متأخر ويخص MW2.
- افتراض أن أداء Mali-G57 MC1 ينطبق على MC2 — عدد أنوية الشيدر مختلف.
- اعتبار البناء الناجح اختبارًا — لا.

## 5. القرارات المعلّقة (بانتظار المستخدم)

| # | القرار | الخيارات |
|---|---|---|
| P-001 | تنزيل APK ‏v0.1.6 (15.6 MB) | موافقة / رفض |
| P-002 | مسار البناء: على الجهاز أم على PC؟ | الجهاز (أبسط) / PC (يتطلب أدوات) |
| P-003 | بعد المرحلة 0: ضبط إعدادات فقط أم الدخول في إصلاحات الكود؟ | يُحدَّد بعد القياس |

## 6. سجل التحديثات

| التاريخ | الحدث |
|---|---|
| 2026-12-31 | فحص المشروع المرجعي، إعداد التقرير، إنشاء ملفات الإدارة |

### D-007 — نتيجة تجربة T7.2 الفعلية على الهاتف (2026-12-31 19:30)
- **الملفات الموجودة في Download:** Map Pack 1 (406 MB، مكتمل)، Map Pack 2 و3 (قيد التنزيل). كلها أرشيفات بداخلها حزمة STFS واحدة: `4156081C/00000002/8BCE7252…` — حزمة LIVE صالحة للعبة: "Call of Duty: WaW - Map Pack 1"، بداخلها `dlcmappack1.id` و`mp_kneedeep.ff` و`mp_nachtfeuer.ff` و`mp_subway.ff` و`nazi_zombie_asylum.ff` (+`_load`/`_patch`).
- **ملفات "title update" في Download ليست للعبة:** `TU_1A581VI_…` = Grand Theft Auto IV Title Update #8 (title 545407F2). لا يوجد TU لـ WAW على الهاتف.
- **التجربة:** دُفعت حزمة Map Pack 1 إلى `Android/data/com.waw.recomp/files/dlc/` وكُتب `.env` فيه `MW2_CONSOLE=40:devmap nazi_zombie_asylum`. النتيجة من game.log:
  - `content: Call of Duty: WaW - Map Pack 1 … title 4156081C, content type 00000002 … mounted mappack1:` → الـ Runtime قرأ الحزمة وربطها بنجاح.
  - ثم التنفيذي الأساسي بحث عن `mappack1:\mappack1.id` و`mappack2.id` ثم أغلق الجهاز — **بينما حزمة WAW فيها `dlcmappack1.id`** → التنفيذي (TU0) لا يعرف علامة حزم WAW.
  - `devmap nazi_zombie_asylum` → `file not found: D://nazi_zombie_asylum.ff` → `Com_Error(1): Could not find zone` (الخريطة غير مسجلة كخريطة DLC في TU0).
  - حُذف ملف `.env` بعد التجربة (كي لا يعيد devmap عند كل تشغيل).
- **الخلاصة:** يؤكد أن DLC لـ WAW يحتاج Title Update (كما قال WAW-BRINGUP). لا يوجد بديل جاهز.
- **فكرة عمل محتملة (غير مجرَّبة):** في الـ Runtime، تقديم ملف العلامة للحزمة باسم `mappack1.id` + دمج ملفات الحزمة في جهاز القرص D: (كما يفعل فرع MW3 مع "joined") — قد تنجح في جعل `devmap nazi_zombie_asylum` يقرأ الـ .ff، لكن .ff بُني لمحرك الـ TU وقد يفشل. تحتاج تعديل C++ وإعادة بناء (~30 دقيقة) وتجربة.

### D-008 — تجربة الحل البديل في الـ Runtime (2026-12-31 19:50): نجاح جزئي
- **التعديل (غير مُرفع، غير مُلتزَم بعد):** في `runtime/kernel/files.cpp` وُسّع مسار CoD4 (`DeviceOf`: دمج حزم DLC كملفات إضافية على جهاز القرص D:) ليشمل `WAW_TITLE`؛ وفي `runtime/kernel/content.cpp` تُجاب علامة `mappack<n>.id` التي يفحصها تنفيذي WAW بملف الحزمة `dlcmappack<n>.id` (اكتُشف خطأ `size < 15` والصحيح `< 14` وصُلح).
- **النتيجة على الهاتف (v0.1.12 / code 112):**
  - `content: mappack1:\mappack1.id is the package's dlcmappack1.id` → التنفيذي قبِل الحزمة.
  - `devmap nazi_zombie_asylum` → `level: nazi_zombie_asylum` (الـ zone حُمّل من الحزمة عبر الملفات المدموجة) ثم `Com_Error(5): Server script compile error / unknown function`.
- **التفسير:** الـ .ff لخريطة DLC يعتمد على دوال سكربت (GSC) موجودة في ملفات/تنفيذي الـ Title Update — بدون الـ TU يفشل تجميع السكربت. لا يكفي الحل البديل.
- **طلب المستخدم:** تنزيل الـ TU من الإنترنت ودمجه في التطبيق — **مرفوض**: الـ TU محتوى محمي الحقوق من Microsoft/Activision، والمشروع قاعدته عدم شحن أي بيانات لعبة (الحزم من جهاز اللاعب). حتى مع توفره، دعم الـ TU يتطلب إعادة ترجمة تنفيذي الـ TU (T7.3–T7.5).

### D-009 — ترجمة النصوص الجديدة (v0.1.13) — 2026-12-31 20:05
- 41 نصًا (القائمة/التحديات/مركز الأداء) كانت في en+ar فقط → تُرجمت إلى 12 لغة. تحقق آلي للـ placeholders و`%` = 0 أخطاء، ثم اختبار فعلي بلغة ألمانية على الهاتف (`cmd locale set-app-locales`) والعودة للعربية.
- درس: كل فاصلة عليا `'` داخل XML لغة أندرويد يجب هروبها `\'` (التركية كسرت AAPT)؛ `cmd locale set-app-locales <pkg> --locales ''` يعيد لغة النظام.
- ملاحظة: الشريط الجانبي بعرض 86dp — الكلمات الطويلة (EINSTELLUNGEN، Настройки) تحتاج 8.5sp وmaxLines=1.

### D-010 — إصلاح تظليل الشريط الجانبي المزدوج (v0.1.14) — 2026-12-31 20:30
- **المشكلة (من لقطة شاشة المستخدم):** عنصرا «الألعاب» و«الإعدادات» مظلّلان بالأحمر معًا. السبب: `tab_home` كان عليه `bg_entry_selected` ثابتًا في XML، و`select()` يظلّل العنصر المختار الجديد دون إزالة التظليل الثابت.
- **الإصلاح:** إزالة الخلفية الثابتة من XML؛ `select(findViewById(R.id.tab_home))` عند الإنشاء؛ وفي `onResume` إذا كان العنصر المختار ليس الرئيسي يُعاد تحديده ويُعاد نص لوحة «حول اللعبة».
- **التحقق:** بناء v0.1.14 (code 114)، تثبيت، لقطة أولية: تظليل واحد فقط؛ فتح الإعدادات ثم الرجوع: تظليل واحد على «الألعاب» ولوحة «حول اللعبة».

### D-011 — Title Update 7 وصل: توليد التنفيذيين المعدّلين (2026-12-31 20:50)
- **المصدر:** `Download/CallofDutyWorldatWar4156081C_TU7.zip` (18.4 MB) — 5 حزم STFS لنفس الـ TU7 بخمس نسخ قرص (base 0x2,0x3,0x4,0x6,0x8). قرصنا (media `36b8bc5b…17723718`, version/base 8) يطابق **`Title Update 7 - Media ID 17723718`** (`TU_10LC20S_0000010000000.00000000001O8`, 3,698,688 بايت، version 0x8 base 0x8): بداخلها `default.xexp` (825 KB) و`default_mp.xexp` (1.18 MB) و`default.ff` و`patch*.ff` (4 ملفات).
- **الأدوات المبنية (MinGW g++ 16.2 + CMake 3.22.1):**
  - `XenonRecomp/build-mingw/XenonRecomp.exe` و`XenonAnalyse.exe` — بُنيا بعد ترقيع مؤقت لـ `Xbox.h`/`xdbf.h` (GCC يرفض `be<T>` داخل anonymous aggregate) ثم أُعيدا.
  - `xexpatch.exe` و`xexpatch2.exe` (نسخة مُصلحة): مبنيان يدويًا من `tools/xexpatch.cpp` + `XenonUtils/{xex_patcher,xex,image,memory_mapped_file}.cpp` + `libmspack/lzxd` + `tiny-AES`.
- **خطأ في patcher XenonRecomp:** `default_mp.xexp` أعطى `XexFileInvalid (4)` لأن صورة MP **تنكمش** (0x40B0000 → 0x4030000) والـ patcher يحجز حجم الهدف ثم يفكّ ضغط القاعدة كاملة فيفيض. الإصلاح في `xexpatch2`: حجز `max(target, base)` ثم `resize` للحجم النهائي بعد التطبيق.
- **الناتج:** `dlc_in/disc/default_tu7.xex` (50,618,368 بايت، image 0x3040000، entry 0x823A0198، version 0x00000708) و`default_mp_tu7.xex` (67,338,240 بايت، image 0x4030000، version 0x00000708).
- **XenonAnalyse على TU7:** 273 جدول قفز (`dlc_in/waw_tu7_switch_tables.toml`) مقابل 265 في TU0.
- **المتبقي (T7.4–T7.7):** إعداد `WAW.tu7.toml`/`WAWMP.tu7.toml` (عناوين الدوال/المساعدات/setjmp/leaf/fixbounds لـ TU)، كتلة `WAW_TITLE_TU7` في `runtime/title.h`، `LIBRARY_*_UPDATE` + `KitTitle` + `UpdateNeeds` + `Dlc.offered=true`، ثم اختبار Add DLC والخرائط.


### D-012 — دعم Title Update 7 لـ WAW: T7.4–T7.6 (2026-12-31 22:10)
- **T7.4:** `tools/map_waw_tu7.py` (جديد) يربط عناوين كتل WAW في title.h وملفات WAW*.toml من القرص (TU0) إلى TU7 بمطابقة بصمة الكلمات المموّهة للدالة كاملة؛ 11/16 عنوانًا لم تُطابق تلقائيًا فحُدّدت بفحص التعليمات (probe) وتأكيد المستدعين (T_Com_Error بعدد المستدعين 476 مقابل 472؛ دوال UI عبر مستدعي RunOperator/StatWrite/StatsInit المُربَطين؛ T_DATA_ScrVmFrame = 0x85BB3F98+0xC → 0x85AF2F98+0xC). الإعدادان الجديدان يُعيدان الترجمة بـ 0 أخطاء (بعد fixbounds: 38/37 دالة ورقة).
- **T7.5:** كتلتا `WAW_TITLE_TU7` في title.h (قبل كتلتَي القرص) بكل T_/T_DATA_؛ T_ENTRY_POINT ‏0x82398D80 (MP) / 0x823A0198 (SP).
- **T7.6:** install.cpp (بصمتا صورة TU7: SP `ce74b2f5…`، MP `9463e1e3…`؛ MakeUpdatedExecutable للاثنين)، content/kernel (قبول حزمة TU7 وتركيب `update:` — التنفيذي يطلب `update://patch*.ff`)، CMake (wawtu7/wawmptu7)، gradle (LIBRARY_*_UPDATE + KitTitle بـ updateFolder="waw/tu7")، Kotlin (Dlc.offered/takesUpdate، UpdateNeeds: رقم 7 وversionIsNumber=false لأن ترويسة الحزمة = إصدار القرص 8).
- **مشكلة حُلّت:** patcher الأصلي في XenonRecomp يفشل حين تنكمش الصورة (MP في TU7: 0x40B0000→0x4030000). الحل: نسخة مُصلَحة داخل المستودع `runtime/install/xex_patcher_impl.inc` (تُدرَج من xex_patcher_moves.cpp بدل نسخة XenonRecomp) — **دون** لمس رقعة XenonRecomp كي لا يتغير hash الأداة/الـ ABI.
- **اختبار:** بناء v0.1.15 (115) ناجح؛ APK يحوي المكتبات الأربع؛ اختبارات Kotlin: اختباراتنا 26/26 ناجحة (فشلان قديمان: DeviceLostTest/PadButtonSwapTest من تخطيط القائمة المخصص).
- **مفتوح (T7.7):** الهاتف غير متصل بـ adb عند الانتهاء؛ يلزم تثبيت APK ودفع حزمة TU7 إلى files/dlc ثم بناء كود اللعبة على الهاتف واختبار `nazi_zombie_asylum`.


### D-013 — اختبار TU7 الفعلي على الهاتف: نجاح T7.7 (2026-12-31 23:55)
- **ما نجح:** بناء كود اللعبة المحدَّث على الهاتف (wawtu7/wawmptu7، 174 ملفًا، 558.5s) وتشغيل `nazi_zombie_asylum` مع تنفيذي الحملة المحدَّث (بدون `unknown function`) و`mp_subway` مع تنفيذي اللاعبين المحدَّث (بدون أخطاء).
- **ثلاثة إصلاحات لازمة للبناء على الهاتف:**
  1. `Dlc.COMPATIBILITY_PACKS` = 0 لـ WAW.
  2. بصمة ABI يجب أن تُسجَّل من شجرة مُنتَجة بنفس مسار الهاتف: XenonAnalyse → `intext_switch_tables.py` → XenonRecomp **مبني بـ `XENON_RECOMP_USE_ALIAS`** (أداة MinGW السابقة كانت بدونها فلا تُصدر سطر alias، فتختلف كل ملفات `.cpp`) → genshared/gen_kernel_stubs، **مع تنظيف مجلد الشجرة قبل الترجمة** (ملف `ppc_recomp.87.cpp` قديم أفسد البصمة).
  3. جواب العلامة `mappack<n>.id` → `dlcmappack<n>.id` خاص بتنفيذي القرص فقط (`WAW_TITLE && !WAW_TITLE_TU7`)؛ تنفيذي TU7 يعرف `dlcmappack<n>.id` ويركّب الحزمة كـ `mappack2` لـ Map Pack 1. تركه يعمل مع الجواب القديم يعطي `Com_Error(1): PATCH_360ONLY_MISSINGMAP`.
- **تشخيص:** أُضيف مؤقتًا تسجيل بصمات الشجرة في GameBuild (أُعيد) و`tools/ppc_dis.py` (مفكك PPC صغير) لقراءة فحص `PATCH_360ONLY_MISSINGMAP` وخريطة الأعلام (0x10=MP1, 0x20=MP2, 0x40=MP3، 0x2=الأساس).
- **ملفات .env المؤقتة:** لاختبار الأوامر: `files/.env` للحملة و`files/mp/.env` للاعبين (`Title.home`)، حُذفت بعد الاختبار.
- **ملاحظة أدوات:** أداة `XenonRecomp.exe` على الحاسوب تحتاج `-DCMAKE_CXX_FLAGS=-DXENON_RECOMP_USE_ALIAS` وترقيعًا مؤقتًا لـ `XenonUtils/xbox.h` (سطرا be<uint32_t>) و`xdbf.h` (XDBFTitleID) مع GCC، ثم `git checkout` لهما.


### D-014 — Map Packs 2/3 + إعادة تصميم شاشة DLC (v0.1.16) — 2027-01-01
- **Map Pack 2/3:** حزمتا STFS صالحتان (479.76/585.83 MB، title 4156081C). العلامات: `dlcmappack2.id`/`dlcmappack3.id`. خرائط الزومبي: `nazi_zombie_sumpf` (Shi No Numa) و`nazi_zombie_factory` (Der Riese)؛ خرائط اللاعبين: `mp_docks/mp_kwai/mp_stalingrad` و`mp_bgate/mp_drum/mp_vodka`. الثلاث حزم تعمل مع `wawtu7`/`wawmptu7` بلا أخطاء سكربت (تُركَّب drives: mappack1→pack2، mappack2→pack3، mappack3→pack4).
- **حزم DLC تحوي `highmip/` و`Stream/Music/...` خاصة بها**؛ طلبات `mappack1:\highmip\...` التي فشلت في سجل الأسيلم كانت لملفات ليست في الحزمة (غير مانعة).
- **شاشة DLC (DlcActivity + activity_dlc.xml + item_dlc.xml):** تخطيط بعمودين للشاشة الأفقية، بطاقات بأوسمة TU/MAP، علامة الحزمة، حجم بـ `Formatter.formatShortFileSize`، جمل حالة WAW خاصة (`dlc_*_waw`)، `fitsSystemWindows` للعنوان، ونصوص جديدة بـ 14 لغة.
- **درس اختبار:** `LocaleResourcesTest` يرفض وجود أي نص `translatable="false"` في ملفات الترجمات — الوسوم `TU`/`MAP` في `values/` فقط. تحقق سريع: `ET.parse` لكل ملفات strings ثم تشغيل `--tests LocaleResourcesTest` وحده (دقيقة) بدل الاختبار الكامل (5 دقائق).
- **نشر:** مزامنة `source/` عبر `git archive HEAD | tar -x` في استنساخ `waw-port-project`، ثم commit/push بالتوكن وRelease عبر API (أصل APK + `APK versionCode: 116`).


### D-015 — WAW جاهز للمودات: إطفاء فحوص XEX + مجلد mods (v0.1.19) — 2027-01-01
- **القرار (طلب المستخدم):** إطفاء أنظمة حماية XEX لـ WAW (hash/إصدار/ABI) وجعل اللعبة جاهزة للمودات مثل MW3. كل التغييرات تحت `#if defined(WAW_TITLE)` / `Title.isWaw` فلا تتأثر بقية الألعاب.
- **ما أُطفئ:** فحص SHA-256 لتنفيذي القرص/المجلد، فحص SHA-256 لصورة تحديث اللعبة (في `IsUpdateImage` و`ApplyTitleUpdate`)، فحص إصدار XEX، فحص بيان ABI في الـ Runtime (`game_library.cpp`) وفي التطبيق (`GameBuild.takes`/`isKept`/`take`/`recompile`/`run`). أُضيف `install::xex::UpdateMade` (FileFormatInfo: تشفير 0 وضغط 0) للتفريق بين تنفيذي القرص (تُطبَّق عليه الرقعة) وتنفيذي صنعه تحديث (يُؤخذ كما هو).
- **إعادة البناء عند تغيّر التنفيذي:** ملاحظة `.from` بجانب المنسوخ (حجم+وقت ملف مجلد اللعبة) و`.exe` بجانب المكتبة؛ `wanted` يضم العنوان إذا تغيّر التنفيذي؛ `makeFromUpdate` بصمتها تشمل hash تنفيذي القرص.
- **مجلد mods لـ WAW (`runtime/kernel/files.cpp`):** لأن WAW لا يملك مترجم سكربتات (السكربتات داخل fastfiles)، المود = ملفات: `<game>/mods/mods.txt` + `<game>/mods/<name>/...` تُطابق مسار الملف على أجهزة القراءة فقط قبل ملف اللعبة. لا يُقرأ مجلد غير مذكور؛ الأول في القائمة يفوز.
- **دروس:**
  1. اختبارات Kotlin `DiscRefusalTest`/`KitDiscsTest` تفترض رفض التنفيذي المعدَّل — في نكهة wawTu0 تفشل بعد الإطفاء؛ الحل: `assumeFalse(Title.isWaw)` للاختبارات القديمة + اختباران جديدان لسلوك WAW.
  2. `runtime/kernel/files.cpp` عُدّل بعد بناء v0.1.18 (06:25) فلم يحوِه APK المثبَّت (06:37) — لذلك v0.1.19 أُعيد بناؤه وتحقّق من وجود النصوص في `libwaw.so` بـ `strings` قبل التثبيت.
  3. اختبار النقر على الهاتف: لقطات الشاشة 1600×720 لكن العرض المصغَّر 1080 — إحداثيات `input tap` تُضرب في 1600/1080. وللوصول إلى «التعديلات» في «خيارات إضافية» يُسحب داخل القائمة ثم يُنقر.
  4. `adb pull` على Git Bash يحتاج `MSYS_NO_PATHCONV=1` ومسار Windows للهدف.
- **مُتحقَّق:** بناء v0.1.19 (119)؛ 967 اختبار Kotlin (فشلان قديمان فقط)؛ على الجهاز: تنفيذي معدَّل (بايت في الترويسة) → إعادة بناء تلقائية للشجرة والمكتبات → شاشة العنوان 60 FPS؛ مجلد mods: `mods: testmod is on, 1 file(s)` + `mods: testmod replaces the game's file dvar_defaults.cfg` والقائمة الرئيسية تعمل؛ بلا mods.txt لا شيء يُقرأ.
- **مفتوح:** استبدال fastfile كامل/خريطة مود/تنفيذي MP معدَّل لم تُجرَّب؛ النشر على GitHub ينتظر الموافقة.


### D-016 — إكمال اختبار WAW جاهز للمودات: تنفيذي MP معدَّل + استبدال fastfile (2027-01-01 11:20)
- **تنفيذي multiplayer معدَّل:** بايت واحد في حشوة ترويسة `default_mp.xex` (0x7000: 0→1) → التطبيق لاحظ التغيير وبُني على الجهاز عبر «إصلاح / إعادة بناء» → «أعِد بناء اللعبة» (108.1s: recompile wawmp 33.7s، wawmptu7 33.5s) → «متعدد اللاعبين» انطلق من `default_mp.xex` المعدَّل بـ `libwawmptu7game.so` (`generated-code d2e01247…`) ووصل شاشة MULTIPLAYER 60 FPS. ملاحظة: شجرة MP طابقت المتوقَّع (البايت في الحشوة لم يغيّر الكود المولَّد) بخلاف SP سابقًا (`64bc61e8…`) — لا مشكلة.
- **استبدال fastfile:** `code_post_gfx_mp.ff` (7.6 MB من القرص) في `mods/testmod/` + `mods.txt`: `mods: testmod replaces the game's file code_post_gfx_mp.ff` ثم `open D:/code_post_gfx_mp.ff -> .../mods/testmod/code_post_gfx_mp.ff (read-only)` ثم `Loading fastfile 'code_post_gfx_mp'` والقائمة تعمل. بنفس الاسم ملف 64 بايت أصفار → `ERROR: Dirty disk` وتوقّف الرسم ⇒ اللعبة تقرأ ملف التعديل لا ملف القرص.
- **أدوات تشخيص استُخدمت:** `files/game/.env` بـ `MW2_ENGINE_LOG=1` (Com_Printf) و`MW2_TRACE_FILES=1` (سطور `open ... -> ...`)؛ حُذف بعد الاختبار.
- **أتمتة الواجهة:** `uiautomator dump` لمعرفة إحداثيات الأزرار بدقة (1600×720) بدل تخمين النقر: «إصلاح / إعادة بناء» (491,553) → «أعِد بناء اللعبة» (819,425) → «بناء» (800,444)؛ «متعدد اللاعبين» (1405,365). بعد إغلاق حوار البناء لا تُضغط BACK (تخرج من التطبيق) — يُعاد فتح MainActivity.
- **تنظيف:** أُعيد `default_mp.xex` الأصلي وأُعيد البناء (118.5s)، وحُذف `testmod`/`mods.txt`/`.env`؛ الجهاز الآن بحالة نظيفة مطابقة للإصدار.
- **مفتوح:** خريطة مود خاصة (fastfile باسم جديد) ورقعة تحديث من صنع اللاعب — بلا ملفات للاختبار.


### D-018 — إكمال ميزات المودات (v0.1.21): autoexec + zip + حذف + إصلاح عالق حتمي — 2027-01-01
- **الاكتشاف:** عمل الجلسة السابقة كُتب بعد آخر بناء — غير مبني/مختبر. ثلاثة أخطاء compile فيها: `GameMods.readme()` استخدم String بدل File، وإعلان `console::RunLater` مفقود من `console.h` (التُرك تعليقه فقط)، وتوقعات ModsTest قديمة.
- **D-018-أ (درس معماري):** أندرويد يسلّم `onActivityResult` **قبل** `onResume`. أي حارس `generation` على رسالة إكمال بدأت من نتيجة متصفح تسقط حتمًا (refresh في onResume يرفع الجيل بعدها) → حوار تقدم عالق للأبد بينما النسخ تكتمل على القرص. الحارس للشاشة (حالة) لا للأحداث (حوار/رسالة). **الإصلاح:** إزالة الحارس من كتلة الإكمال في `ModsActivity.installFrom`.
- **D-018-ب:** `FileBrowserActivity` يرشّح الملفات إلى صور أقراص فقط؛ ميزة zip في ModsActivity كانت غير قابلة للاستخدام من الواجهة. الإصلاح: `EXTRA_ARCHIVES` يمرَّر من الشاشة، والمتصفح يعرض `.zip` عندئذ + نص `browser_hint_mods` بـ 14 لغة. مستدعو المتصفح الآخرون كما هم.
- **autoexec.cfg للمودات (WAW):** أسطر `set`/`seta` فقط (64/190 حدًا) → `console::RunLater(3.0 + i*0.1)` بعد بدء التشغيل → `Pump` (على `XamInputGetState`) → `Cbuf_AddText`. متحقَّق على الجهاز: السجلات الأربعة ظهرت والأمر وصل الكونسول (`console: queued "seta cg_drawFPS "1"" at 5.12 s`) واللعبة تعمل. cg_drawFPS يُرسم داخل المباراة فقط (ليس في شاشة العنوان).
- **فحص جهاز محدود:** release build لا يقبل `am dumpheap` ولا `kill -3` (Process not debuggable) — التشخيص عن بُعد للحالات العالقة يمر عبر إعادة الإنتاج والسجلات فقط. ومهمة adb push صمتت 31 دقيقة مرة (أُوقفت وأعيدت) — تُراجع مهام الرفع الخلفية دائمًا.
- **حالة الهاتف النهائية:** v0.1.21 (121) مثبت، `mods/waw-test-mod` فقط وmods.txt = waw-test-mod (كما قبل الجلسة).


### D-017 — شاشة التعديلات الأساسية (v0.1.20): مود واحد + إعادة تشغيل — 2027-01-01
- **القرار (طلب المستخدم):** «نسخة بيسي» من المودات بدل منصة Forge: مود واحد مفعّل، والتغيير يدخل اللعبة عند إعادة تشغيلها. بلا أي تغيير في الـ Runtime — الشاشة تكتب mods.txt بسطر واحد والـ Runtime القائم يقرأه عند البدء (`ModFolders` ثابتة لكل عملية).
- **التنفيذ:** `GameMods.kt` (منطق بلا Android: القائمة/active/setActive/install) + `ModsActivity` بنمط شاشة DLC + `item_mod.xml` (نقطة على/عن طريق drawables جديدة) + مدخل القائمة يفتحها لـ WAW فقط + 11 نصًا بـ 14 لغة + `ModsTest` (13 اختبارًا).
- **دروس:** (1) TemporaryFolder.newFolder يفشل عند الاستدعاء الثاني (المجلد موجود) — استخدم folder.root.resolve + mkdirs. (2) `File.renameTo` في Windows لا يستبدل هدفًا موجودًا (الأندرويد rename(2) يستبدل) — احذف الهدف قبل rename في setActive/install، وإلا فشلت الاختبارات على حاسوب Windows. (3) حوار نتيجة التثبيت يعيد استخدام نص mods_installed («في مجلد اللعبة») — الصياغة أعم قليلًا من mods.
- **مُتحقَّق على الجهاز:** التثبيت عبر الشاشة من متصفح الملفات، الاختيار بنقرة (mods.txt = سطر واحد)، والحملة قرأت المود (`mods: waw-test-mod is on, 1 file(s)`).
- **مفتوح:** انهيار ظهر أثناء الاختبار ليس من تطبيقنا — `com.android.virtualization.terminal` (Terminal/VM النظام) رمى "Non-protected VMs are not supported on this device" عند تمرير إصبع قرب حافة الشاشة؛ خارج نطاقنا.

### D-019 — نشر v0.1.21 ثم مود «مستويات الزومبي» v0.1.22 — 2027-01-01
- **نشر v0.1.21 (بموافقة المستخدم):** كوميت `89a145b9` في `waw-recomp`؛ مزامنة `waw-port-project` كوميت `763b09d` مدفوع إلى main؛ Release `v0.1.21` (id 506655747) بأصل `waw-recomp-v0.1.21.apk` (10,604,424 بايت، SHA-256 `c80a3c95…` مطابق عن بُعد) + `APK versionCode: 121`. تحقق raw (RunLater، EXTRA_ARCHIVES) ثم حُذف الاستنساخ. ملاحظة: هوية git لم تكن مضبوطة في الاستنساخ — `user.name=abde/user.email=abde@local` محليًا.
- **تحليل جدول حقول السكربت (SP TU7):** من `waw/tu7/default.pe` (صورة خام VA−0x82000000): إدخالات 24 بايت {type, flags, setter, getter, name_ptr, offset}؛ score +0x20BC، kills +0x20C0، مع headshots/downs/revives/assists (إحصاءات الزومبي). score/kills بلا setter (يكتبهما الـ VM مباشرة) ⇒ لا hook — الحل قراءة ذاكرة.
- **مود zombie-levels:** Runtime `waw_zombie_levels.cpp` (WAW SP فقط): ماسح معاير (يبحث 500 في الكومات 0x87000000–0xC0000000 عبر memchr، فلاتر مضاعفات 10 + استقرار، قفل بعد تغيرين، ثم قراءة score/kills كل 200ms؛ قتل = ارتفاع ≥50) + ملف حالة `<game>/.zombie-levels`؛ إعادة تهيئة من خطاف Cbuf في `waw_zombies.cpp` لأوامر `map/devmap nazi_zombie*`؛ أندرويد: `ZombieLevels.kt` + عرض أخضر «المستوى N» في GameActivity + `zombie_level` ×14 + `ZombieLevelsTest`. zip للتركيب: `downloads/zombie-levels.zip`.
- **حالة:** v0.1.22 (code 122) بُني بنجاح (المكتبات تحوي السلاسل)، اختبارات Kotlin ناجحة — **بانتظار اختبار الهاتف (الهاتف كان مفصولًا عن adb).**

### D-020 — مود zombie-levels: التشخيص والنجاح على الجهاز (2027-01-01)
- **3 دروس حاسمة:** (1) ذاكرة الضيف في هذا الـ Runtime **big-endian** (PPC) — أي قراءة مباشرة من مضيف little-endian تحتاج `__builtin_bswap32` (وإلا 500 تصبح 0xF4010000). (2) نطاق المسح يجب أن يشمل ذاكرة الصورة (0x82000000+) لا الكومات فقط. (3) القفل على «تحرك مرتين بمضاعفات 10» وحده يكفي للانخداع بعدّاد تحميل — أُضيف شرط عضوية مصفوفة اللاعبين (خطوة gclient = **0x20DC** في نسخة SP، score +0x20BC، kills +0x20C0؛ ≥3 مرشحين جيران ضمن ±0x40000 + حقل القتل 0..50).
- **النتيجة المُتحقَّقة:** `locked on 82ABCCBC` ثم `level 1/2 (score +70, the game's kills +1)` والعرض الأخضر «المستوى 2» ظاهر في اللقطة. العدّاد الرسمي `kills` في gclient هو مصدر العدّ الدقيق (الإصابات +10 لا تحسب؛ القتل +60 أو أكثر).

### D-021 — قفزة المود (v0.1.23): خبرة الهيدشوت + best + دوران القفل — 2027-01-01 21:30
- **حقل headshots (+0x20D0) في جدول حقول العميل SP** يتحرك +1 مع كل هيدشوت قتل — استُعمل للخبرة (هيدشوت = مستويان) بدل الاستنتاج من مقدار النقاط (غامض مع دمج الإصابات +10).
- **العدّ مقفول على killsMove > 0** — هذا وحده يمنع أي تضخيم من المؤقتات (مؤقّت مللي ثانية داخل منطقة المصفوفة تحرك +500/استطلاع وأدخل 27 مستوى زائفًا في بناء سابق).
- **دوران القفل:** عنوان يتغير >80% من 12 استطلاعًا أو يرى 3+ أحداث قتل في النقاط بلا killsMove → قائمة سوداء → `TryRotate()` يقفل المرشح المؤهل التالي (changes ≥ 2 + InClientArray). متحقَّق: التدوير من AE4F02C4 إلى 82ABCCBC تم تلقائيًا والعدّ صار دقيقًا.
- **best:** يُقرأ من ملف الحالة عند كل خريطة جديدة ويُكتب في كل تحديث؛ حذف الملف يصفّره.
- مؤقت ms يعطي +500/استطلاع بالضبط (500 ms) — بصمة تفرّق المؤقتات عن النقاط فورًا.

### D-022 — المود الجانبي lite-graphics (v0.1.24) — 2027-01-01 23:40
- **أسماء dvars من اللعبة نفسها:** استخراج سلاسل `r_*` من `waw/tu7/default.pe` (253 dvar) — `r_fullbright` موجود، بينما `r_glowAllowed`/`r_sm_enable` ليسا من هذه النسخة (الصواب: `r_glow`، `r_blur_allowed`، `r_filmEnable`، `r_motionblur_enable`، `r_specularColorScale`).
- **autoexec بعد الخريطة:** r_fullbright مقفول cheat حتى devmap، وإعدادات الخريطة تُصفّر ما قبلها → `kernel::QueueModAutoexecLater(12/26 ث)` من خطاف map/devmap. تعريف `ModState/ModsNamed/ModAutoexec` في kernel.h وتنفيذها في kernel.cpp (قراءة واحدة لـ mods.txt + autoexec لكل مود).
- **الظلال:** `renderer.cpp:606` كان `static const bool noShadow = env::Flag("MW2_NO_SHADOW")` — أُضيف `|| kernel::ModsNamed("lite-graphics")` (يسقط مسار الظل و512 MB).
- **تعدد المودات:** الشاشة تكتب mods.txt عدة أسطر (نقرة = تفعيل/إطفاء)؛ الـ Runtime يقرأها كلها أصلاً؛ بوابة zombie-levels صارت `ModsNamed` (أي سطر).
- **التثبيت على الهاتف معلق (انفصل adb).**
