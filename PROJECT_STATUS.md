# PROJECT_STATUS.md

**آخر تحديث:** 2026-12-31 (بعد فحص الجهاز وتجهيز الأدوات)

## المرحلة الحالية

**المرحلة 0 — التحقق على الجهاز: جارية.**
- [x] فحص الجهاز عبر ADB (مكتمل)
- [x] استنساخ المستودع وتنزيل APK ‏v0.1.6 (مكتمل)
- [ ] تثبيت APK على الجهاز (متوقف: يجب إزالة نسخة debug أولًا + مساحة القرص)
- [ ] بناء كود اللعبة على الجهاز (متوقف: مساحة القرص)
- [ ] القياسات (إطارات، حرارة، ذاكرة)

## نسبة الإنجاز

| المحور | النسبة | ملاحظة |
|---|---|---|
| دراسة المشروع المرجعي | 100% | تقرير في `REPORT_REFERENCE_PROJECT.md` |
| تحليل توافق الجهاز (نظري) | 90% | ينقص إصدار سائق Mali الفعلي |
| البناء والتشغيل على الجهاز | 0% | لم يبدأ — ينتظر الموافقة |
| الضبط والأداء | 0% | |
| إصلاحات الرسم/الكود | 0% | |
| **الإجمالي** | **~15%** | |

## المهام المكتملة

- [x] فحص وجود المستودع `yassinsolim/waw-recomp` وحالته (69 نجمة، 3 تفريعات، 8 قضايا، GPL-3.0، آخر دفع 2026-12-27).
- [x] قراءة الشجرة الكاملة (2009 عنصرًا) وتصنيف الوحدات.
- [x] قراءة README و`WAW-BRINGUP.md` و`ANDROID-ARCHITECTURE.md` و`TESTING-MALI.md` و`ondevice-build.md` و`docs/android.md` (أقسام Mali والعتاد والأداء) و`HANDOFF.md` و`.recomp.json` و`config/WAW.toml` و`AndroidManifest.xml` و`build.gradle.kts` و`DriverGate.kt`/`GraphicsPreflight.kt`.
- [x] التحقق من عدم وجود أي محاكي في المسار (إعادة ترجمة ثابتة + Runtime).
- [x] التحقق من إصدارات الإصدارات وأحجامها (v0.1.6، 15.6 MB).
- [x] **التحقق من الـ ISO المحلي:** الحجم 7,835,492,352 بايت، SHA-256 = `6064e91ab3acd7b7795d97df60b04e2cad1e0dbfaaa1653b1799cf6c195a8f3e` — مطابق للقرص المرجعي (USA/Europe 2008، بدون Title Update).
- [x] إعداد التقرير العربي وملفات الإدارة الخمسة.

## المهام الجارية

- لا شيء. ننتظر موافقة المستخدم على خطة التنفيذ.

## المشاكل والقيود

| # | المشكلة | الخطورة | الحالة |
|---|---|---|---|
| 1 | جهاز المستخدم (Helio G200 / Mali-G57 MC2 / Android 16) غير مختبر في المشروع | عالية | يحتاج قياسًا |
| 2 | إصدار سائق Mali على Android 16 غير معروف (قد يكون r32p1 → مسار smaller-set) | عالية | يُقرأ من سطر `device:` |
| 3 | الأداء المتوقع متوسط/منخفض (~15–30 إطارًا/ث تقديرًا) | متوسطة | يحتاج قياسًا |
| 4 | الحرارة في هاتف نحيف وجلسات طويلة | متوسطة | يحتاج قياسًا |
| 5 | اللعبة لم تُلعب كاملة، الحفظ مُتحقَّق في نقطة واحدة، لا DLC | متوسطة | قيود معروفة في المشروع |
| 6 | مشاكل رسم في أوراق الشجر والبحر | منخفضة | إصلاحات موجودة على فرع `waw-ocean`، غير مُتحقَّقة على Mali |
| 7 | لا استهداف لـ API 36 | منخفضة | ليس مانعًا للتشغيل الجانبي |

## نتائج الاختبارات — خط الأساس (التطبيق الرسمي v0.1.6) — 2026-12-31

**البناء على الهاتف:** نجح. اكتُشف الـ ISO تلقائيًا في Download، تحقق منه بالـ SHA-256، وبنى كود اللعبة في **~9 دقائق**.

**السائق والاختبار الذاتي (من launcher.log):**
- `Mali-G57 MC2 (vendor 0x13B5 device 0x90930010), Mali-G57 MC2 v1.r54p1-12eac0…, Vulkan 1.3.303`
- الاختبار الذاتي: **نجح** — كل اختبارات حالة العمق/الرسم بعد ربط الأنبوب "kept".
- "the phone's own driver has every feature the renderer needs".

**سطر device (من game.log):**
- `renderer: ready on Mali-G57 MC2, depth D24S8, 384 MB frame arena and a shadow of guest memory behind it`
- fallbacks: **BC تُفك برمجيًا** (السائق لا يعاينها)، draw record a pixel (افتراضي Mali)، pixel constants a uniform block، بلا multi-draw.
- المشهد 1024×600 ديناميكي حتى 430×252. الشاشة 120 Hz والحد تلقائي 120 بخطوات 120/90/72/60/45/30.

**الإطارات المقاسة (عدّاد اللعبة):**

| المشهد | FPS |
|---|---|
| القائمة الرئيسية | **117** |
| Nacht der Untoten — لعب (جولات مبكرة) | **40 / 28 / 37 / 25 / 27** (25–40) |
| عنق الزجاجة | الرسوميات ("مقيّد بسرعة الرسومات") |

**الاستنتاج:** أداء أفضل بوضوح من Mali-G57 MC1 في المشروع (16–18)، وأفضل من التقدير (20–30): الجهاز يقارب 25–40 إطارًا/ث في Zombies والقوائم ~117. عنق الزجاجة هو الشريحة الرسومية نفسها.

## فحص الجهاز الفعلي (ADB) — 2026-12-31

| البند | القيمة |
|---|---|
| الطراز | **Infinix X6885** (وليس X6886 كما في الطلب) — Android 16 (API 36) |
| البناء | `BP2A.250605.031.A3` — تحديث أمني 2026-11-05 |
| المعالج | MT6789، 8 أنوية (حتى 2.0 GHz للصغيرة و2.2 GHz للكبيرة)، ABI ‏`arm64-v8a` فقط |
| الذاكرة | 7.87 GB (المتاح وقت الفحص 2.26 GB) |
| حجم الصفحة | **4096 بايت** (لا مشكلة 16 KB) |
| الرسوميات | `ro.hardware.vulkan=mali`، Vulkan **1.3.0** (0x403000)، OpenGL ES 3.2 |
| **سائق Mali** | **r54p1-12eac0** (مستخرج من `/vendor/lib64/egl/mt6789/libGLES_mali.so`) |
| الشاشة | 1080×2400 فعليًا، لكن **مُتجاوَز إلى 720×1600 @274dpi** |
| التخزين | 224 GB، **المتاح 4.3 GB فقط (99% ممتلئ)** — لا بطاقة SD |
| ISO على الجهاز | **لا يوجد** WAW (يوجد Black Ops 7.8 GB وWin10 ISO في Download) |
| التطبيقات المثبتة | `com.waw.recomp` **0.1.0-infinix (debug، versionCode 1، 2026-12-27)**، `com.recomp.toolchain` **v3** (المطلوب = 3 ✓) |
| بيانات التطبيق | مجلد `game` فارغ (ملف اختبار كتابة فقط) — لا كود لعبة مبني |

### ما يعنيه سائق r54p1 لجهازك

- **لا** مسار `smaller-set` (ذاك لـ r32p0–r34p0).
- **نعم** Dynamic Rendering، مخزن الأنابيب يُحفظ بين الجلسات، **BC تُعاينها الشريحة** (أسرع من الفك البرمجي).
- **نعم** ظل ذاكرة الضيف (~0.5 GB إضافية) لأن الذاكرة > 6 GB والسائق ≥ r44 — يمكن إيقافه بـ `MW2_NO_SHADOW=1`.
- **لا** خطأ Arm ‏3809538 (r38p0–r44p0).
- الاختبار الذاتي للتطبيق سيؤكد كل ذلك في سطر `device:`.

## عوائق حالية

| # | العائق | الحالة |
|---|---|---|
| B1 | نسخة debug قديمة تمنع تثبيت الرسمية | ✅ حُلّت — أُزيلت ورُكّبت v0.1.6 الرسمية |
| B2 | المساحة الحرة | ✅ حُلّت — 16 GB حرة بعد تفريغ المستخدم، والـ ISO نُقل إلى الهاتف (Download/waw.iso) |

## المستودع الرسمي على GitHub (2026-12-31 — قرار المستخدم)

**`https://github.com/abde00037-lang/waw-port-project`** هو المستودع الوحيد المرجعي:
- التطبيق يتلقى **التحديثات** من صفحة Releases فيه (`waw-recomp-<tag>.apk` + `APK versionCode: N`).
- تُرفع فيه المشاريع/الإصدارات.
- **الإصدارات الأقدم تبقى فيه للرجوع** إذا حدث خطأ كبير وطلب المستخدم الرجوع لإصدار أقدم.
- قائمة التحديات: `https://raw.githubusercontent.com/abde00037-lang/waw-port-project/main/github/challenges.json`.

| المستودع | الحالة |
|---|---|
| `waw-port-project` | ✅ حيّ (المشروع كاملًا: 1743 ملفًا، 79.4 MB) — **المرجعي** |
| `waw-port` (القديم) | ❌ حُذف من الحساب (كان فيه تحديات + Release ‏v0.1.8) — عُدّلت الروابط في الكود: `UPDATE_REPO` و`ChallengesFeed.url` |

**تمّ (2026-12-31 16:00):** بُنيت v0.1.9 (code 109) بالعناوين الجديدة، ونُشرت Release في `waw-port-project` (`waw-recomp-v0.1.9.apk` + `APK versionCode: 109`)، وثُبّتت على الهاتف مرة واحدة يدويًا (adb install -r). مُتحقَّق على الجهاز: v0.1.9 تعمل، وشاشة التحديات جلبت القائمة من العنوان الجديد (6 تحديات، آخر تحديث 2026-12-31). من الآن التحديث الذاتي يقرأ من `waw-port-project`.

## تحديث الواجهة — تحدّي الواجهة (2026-12-31 17:40)

**الحالة:** مبنية ومُثبّتة على الهاتف ومُختبرة فعليًا — **رُفعت إلى GitHub بموافقة المستخدم (2026-12-31 18:30)**: كوميت `f45f08c` في `waw-port-project` + إصدار `v0.1.11` بأصل `waw-recomp-v0.1.11.apk` (6,936,202 بايت) + `APK versionCode: 111` في الوصف. مُتحقَّق عبر API: الملفات موجودة، `Discord.kt`/`DiscordTest.kt` محذوفان، والأصل متاح للتنزيل.

### النسخة
- APK محلي مبني من المصدر: `versionCode 111`، `versionName 0.1.11 (local)` (إصدار `assembleWawTu0Release`، بلا سائق Turnip المرفق). الحجم ~6.9 MB.

### ما تغيّر
1. **حُذف نظام الانضمام إلى Discord بالكامل**:
   - حُذف زر `entry_discord` من التخطيط ومن `MainActivity`، وحُذف الزر المحايد من حوار "حول" (`About.kt`).
   - حُذف الملف `Discord.kt` واختبار `DiscordTest.kt`.
   - أُزيلت النصوص `entry_discord` و`discord_detail` من جميع ملفات اللغات (14 ملفًا). **تحقّق:** لا وجود لأي مرجع في المصدر (`grep` فارغ).
2. **تخطيط جديد كليًا مطابق للنموذج الذي أرسله المستخدم** (`activity_main.xml`):
   - **شريط جانبي** على اليسار: الألعاب (نشط)، الإعدادات، حول اللعبة، إحصائيات (مركز الأداء)، خروج — بأيقونات vector.
   - **Hero**: "CALL OF DUTY" + "WORLD AT WAR" + خط قرمزي + السطر التقني، والحالة، وزر **العب** قرمزي مضغوط مع أيقونة تشغيل، وسطر "بدء اللعبة الآن"، وشرائح اللعب (متعدد اللاعبين / البوتات / NAZI ZOMBIES).
   - **لوحة "حول اللعبة"** بإطار قرمزي تتحدث مع العنصر المختار.
   - **ثلاث بطاقات**: خيارات إضافية (قائمة قابلة للتمرير بأيقونات لكل الإدخالات المتبقية: الإبلاغ، البحث عن تحديثات، إصلاح، السجل، التحديات، الإنجازات، برنامج الرسومات، التعديلات، DLC، TU6)، معلومات اللعبة (اللغة الفعلية، اللاعبون، الأوضاع، الإضافات)، إعدادات سريعة (مفتاحان حقيقيان: التشغيل عند الفتح + وضع ملء الشاشة).
   - **شريط سفلي**: الأصول + رقم الإصدار + معلومات الجهاز.
   - **ألوان التطبيق كاملة**: تحوّل من البرتقالي/الكحلي إلى قرمزي `#E04B3F` + حبر داكن `#0B0B0C` + نص عظمي (يشمل الشاشات الأخرى: الإعدادات، التحديات، مركز الأداء).
3. **تعديلات كود مساندة**:
   - `MainActivity.sizeLeftColumn()` لم يعد يُستدعى (أوزانه القديمة كانت تُفسد التخطيط الجديد)؛ أزرار `play` بلا سهم مزدوج.
   - إعداد جديد `Prefs.immersive` (مفتاح `launcherImmersive`) لخيار "وضع ملء الشاشة" يخفي/يُظهر أشرطة النظام.

### نتائج الاختبار الفعلية على الهاتف (Infinix X6885)
| الاختبار | النتيجة |
|---|---|
| البناء من المصدر | ✅ BUILD SUCCESSFUL (عدة مرات، آخرها بعد إصلاح استعادة ملء الشاشة) |
| التثبيت عبر adb (تحديث فوق الإصدار السابق) | ✅ Success (حزمة كود اللعبة المبنية بقيت سليمة) |
| فتح التطبيق | ✅ يفتح القائمة الرئيسية بلا أي تعطل (لا FATAL في logcat) |
| ظهور التخطيط الجديد (شريط جانبي + hero + 3 بطاقات + شريط سفلي) | ✅ مطابق لبنية النموذج، بالعربية RTL |
| غياب مدخل Discord | ✅ غير موجود في القائمة |
| مدخل الإعدادات من الشريط الجانبي | ✅ يفتح `SettingsActivity` |
| مدخل "حول اللعبة" | ✅ يفتح حوار "حول" بزرّين فقط (إغلاق / فتح على GitHub) — بلا Discord |
| مفتاح "وضع ملء الشاشة" (تشغيل/إيقاف) | ✅ يخفي أشرطة النظام عند التفعيل ويُعيدها عند الإيقاف (تم التحقق بالصور) |
| الإدخالات الأخرى | الإدخالات تحتفظ بمستمعي النقر الأصليين في `MainActivity` دون تغيير (لم يُنقر عليها واحدًا واحدًا في هذه الجولة — **لم تُختبر جميعها** بصراحة) |

### الملاحظات/القيود المعروفة في الواجهة الحالية
- عند اختيار عنصر من القائمة يتغير لون الصف إلى قرمزي، لكن لون أيقونته لا يتغير (تباين مقبول).
- زر اللعب يعرض سطرين ("العب" / "الحملة") لأن `MainActivity` يبني النص هكذا؛ الخلفية الافتراضية تُظهر توهجًا قرمزيًا خافتًا لأن صورة الغلاف من القرص غير متاحة في سياق التشغيل الحالي.

## تحديث الترجمات — v0.1.13 (code 113) — 2026-12-31 20:05

- **الترجمة:** أُضيفت ترجمات الـ 41 نصًا الجديد (القائمة الجديدة + التحديات + مركز الأداء) إلى 12 لغة: de, es, fr, in, it, ja, ko, pl, pt-rBR, ru, tr, zh-rCN (13 ملفًا بما فيه ar). تحقّق آلي: 0 مفقود، 0 اختلاف في العناصر النائبة `%1$d/%2$d/%1$s` وعلامات `%`.
- **إصلاح:** فاصلة عليا غير مهروبة في التركية (`GitHub'ında`) كسرت AAPT → هُرّبت. وتصغير خط الشريط الجانبي إلى 8.5sp مع `maxLines=1` لأن "EINSTELLUNGEN" كانت تنكسر سطرين.
- **الاختبار الفعلي:** بُني APK (BUILD SUCCESSFUL)، ثُبّت، حُوّلت لغة التطبيق عبر `cmd locale set-app-locales com.waw.recomp --locales de-DE` → الواجهة بالألمانية كاملة (صُوّرت)، ثم أُعيدت إلى لغة النظام (العربية) → سليمة (صُوّرت).
- **مُرفق مع نفس الإصدار:** تعديل الـ Runtime التجريبي لـ DLC (d17c93e0) — غير مكتمل (السكربتات تحتاج TU) لكنه غير ضار ويجعل zone الخريطة يُحمَّل إن وُجدت حزمة.
- **الحالة:** مُلتزَم محليًا (58b3af77)؛ الرفع إلى `waw-port-project` وإصدار v0.1.13 أدناه.

## الخطوة القادمة (بعد قرار المستخدم)
- إما تعديل ملاحظات الواجهة حسب رأي المستخدم، وإما (بموافقته) `commit` + `push` إلى `waw-port-project` ونشر APK كإصدار `v0.1.11` في Releases ليصل للتطبيق كتحديث ذاتي.


## إصلاح v0.1.14 (code 114) — تظليل الشريط الجانبي — 2026-12-31 20:30
- **الخطأ:** تظليل أحمر مزدوج لعنصري «الألعاب» و«الإعدادات» في الشريط الجانبي (لقطة شاشة من المستخدم).
- **السبب:** خلفية `bg_entry_selected` ثابتة على `tab_home` في XML + `select()` لا يزيلها.
- **الإصلاح:** إزالة التظليل الثابت، اختيار `tab_home` برمجيًا عند الإنشاء، وإعادة اختياره في `onResume` مع إرجاع لوحة «حول اللعبة».
- **التحقق:** بُني، ثُبّت، لقطة قبل التنقل (تظليل واحد)، فتح الإعدادات ثم الرجوع (تظليل واحد على «الألعاب» + لوحة «حول اللعبة»).


## Title Update 7 لـ WAW — T7.4–T7.6 مكتملة (2026-12-31 22:10)

**الحالة:** الكود والإعدادات والبناء والاختبارات على الحاسوب **مُتحقَّق منها**؛ اختبار الهاتف (T7.7) **متوقف: الهاتف غير متصل بـ adb حاليًا** (`adb devices` فارغ، ولا جهاز Android ظاهر في PnP).

### ما أُنجز
1. **T7.4 — الإعدادات:**
   - `config/WAW.tu7.toml` و`config/WAWMP.tu7.toml`: نُسخا من WAW/WAWMP وأُعيد اشتقاق كل العناوين بواسطة `tools/map_waw_tu7.py` (جديد، على نمط `map_bo2_tu18.py`): 37 دالة/بيانات لـ SP و54 لـ MP، مع تجاوزات يدوية مؤكَّدة بالتعليمات والمستدعين (T_Com_Error، دوال UI، T_DATA_ScrVmFrame = 0x85AF2F98+0xC، …). المعاملات: `restgprlr_*`/`savegprlr_*`/`restfpr_*`/`savefpr_*`/`restvmx_*`/`savevmx_*`/`setjmp`/`longjmp`، معالجات الاستثناء `8246FE68`/`8248F52C` (SP) و`82444458`/`824637E4` (MP).
   - `XenonAnalyse` على `default_tu7.xex` (273 جدول) و`default_mp_tu7.xex` (250 جدول) → `config/waw_switch_tables.tu7.toml` و`config/wawmp_switch_tables.tu7.toml` (مُولَّدة، مُتجاهَلة في git).
   - `tools/fixbounds.py` اشتقّ 38 دالة ورقة (SP) و37 (MP) من سجل XenonRecomp → أُضيفت إلى الإعدادين. **إعادة الترجمة: 0 تعليمات مجهولة و0 أخطاء جداول قفز للملفين.**
   - `config/abi/wawtu7` و`config/abi/wawmptu7`: `generated_code.sha256` (a0dedf99… / 9134a0ca…)، `ppc_config.h`، `kernel_imports.list` (238/237 استدعاء نظام).
2. **T7.5 — `runtime/title.h`:** كتلتا `WAW_TITLE_TU7` (MP ثم SP) قبل كتلتَي القرص، بكل العناوين المربوطة (T_ وT_DATA_) وT_ENTRY_POINT ‏0x82398D80 (MP) / 0x823A0198 (SP).
3. **T7.6 — التطبيق والبناء:**
   - `runtime/install/install.cpp`: بصمتا صورة TU7 (SP `ce74b2f5…`، MP `9463e1e3…`)، `default.xexp`/`default_mp.xexp`، رسائل TU7، `MakeUpdatedExecutable`؛ `runtime/install/xex_patcher_impl.inc`: نسخة من patcher تقبل صورة تنكمش (صورة MP في TU7 تنكمش 0x40B0000→0x4030000).
   - `runtime/kernel/content.cpp` + `kernel.cpp`: حزمة TU7 تُقبل كتحديث، وتُركَّب كقرص `update:` (التنفيذي يطلب `update://patch*.ff`).
   - `CMakeLists.txt` + `cmake/android.cmake`: عنوانا `wawtu7`/`wawmptu7` ومكتبتا runtime إضافيتان.
   - `android/app/build.gradle.kts`: `LIBRARY_SP_UPDATE=wawtu7` و`LIBRARY_MP_UPDATE=wawmptu7`، و`KitTitle` لـ wawtu7/wawmptu7 (`updateFolder="waw/tu7"`).
   - Kotlin: `Dlc.offered=true` لـ WAW، `Dlc.takesUpdate` تشمل WAW، `UpdateNeeds.WORLD_AT_WAR` (رقم 7، versionIsNumber=false لأن ترويسة الحزمة تحمل إصدار القرص: 8 لقرصنا، 2/3/4/6 لطبعات أخرى).
4. **الاختبار على الحاسوب:**
   - بناء `assembleWawTu0Release` (v0.1.15، versionCode 115): **BUILD SUCCESSFUL**، APK 10.5 MB يحوي `libwaw.so`، `libwawmp.so`، `libwawtu7.so`، `libwawmptu7.so`.
   - اختبارات Kotlin (`testWawTu0ReleaseUnitTest`): 965 اختبارًا، **2 فشل قديمان غير مرتبطين** (DeviceLostTest — تخطيط القائمة المخصص، وPadButtonSwapTest — GameActivity)؛ اختباراتنا الجديدة كلها ناجحة: UpdateNeedsTest 11/11 (1 متخطى)، SetupStepsTest 6/6، KitDiscsTest 9/9.

### المتبقي (T7.7 — يحتاج الهاتف)
- توصيل الهاتف بـ adb ثم: تثبيت APK، دفع حزمة TU7 (`dlc_in/tu7/Title Update 7 - Media ID 17723718/TU_10LC20S_0000010000000.00000000001O8`) إلى `files/dlc/` (بجانب MP1 الموجود)، فتح شاشة DLC → زر البناء (GameBuild يبني libwawtu7game.so/libwawmptu7game.so على الهاتف، ~9 دقائق لكل ملف)، ثم تشغيل خريطة `nazi_zombie_asylum` ومراقبة game.log (غياب unknown function).
- ملاحظة: يجب أن يطابق hash الشجرة على الهاتف `a0dedf99…`/`9134a0ca…`؛ إن اختلف فسيُرفض البناء برسالة ABI (غير مُختبَر بعد على الهاتف).


## T7.7 — اختبار Title Update 7 على الهاتف: **نجح** (2026-12-31 23:55)

**الجهاز:** Infinix X6885 (MT6789 / Mali-G57 MC2 / Android 16)، APK v0.1.15 (code 115) المبني أعلاه.

### ما جرى
1. **تثبيت APK** v0.1.15 ودفع حزمة TU7 (`TU_10LC20S_0000010000000.00000000001O8`) إلى `files/dlc/` بجانب Map Pack 1.
2. **شاشة DLC:** الحزمة ظهرت باسم «Call of Duty: World at War Title Update #7 · تحديث اللعبة»، وزر «أنشئه الآن» بنى كود اللعبة المحدَّث على الهاتف: `done, started by the player, 558.5 s` — recompile wawtu7 35.4s، wawmptu7 33.5s، compile 174 ملفًا (245.6s + 243.0s)، link 0.8s. **مطابقة ABI ناجحة** بعد إعادة إنتاج الشجرة بنفس مسار الهاتف (انظر الأخطاء أدناه).
3. **Zombies — `nazi_zombie_asylum` (Map Pack 1) مع تنفيذي الحملة المحدَّث `wawtu7`:**
   - `content: mounted update: on the title update's package` ثم `file not found: mappack1:\mappack1.id` ثم `Mounted drive mappack1: as mappack 2` (تنفيذي TU7 يعرف العلامة الصحيحة `dlcmappack1.id`).
   - `level: nazi_zombie_asylum` → `Loading fastfile nazi_zombie_asylum_load / _patch / nazi_zombie_asylum` → `Server: nazi_zombie_asylum` → `CLIENT SPAWN 0` → `G_WriteGame 'autosave\nazi_zombie_asylum-zombie_start'`.
   - **لا يوجد `unknown function` ولا `Server script compile error`.** صورة الشاشة: الخريطة تُرسم (غرفة المصح/السرير، الحواجز، HUD 500 نقطة، مسدس) مع أزرار اللمس؛ إطارات ~17–22 FPS. استمرت بلا انهيار (تحقّق بعد > 90 ثانية، العملية حيّة).
   - ملاحظات غير مانعة في السجل: طلبات `mappack1:\highmip\...` و`mappack1:\stream\music\...\mx_wave_1.xma` غير موجودة (الحزمة لا تحوي highmip/stream؛ الخريطة تعمل بجودة نسيج أدنى)، و`Com_Error(7)` برسالة فارغة بعد `sv_saveOnStartMap is read only` (اللعبة تابعت وعملت)، و`Could not find script 'clientscripts/_zombie_mode'`.
4. **Multiplayer — `mp_subway` (Map Pack 1) مع `wawmptu7`:** من زر «متعدد اللاعبين» في المشغّل: `--- WaW multiplayer (title update 7) ---`، `mounted update:`، `Mounted drive mappack1: as mappack 2`، `level: mp_subway`، `Server: mp_subway`، `Loading fastfile mp_subway_load/_patch/mp_subway`، ثم شاشة اختيار الفريق «Station» وخريطة المخطط — **0 أخطاء** في السجل.

### أخطاء اكتُشفت وأُصلحت أثناء الاختبار
| # | الخطأ | السبب | الإصلاح |
|---|---|---|---|
| 1 | شاشة DLC تعرض «6 حزم مفقودة» لـ WAW | `Dlc.COMPATIBILITY_PACKS` تُرجع 6 لغير BO3/BO2 | `if (Title.isBo3) 2 else if (Title.isBo2 \|\| Title.isWaw) 0 else 6` |
| 2 | بناء كود TU7 على الهاتف يفشل: `generated-code` مختلف | (أ) أدوات الهاتف تُضيف جداول `intext_switch_tables` قبل الترجمة، (ب) أداة XenonRecomp على الحاسوب كانت مبنية بدون `XENON_RECOMP_USE_ALIAS` (لا تُصدر سطر `alias`)، (ج) ملف قديم `ppc_recomp.87.cpp` بقي من محاولة سابقة فدخل البصمة | أُعيد بناء XenonRecomp بـ `-DXENON_RECOMP_USE_ALIAS` (MinGW + ترقيع مؤقت لـ xbox.h/xdbf.h ثم أُعيدا)، وأُعيد توليد الشجرة من صفر بنفس ترتيب الهاتف (XenonAnalyse → intext → XenonRecomp → genshared) فطابقت ملفات الهاتف 100% (90/90 بصمة) والبصمة النهائية: wawtu7 `d95b7c0c…`، wawmptu7 `d2e01247…` |
| 3 | `Com_Error(1): PATCH_360ONLY_MISSINGMAP` عند devmap لخريطة DLC | جواب الـ Runtime القديم (`mappack1.id` → `dlcmappack1.id`) كان لتنفيذي القرص فقط؛ تنفيذي TU7 عرفه فسلك مسار «mappack 1» القديم ولم يسجّل الحزمة كـ `dlcmappack1` | حُصر الجواب في `content.cpp` على `#if defined(WAW_TITLE) && !defined(WAW_TITLE_TU7)` — تنفيذي TU7 الآن يفحص `mappack1.id` (غير موجود) ثم `dlcmappack1.id` فيركّب الحزمة كـ mappack 2 ويسجّل `dlcmappack1` |

### القيود/الملاحظات المفتوحة
- خرائط Map Pack 2 و3 لم تُختبر بعد (أرشيفاهما في `Download` على الهاتف ولم يُستخرجا).
- `highmip`/`stream` الخاصة بحزم DLC غير موجودة في الحزمة → جودة نسيج أدنى وصوت موسيقى مفقود (تحسين محتمل: إرجاعها إلى قرص اللعبة عند غيابها من الحزمة).
- `Com_Error(7)` فارغة بعد بدء الخريطة — غير ضارة (اللعبة تكمل)، لم يُحدَّد مصدرها بعد.


## v0.1.16 (code 116) — اكتمال T7.7 لبقية الحزم + إعادة تصميم شاشة DLC (2027-01-01 01:00)

### اختبار بقية حزم الخرائط (T7.7 مكتمل)
- سُحبت `Map Pack 2` و`Map Pack 3` من `Download` على الهاتف واستُخرجت حزمتاهما (`2CF93973…` بحجم 479.76 MB، `EB02D36E…` بحجم 585.83 MB، كلتاهما title `4156081C` type `00000002`)، ودُفعتا إلى `files/dlc/` (صار المجلد يحوي 3 حزم + حزمة TU7).
- **Shi No Numa (`nazi_zombie_sumpf`، Map Pack 2) مع `wawtu7`:** الحزم الثلاث رُكّبت (`mappack1→mappack 2`, `mappack2→mappack 3`, `mappack3→mappack 4`)، `level: nazi_zombie_sumpf`، `Server: nazi_zombie_sumpf`، `CLIENT SPAWN 0`، حفظ تلقائي، **بلا `unknown function`**، والخريطة تُرسم (~22 FPS).
- **Der Riese (`nazi_zombie_factory`، Map Pack 3) مع `wawtu7`:** `level: nazi_zombie_factory`، `CLIENT SPAWN 0`، حفظ تلقائي، بلا أخطاء سكربت، والخريطة تُرسم (منصّة الانتقال و«Near Breslau, Germany»، ~23 FPS).
- **`mp_drum` (Map Pack 3) مع `wawmptu7`:** `level: mp_drum`، `Server: mp_drum`، تحميل fastfiles بلا أخطاء.
- **الخلاصة:** خرائط Map Packs 1–3 (زومبي + لاعبين) تعمل مع تنفيذيي TU7؛ T7.7 مكتمل.

### إعادة تصميم شاشة «إضافة محتوى DLC» (v0.1.16)
- **`activity_dlc.xml`:** رأس بالعنوان + شريحة مسار مجلد الجهاز (`Content\0000000000000000\4156081C`)؛ عمودان: (الحالة والأزرار: بطاقة حالة بحد قرمزي، زر «اختر مجلدًا» قرمزي أساسي + «اختر الملفات» محايد، زر «أنشئه الآن» قرمزي، شريط تقدّم قرمزي) | (قائمة الحزم: عنوان «المحتوى المثبّت · العدد» + بطاقات + حالة فارغة بأيقونة)؛ تلميح أسفل بعرض كامل. `fitsSystemWindows` يمنع تداخل العنوان مع شريط الحالة.
- **`item_dlc.xml` + `PackageAdapter`:** بطاقة لكل حزمة: وسام (`TU` بحد قرمزي / `MAP` محايد)، الاسم بخط عريض، سطر «النوع · الحجم» (`Formatter.formatShortFileSize`)، وملف العلامة بخط أحادي (`dlcmappack1.id` …) مقروء مرة واحدة ومخزَّن مؤقتًا.
- **نصوص:** 9 نصوص جديدة بـ 14 لغة (عنوان القائمة، نوعا الحزمة، الحالة الفارغة، و5 جمل حالة خاصة بـ WAW لا تذكر «Exo Zombies» ولا «اللاعبين فقط»)، ووسامان `translatable="false"`.
- **الاختبار:** بُني APK v0.1.16 (116) وثُبّت على الهاتف؛ الشاشة تظهر بالعمودين والبطاقات الأربع (TU7 + MP1/2/3) والأوسمة والعلامات. اختبارات Kotlin: `LocaleResourcesTest` ناجح بعد إزالة الوسمين من الترجمات؛ 965 اختبارًا (الفشلان القديمان فقط: DeviceLostTest/PadButtonSwapTest).
- **نُشر:** v0.1.16 في `abde00037-lang/waw-port-project` (مزامنة `source/` + التوثيق + اللقطات + Release بأصل `waw-recomp-v0.1.16.apk` وسطر `APK versionCode: 116`).


## v0.1.17–v0.1.19 — WAW جاهز للمودات: إطفاء فحوص XEX + مجلد mods (2027-01-01 10:55)

**الهدف (طلب المستخدم):** إطفاء أنظمة حماية XEX لـ WAW (فحوص البصمة/الإصدار/ABI) وتجهيز اللعبة للمودات بشكل كامل مثل MW3.

### ما تغيّر (التغيير كله `#if defined(WAW_TITLE)` — بقية الألعاب كما هي)
1. **`runtime/install/install.cpp`:**
   - `IsUpdateImage`: لـ WAW لا تُفحص SHA-256 لصورة التنفيذي التي تصنعها رقعة التحديث (تُقبل كما هي).
   - `LoadImageFile` (WAW + `MW2_UPDATE_MADE_EXECUTABLE`): تنفيذي مجلد اللعبة يُؤخذ كما هو إن كان من صنع تحديث (`xex::UpdateMade`)، وإلا تُطبَّق عليه رقعة `default.xexp`/`default_mp.xexp` من `dlc/` بلا فحص hash للقرص.
   - فحص `kSha256` للتنفيذي المثبَّت أُطفئ لـ WAW؛ تثبيت القرص/المجلد يقبل أي XEX2.
   - `ApplyTitleUpdate`: لا hash متوقَّع لصورة التحديث لـ WAW (الرقعة قد تكون رقعة اللاعب).
2. **`runtime/install/xex.cpp`/`xex.h`:** `install::xex::UpdateMade(file)` — يفحص ترويسة `FileFormatInfo` (تشفير 0 وضغط 0 = ملف مخزَّن كما هو، وهو ما يصنعه تحديث).
3. **`runtime/android/game_library.cpp`:** لـ WAW لا يُرفض الـ Runtime إذا اختلف بيان ABI للمكتبة (شجرة من تنفيذي معدَّل لها بصمة خاصة)؛ يُسجَّل البيان فقط.
4. **`GameBuild.kt`:**
   - `takes(statement)` و`isKept` و`take`: لـ WAW يُقبل أي ملف يبدأ بـ `XEX2` (بلا hash/إصدار)، ولا ملاحظة `.sha` مطلوبة.
   - `wanted`/`executableChanged`/`gameFolderChanged`/`syncGameFolder`: إذا تغيّر تنفيذي مجلد اللعبة (حجم/وقت) أو تغيّر التنفيذي الذي بُني منه الكود (ملاحظة `.exe` بجانب المكتبة، و`.from` بجانب المنسوخ) تُعاد إعادة الترجمة والبناء تلقائيًا من التنفيذي الجديد.
   - `makeFromUpdate`: بصمة `default.xexp` تشمل الآن hash تنفيذي القرص (تغيير القرص يعيد صناعة تنفيذي التحديث).
   - `recompile`/`run`: لـ WAW يُقبل بيان `generated-code` مختلف (الشجرة من تنفيذي معدَّل) ويُكتب في `game_abi.cpp` بيان الشجرة الفعلي؛ الرسالة تُسجَّل في تقرير البناء: `build: <lib>: the tree is not the one the app was built with (generated-code differs); taken as it is (World at War, mods)`.
5. **`runtime/kernel/files.cpp`:** مجلد mods لـ WAW: `<game>/mods/mods.txt` (اسم مجلد لكل سطر، `#` تعليق) و`<game>/mods/<name>/...` تُطابق مسار الملف المطلوب من أي جهاز قراءة فقط (d: القرص، update: التحديث، mappack1-3:) قبل ملف اللعبة؛ الأول في القائمة يفوز؛ لا يُقرأ مجلد غير مذكور. `MW2_MOD_DIR` يعمل أيضًا. سطور السجل: `mods: <name> is on, N file(s)` و`mods: <name> replaces the game's file <path>`. ملف `.gsc` في تعديل يُسجَّل تحذيرًا (WAW لا يملك مترجم سكربتات؛ السكربتات داخل fastfiles).
6. **واجهة/نصوص:** `mods_detail_waw` جديد بـ 14 لغة و`MainActivity` يستعمله عندما `Title.isWaw` (يشرح: ملفات `.ff`/mods، لا مترجم سكربتات، mods.txt، الأول يفوز، DLC من شاشة DLC).
7. **`docs/mods.md`:** قسم كامل لـ World at War (الجدول، المسارات، السجل، ما تم التحقق منه).

### الاختبارات
- **بناء Release v0.1.19 (code 119):** BUILD SUCCESSFUL في 12m25s؛ APK 10.5 MB، وlibwaw.so/libwawtu7.so يحويان كود مجلد mods (تحقق `strings`: `is on, %zu file(s)` و`replaces the game's file`).
- **اختبارات Kotlin:** 967 اختبارًا، **2 فشل قديمان فقط** (DeviceLostTest، PadButtonSwapTest من تخطيط القائمة المخصص)؛ أُضيف اختباران لسلوك WAW (`worldAtWarTakesAnExecutableOfAnotherVersionOrNotTheDiscs`، `worldAtWarKeepsAModifiedExecutableWhateverItsNoteSays`) وحُرست اختبارات الرفض/الملاحظات القديمة بـ `assumeFalse(Title.isWaw)` (تسري على بقية الألعاب)؛ `LocaleResourcesTest` ناجح.
- **على الهاتف (Infinix X6885، Android 16):**
  - **v0.1.18 (code 118) — تنفيذي XEX معدَّل:** أُعدّل بايت واحد في حشوة ترويسة `default.xex` (`_mod_default.xex`، البايت 20760) ودُفع لمجلد اللعبة؛ التطبيق أخذ التنفيذي (بلا hash)، أعاد بناء الشجرة والمكتبات على الجهاز (`build: waw/wawtu7: the tree is not the one the app was built with (generated-code differs); taken as it is (World at War, mods)`، `recompile waw 34.9s`، `wawtu7 35.0s`، البناء 105.8s ثم 117.6s/130.7s)، ثم شُغّل اللعبة: `game library: built against ... generated-code 64bc61e8…`، `loaded 50593792 bytes at guest 82000000`، `function table: 22344 entries`، ووصلت إلى شاشة «Press START» بمعدل 60 FPS بلا أخطاء (لقطة: `screenshots/modified-xex-title-v0.1.18.png`).
  - أُعيدت النسخة الأصلية لـ `default.xex` (hash `a2ab3112…`) وأُعيد البناء (`generated-code d95b7c0c…`) واللعبة تعمل عاديًا.
  - **v0.1.19 (code 119) — مجلد mods:** `files/game/mods/testmod/dvar_defaults.cfg` + `mods.txt` يحوي `testmod`، ثم تشغيل الحملة: السجل `mods: testmod is on, 1 file(s)` (2.848s) ثم `mods: testmod replaces the game's file dvar_defaults.cfg` (89.954s) — واللعبة وصلت إلى القائمة الرئيسية (SOLO/COOPERATIVE CAMPAIGN/NAZI ZOMBIES/...) بلا أخطاء.
  - **اختبار سلبي:** حُذف `mods.txt` وبقي مجلد `testmod` → لا سطر `mods:` إطلاقًا (لا يُقرأ مجلد غير مذكور).
  - نُظّف الهاتف: حُذف `testmod` وأُبقيت `game/mods/` فارغة؛ التطبيق v0.1.19 مثبَّت.

### المتبقي/المفتوح
- لم يُختبر: استبدال fastfile كامل (`.ff`) بتعديل، أو خريطة مود خاصة، أو تنفيذي multiplayer معدَّل (`default_mp.xex` — نفس الكود لكن لم يُجرَّب على الجهاز).
- `docs/mods.md` يذكر ما لم يُختبر صراحةً.
- **الرفع إلى GitHub:** التغييرات محلية غير ملتزمة بعد (24 ملفًا في `waw-recomp`) وتنتظر موافقة المستخدم على commit/push ونشر v0.1.19.

### النشر (2027-01-01 11:00)
- **كوميت محلي** `42a8ab57` في `waw-recomp` (فرع `infinix-custom`، 24 ملفًا).
- **`abde00037-lang/waw-port-project`:** مزامنة `source/` (1768 ملفًا عبر `git archive HEAD | tar -x`) + `PROJECT_*.md` + `README.md` (بند «جاهز للمودات» + أمر البناء 119) + اللقطات (`modified-xex-title-v0.1.18.png`، `mods-main-menu-v0.1.19.png`، `launcher-v0.1.15.png`، وتحديث `dlc-v0.1.16.png`) → كوميت `5003f35` مدفوع إلى `main`.
- **Release ‏`v0.1.19`** (id 506294832): «WAW Port v0.1.19 — Ready for mods (XEX checks off, mods folder)» + أصل `waw-recomp-v0.1.19.apk` (10,552,692 بايت، SHA-256 `ab06bb8f…` مطابق للبناء المحلي) + `APK versionCode: 119` في الوصف — التطبيق المثبَّت (≤118) سيعرض التحديث تلقائيًا.
- **تحقق على GitHub:** آخر كوميت `5003f35`، `releases/latest` = `v0.1.19` والأصل `uploaded`، وملفات raw تحوي التغييرات (`ModFolders` في `files.cpp`، `## World at War` في `docs/mods.md`، `Title.isWaw` في `GameBuild.kt`). حُذف استنساخ المزامنة المؤقت من `github/wpp`.


### إكمال اختبار المفتوح (2027-01-01 11:20) — على Infinix X6885، v0.1.19 (119)

| الاختبار | ما جرى | النتيجة |
|---|---|---|
| **تنفيذي multiplayer معدَّل** (`default_mp.xex`: بايت 0x7000 في الحشوة 0→1، sha256 `00c65612…`) | دُفع لمجلد اللعبة؛ التطبيق لاحظ تغيّره (ملاحظة `.from`) وبنى عبر شاشة «إصلاح / إعادة بناء» → «أعِد بناء اللعبة»: `done, started by the player, 108.1 s` (recompile wawmp 33.7s، wawmptu7 33.5s، compile/link). ثم «متعدد اللاعبين»: `starting the game from .../default_mp.xex`، `title wawmptu7 generated-code d2e01247…`، شاشة MULTIPLAYER (Xbox Live / Split-Screen / System Link / …) 60 FPS بلا أخطاء. | ✅ (شجرة MP المولَّدة طابقت المتوقَّع `d2e01247…` لأن بايت الحشوة لم يغيّر الكود المولَّد، فلم يظهر سطر «taken as it is» — ذلك السطر جُرّب في SP سابقًا `64bc61e8…`) |
| **استبدال fastfile عبر mods** (`code_post_gfx_mp.ff` منسوخ من القرص، 7,659,552 بايت، في `mods/testmod/` + `mods.txt`) | مع `MW2_ENGINE_LOG=1` و`MW2_TRACE_FILES=1` في `files/game/.env`: `mods: testmod is on, 1 file(s)` (2.185s) → `mods: testmod replaces the game's file code_post_gfx_mp.ff` (2.186s) → `open D:/code_post_gfx_mp.ff -> /storage/.../files/game/mods/testmod/code_post_gfx_mp.ff (read-only)` → `Loading fastfile 'code_post_gfx_mp'` → شاشة MULTIPLAYER تعمل 60 FPS. | ✅ |
| **إثبات أن الملف يُقرأ فعلًا من التعديل** (نفس الاسم بملف 64 بايت أصفار) | `mods: testmod replaces the game's file code_post_gfx_mp.ff` → `open ... -> .../mods/testmod/code_post_gfx_mp.ff` → `read code_post_gfx_mp.ff: 131072 bytes at 0 -> 64` → `Com_Printf(8): ERROR: Dirty disk` ثم توقّف الرسم (بلا إطار) — بينما بلا التعديل تُحمَّل الأصول وتعمل القائمة. | ✅ يثبت أن اللعبة تقرأ ملف التعديل بدل ملف القرص |
| **الإرجاع والتنظيف** | حُذف `testmod` و`mods.txt` و`.env`؛ أُعيد `default_mp.xex` الأصلي (`d0559721…`) وأُعيد البناء من شاشة إصلاح/إعادة بناء: `done, started by the player, 118.5 s`؛ «متعدد اللاعبين» يعمل: `title wawmptu7 d2e01247…`، شاشة MULTIPLAYER 60 FPS، بلا أسطر `mods:`. | ✅ |
| **حالة الجهاز النهائية** | `default.xex` = `a2ab3112…` (أصلي)، `default_mp.xex` = `d0559721…` (أصلي)، `game/mods/` فارغ، لا `.env` ولا `mods.txt`، التطبيق v0.1.19 (119) متوقف والشاشة الرئيسية. | ✅ |

- **المفتوح الوحيد بعد ذلك:** خريطة مود خاصة (fastfile باسم جديد مبني لـ WAW) ورقعة تحديث من صنع اللاعب (`default.xexp`/`default_mp.xexp` معدَّلة) — لم تُجرَّبا لعدم توفّر ملفاتهما.
- **مُحدَّث `waw-recomp/docs/mods.md`** (قسم Verified) — تعديل غير ملتزم ينتظر موافقة المستخدم على commit/push.

### رفع تحديث التوثيق (2027-01-01 11:24)
- **كوميت محلي** `9a400862` في `waw-recomp` (`docs/mods.md` فقط).
- **`waw-port-project`:** كوميت `05b4044` مدفوع إلى `main` (5003f35..05b4044) — `source/docs/mods.md` المحدَّث + `PROJECT_STATUS/MEMORY/PLAN` + `screenshots/modified-mp-xex-multiplayer-v0.1.19.png` (686,447 بايت). لا تغيير في الكود ولا إصدار جديد (v0.1.19 يبقى الأحدث).
- **تحقق:** آخر كوميت `05b4044`؛ raw `source/docs/mods.md` يحوي نتائج fastfile/`default_mp.xex`؛ raw `PROJECT_STATUS.md` يحوي قسم «إكمال اختبار المفتوح»؛ اللقطة موجودة في `screenshots/`؛ `releases/latest` = `v0.1.19`. حُذف استنساخ المزامنة المؤقت.

### رفع تحديث التوثيق (2027-01-01 11:24)
- **كوميت محلي** `9a400862` في `waw-recomp` (`docs/mods.md` فقط).
- **`waw-port-project`:** كوميت `05b4044` مدفوع إلى `main` (5003f35..05b4044) — `source/docs/mods.md` المحدَّث + `PROJECT_STATUS/MEMORY/PLAN` + `screenshots/modified-mp-xex-multiplayer-v0.1.19.png` (686,447 بايت). لا تغيير في الكود ولا إصدار جديد (v0.1.19 يبقى الأحدث).
- **تحقق:** آخر كوميت `05b4044`؛ raw `source/docs/mods.md` يحوي نتائج fastfile/`default_mp.xex`؛ raw `PROJECT_STATUS.md` يحوي قسم «إكمال اختبار المفتوح»؛ اللقطة موجودة في `screenshots/`؛ `releases/latest` = `v0.1.19`. حُذف استنساخ المزامنة المؤقت.


## v0.1.20 (code 120) — شاشة التعديلات الأساسية (مود واحد، إعادة تشغيل للتفعيل) — 2027-01-01 13:35

**الطلب:** نظام مودات «نسخة بيسي»: مود واحد مفعّل في المرة، وأي تغيير يدخل اللعبة عند إعادة تشغيلها (بلا تحميل حي).

### ما أُضيف
- **`ModsActivity`** (جديدة، WAW فقط): مدخل «التعديلات» في القائمة يفتحها بدل تبويب الملفات.
  - قائمة مودات `game/mods` كصفوف (الاسم + «N ملف · الحجم») والصف الأول «بدون تعديل»؛ النقطة الممتلئة والبطاقة المظللة للمود المفعّل.
  - بطاقة الحالة: «المفعّل الآن: X / لا يوجد مود مفعّل» + «أي تغيير هنا يدخل اللعبة عند بدئها من جديد» (اللعبة تقرأ mods.txt مرة واحدة عند بدئها — `ModFolders` في `files.cpp`، بلا تغيير في الـ Runtime).
  - زر «تثبيت ملفات التعديل» → متصفح الملفات → يُنسخ مجلد المود كاملًا إلى `game/mods/<اسم>` (التنفيذيات .xex/.exe/.dll/.so تُتخطى وتُذكر).
  - النصوص الجديدة (11 نصًا) بـ 14 لغة.
- **`GameMods.kt`** (جديد): منطق قابل للاختبار — قائمة المودات، قراءة/كتابة التحديد (mods.txt بسطر واحد، `null` = حذف الملف)، والتثبيت. الكتابة بملف مؤقت ثم استبدال (مع حذف الهدف قبل rename لأن rename في Windows لا يستبدل).
- **بقية البنية كما هي:** الـ Runtime يقرأ mods.txt ويطبّق ملفات المود على كل أجهزة القراءة فقط (d:/update:/mappack*)؛ الأول في القائمة يفوز؛ ملف واحد مفعّل = mods.txt بسطر واحد.
- `docs/mods.md` حُدّث بقسم شاشة الأندرويد.

### الاختبارات (مُتحقَّق)
- **اختبارات Kotlin:** `ModsTest` جديد (13 اختبارًا: القائمة، التحديد، الاستبدال، الحذف، الاسم غير الصالح، التثبيت والنسخ وتخطي التنفيذيات) + `LocaleResourcesTest` — ناجحة. بناء v0.1.20 (code 120): BUILD SUCCESSFUL.
- **على الهاتف (Infinix X6885):**
  - شاشة التعديلات تفتح من المدخل وتظهر الحالة والأزرار والصفوف والحالة الفارغة (لقطة: `screenshots/basic-mods-screen-v0.1.20.png`).
  - **التثبيت عبر الشاشة:** تصفّح إلى `Download/waw-test-mod` → «استخدام هذا المجلد» → نُسخ إلى `game/mods/waw-test-mod/dvar_defaults.cfg` وحوار «تم تثبيت 1 ملف… المود دخل باسم waw-test-mod».
  - **اختيار المود بنقرة الصف:** `mods.txt` كُتب بسطر واحد `waw-test-mod` (14 بايت)، والحالة «المفعّل الآن: waw-test-mod»، والصف مظلل بنقطة ممتلئة.
  - **التشغيل:** حملة v0.1.20 → السجل: `mods: waw-test-mod is on, 1 file(s)` (4.139s) — المود المختار من الشاشة يقرأه التنفيذي. (آلية استبدال الملف نفسها مُثبتة سابقًا: `mods: … replaces the game's file dvar_defaults.cfg`).
- مود الاختبار بقي مفعّلًا على الهاتف (`waw-test-mod`، ملفه dvar سليم غير مؤثر) ومجلد المصدر في `Download/waw-test-mod` — احذفهما متى شئت من الشاشة نفسها («بدون تعديل») أو بمدير ملفات.

## v0.1.21 (code 121) — إكمال ميزات المودات: autoexec.cfg + zip + حذف + تفاصيل + إصلاحان حقيقيان — 2027-01-01

**الاكتشاف الأول:** عمل الجلسة السابقة (autoexec.cfg، تثبيت zip، حذف المود، حوار التفاصيل) كُتب **بعد** بناء APK 12:44 — أي غير مبني وغير مثبت وغير مختبر. هذه الجلسة أكملته واختبرته.

### إصلاحات جعلت الكود يُبنى إطلاقًا (من الجلسة السابقة)
1. `GameMods.readme()`: استخدم اسم الملف (String) بدل `File(folder, name)` → خطأ تجميع Kotlin. أُصلح.
2. `runtime/console.h`: إعلان `console::RunLater(double, const char*)` **مفقود** (أُضيف تعليقه فقط) — الدالة معرفة في `console_queue.cpp` ومستدعاة في `files.cpp` → فشل بناء C++. أُضيف الإعلان.
3. `ModsTest`: توقعات قديمة (describe يحصي autoexec.cfg ملفًا سادسًا وconfigًا ثانيًا) + `mod("commands")` بلا ملفات لا ينشئ المجلد → أُصلحا (أخطاء الاختبار لا الإنتاج).

### إصلاحان حقيقيان اكتُشفا بالاختبار على الجهاز
4. **تثبيت zip كان مستحيلًا من الواجهة:** `FileBrowserActivity` يعرض المجلدات وصور الأقراص فقط (.iso/.img/.bin) — ملف zip لا يظهر أبدًا. **الإصلاح:** extra جديد `FileBrowserActivity.EXTRA_ARCHIVES` تمرره `ModsActivity`، والمتصفح عندئذ يعرض `.zip` كملف قابل للاختيار + نص توضيحي خاص `browser_hint_mods` بـ 14 لغة. بقية مستدعي المتصفح (القرص، الإعداد) لم يتأثروا.
5. **حوار التثبيت العالق للأبد:** أندرويد يستدعي `onActivityResult` **قبل** `onResume`؛ عند العودة من المتصفح `installFrom` يرفع `generation` ثم `refresh()` في `onResume` يرفعه مجددًا، فحارس `if (mine != generation)` في رسالة الإكمال يسقط دائمًا → حوار «يُنسخ المود…» لا يُغلق أبدًا (النسخ نفسه يكتمل على القرص). **الإصلاح:** إزالة الحارس من رسالة الإكمال (النتيجة حدث لا حالة شاشة؛ و`refresh()` تحرس نفسها) — حوار الإكمال يظهر الآن والقائمة تُحدَّث.

### ما أُضيف/أُكمل في نظام المودات (WAW)
- **`autoexec.cfg` للمود:** أسطر `set`/`seta` فقط (حتى 64 سطرًا، 190 حرفًا للسطر، `#` تعليق) تُدرج في كونسول اللعبة بعد ~3 ثوان من بدء التشغيل (بعد ملفات config الخاصة باللعبة حتى لا تُصفّرها) عبر `console::RunLater` الجديدة → `Pump` → `Cbuf_AddText`. سجلات: `mods: <name>'s autoexec: <command>`، `mods: <name> queued <n> autoexec command(s)`، `console: queued "<command>" at N s`.
- **حوار تفاصيل المود (ضغط طويل):** الملفات بالأنواع (fastfiles/configs/سكربتات)، عدد أوامر autoexec، readme المود (readme.txt/description.txt، أول 8 أسطر)، وزر «حذف المود» بتأكيد.
- **التثبيت من مجلد أو zip** مع تخطي التنفيذيات (.xex/.exe/.dll/.so) وحماية من مسارات `..` داخل الأرشيف.

### نتائج الاختبار على الجهاز (Infinix X6885، v0.1.21 code 121)
| الاختبار | النتيجة |
|---|---|
| اختبارات Kotlin: ModsTest (15) + LocaleResourcesTest | ✅ ناجحة |
| المجموعة الكاملة (982 اختبارًا تقريبًا) | ✅ الفشلان القديمان فقط (DeviceLostTest، PadButtonSwapTest) |
| بناء Release v0.1.21 + تثبيت | ✅ BUILD SUCCESSFUL، Success |
| شاشة التعديلات: الصفوف، الحالة، التلميح | ✅ |
| ضغط طويل → تفاصيل (autoexectest: 1 ملف، 0 fastfile، أمر واحد؛ zip-test-mod: 1 fastfile + 1 أخرى) | ✅ التصنيف صحيح |
| تثبيت zip من المتصفح (بعد إصلاح EXTRA_ARCHIVES) | ✅ حوار الإكمال «المود في مجلد mods باسم zip-test-mod (2 ملف)» + القائمة تُحدَّث |
| الحذف بتأكيد (zip-test-mod ثم autoexectest) | ✅ المجلد يختفي من القرص والقائمة؛ حذف المود المفعّل يطفئ التفعيل (mods.txt يُحذف) |
| **autoexec.cfg من أول التشغيل إلى اللعبة** | ✅ `mods: autoexectest is on, 1 file(s)` (3.979s) → `mods: autoexectest's autoexec: seta cg_drawFPS "1"` → `queued 1 autoexec command(s)` → `console: queued "seta cg_drawFPS "1"" at 5.12 s` — الأمر وصل Cbuf_AddText فعليًا |
| اللعبة (حملة TU7) مع المود | ✅ شاشة العنوان «Press START» ~59-60 FPS بلا أخطاء |
| التنظيف | ✅ الهاتف: `mods/waw-test-mod` فقط وmods.txt = waw-test-mod (كما قبل الجلسة) |

**ملاحظة:** عدّاد الإطارات الداخلي للعبة (cg_drawFPS) يُرسم داخل المباراة لا في شاشة العنوان — الإثبات اللوجي (وصول الأمر إلى Cbuf_AddText) مكتمل؛ الفحص البصري داخل مباراة متاح للمستخدم.

### v0.1.22 (code 122) — مود «مستويات الزومبي» (zombie-levels) — 2027-01-01

**الطلب:** مود يزيد المستوى مع كل زومبي يُقتل ويُظهر الزيادة بالأخضر.

**التنفيذ (WAW SP فقط — الزومبي يعمل على تنفيذي الحملة):**
1. **`runtime/waw_zombie_levels.cpp/.h` (جديد):** بما أن WAW لا يملك مترجم سكربتات فمنطق المود في الـ Runtime ومجلد المود (`zombie-levels`) مجرد مفتاح تفعيل (mods.txt).
   - جدول حقول عميل السكربت في تنفيذي SP TU7 (قُرئ من `waw/tu7/default.pe`): `score` عند gclient+0x20BC و`kills` عند +0x20C0 (وبجانبها headshots/downs/revives/assists — إحصاءات لوحة صدارة الزومبي).
   - **ماسح معاير بلا أي عنوان ثابت** (متين مع التنفيذي المعدَّل): يبحث عن 500 (نقاط بداية الزومبي) في الكومات 0x87000000–0xC0000000، يبقي ما يتحرك بمضاعفات 10 ويستقر بين الأحداث، يقفل على أول مرشح تحرك مرتين، ثم يقرأ score وkills كل 200ms. القتل: ارتفاع النقاط ≥50 → +1 مستوى (أو +killsMove إن تحرك حقل القتل — يكشف ذاتيًا).
   - يكتب `<game>/.zombie-levels` (`level=`, `kills=`, `score=`, `game=`) ويجدده كل ثانية؛ `game=0` عند خريطة غير زومبي.
   - إعادة التهيئة عند أوامر `map`/`devmap nazi_zombie*` (خطاف Cbuf في `waw_zombies.cpp` — مضاف).
2. **الأندرويد:** `ZombieLevels.kt` (قراءة الملف، نافذة صلاحية 8 ثوانٍ) + `ZombieLevelsTest` (5 اختبارات) + عرض أخضر «المستوى N» أعلى الشاشة في `GameActivity` (بنمط statsText، مع نبضة تكبير عند الزيادة) + نص `zombie_level` بـ 14 لغة.
3. **المود:** `mods-examples/zombie-levels/readme.txt` + `downloads/zombie-levels.zip` (للتركيب من شاشة التعديلات).
4. `docs/mods.md`: قسم Zombie levels كامل.

**الاختبار:**
- Kotlin: ZombieLevelsTest (5/5) + LocaleResourcesTest — ✅ ناجحة.
- البناء: v0.1.22 (code 122) BUILD SUCCESSFUL (20m45s)؛ المكتبات تحوي سلاسل `zombie-levels` — ✅ (strings).
- **على الهاتف: لم يُختبر بعد — الهاتف غير متصل بـ adb.** المطلوب عند إعادة الاتصال: تثبيت v0.1.22، دفع zip إلى Download، تركيب المود من الشاشة، تشغيل خريطة زومبي مع قتل زومبي، ومراقبة `zombie-levels:` في game.log + لقطة للعرض الأخضر.





### v0.1.22 — اختبار المود على الجهاز: **نجح** (2027-01-01 21:20)
- **3 أعطال اكتُشفت بالاختبار وأُصلحت:**
  1. نطاق المسح لم يشمل ذاكرة الصورة (0x82000000–0x84F30000) — النقاط 760 والملف 500 → وُسّع النطاق إلى 0x82000000–0xC0000000.
  2. **الجذر:** ذاكرة الضيف big-endian والقراءة كانت little-endian (500 تُقرأ `0xF4010000`) → `bswap32` في المسح والقراءة (دليل: `pass 10: +0 int, +0 float` مع 500 على الشاشة).
  3. قفل مبكر على عدّاد تحميل زائف (`locked on AE4ED26C, score 9250, kills 300`) → شرط القفل: المرشح داخل مصفوفة اللاعبين (≥3 جيران ضمن ±0x40000، خطوة gclient = 0x20DC) + حقل القتل 0..50.
- **مُتحقَّق على الهاتف (Infinix X6885):** `locked on 82ABCCBC (score 360, kills 1)` → `level 1 (score +70, the game's kills +1)` → `level 2 (score +70, the game's kills +1)` → الملف `level=2, kills=2, game=1` → **لقطة: «المستوى 2» بالأخضر أعلى الشاشة** أثناء اللعب.
- **بانتظار:** commit/push/Release v0.1.22 (بموافقة المستخدم) + خطة تطوير المود (طُلبت من المستخدم).

### v0.1.23 (code 123) — القفزة الكبيرة في المود: خبرة الهيدشوت + أعلى مستوى + دوران القفل — 2027-01-01 21:30
1. **المستوى خبرة:** قتل عادي +1، **هيدشوت +2** (عدّاد headshots الرسمي في gclient +0x20D0 يقرره — لا استنتاج من النقاط). **العدّ فقط عند تحرك حقل القتل** (`killsMove > 0`) — الإصابات (+10) والشراء لا يحسبان، ولا مؤقّت يستطيع رفع المستوى.
2. **أعلى مستوى (`best=`):** يُحفظ في ملف الحالة ويبقى عبر الجولات (يُقرأ عند كل خريطة جديدة). العرض: «المستوى N» + سطر صغير «أعلى مستوى: B».
3. **دوران القفل الذاتي:** عنوان يتغير في >80% من 12 استطلاعًا (مؤقّت +500/استطلاع ظهر فعليًا)، أو يرى 3+ أحداث قتل في النقاط بلا تحرك حقل القتل → يُسقط للقائمة السوداء والمرشح المؤهل التالي يأخذ القفل (تحقق فعلي: `AE4F02C4 ... next candidate takes it` ثم `locked on 82ABCCBC (score 430, kills 2)`).
4. **عرض محسّن:** نبضة تكبير أكبر + اهتزاز هاتف واحد (35 ms) عند كل زيادة (مع إعداد `prefs.vibration`) + سطر أعلى مستوى بخط أصغر.
5. **الاختبار:** Kotlin (ZombieLevelsTest 6 + LocaleResourcesTest + ModsTest) ناجحة؛ بناء v0.1.23 ناجح؛ على الهاتف: `level 1 (score +70, kills +1, headshots +0)` ثم `level 3 (score +100, kills +1, headshots +1)` — **هيدشوت = مستويان** — والدوران مُتحقَّق فعليًا.
6. ملف `.zombie-levels` القديم (best=37 من الجلسة الخاطئة) حُذف — يتصفّر عند الخريطة القادمة.

### النشر (2027-01-01 23:25) — v0.1.23
- **كوميت محلي** `e15938a0` في `waw-recomp` (21 ملفًا)؛ **`waw-port-project`:** كوميت `408eaec` مدفوع إلى main (source/ + docs + README بنود المود + `zombie-levels.zip`).
- **Release `v0.1.23`** (id 506921343): «Zombie Levels mod (a kill one, a headshot two)» + أصل `waw-recomp-v0.1.23.apk` (10,618,552 بايت، SHA-256 `0e6f5e96…` مطابق عن بُعد) + `APK versionCode: 123`.
- **تحقق:** releases/latest = v0.1.23؛ raw `waw_zombie_levels.cpp`/`ZombieLevels.kt`/`docs/mods.md` تحوي المود؛ حُذف الاستنساخ المؤقت. الهاتف عليه code 123 (لن يعرض تحديثًا لأنه نفس الإصدار).

### v0.1.24 (code 124) — المود الجانبي lite-graphics + تعدد المودات — 2027-01-01 23:40 (طُلب من المستخدم)
1. **مود `lite-graphics`** (`mods-examples/lite-graphics/` + `downloads/lite-graphics.zip`): **`r_fullbright 0`** (إضاءة الخريطة تبقى كما هي — بقرار المستخدم؛ fullbright كان سيغسل الصورة)، `r_specularColorScale 0`، `r_specularMap 0`، `r_glow 0`، `r_blur_allowed 0`، `r_filmEnable 0`، `r_motionblur_enable 0` — الأسماء مستخرجة من سلاسل dvars في تنفيذي TU7 نفسه.
2. **إعادة إرسال autoexec بعد الخريطة** (`kernel::QueueModAutoexecLater`، من خطاف الأوامر عند map/devmap، +12 ث و+26 ث): إعدادات الخريطة تُصفّر ما قبله، وr_fullbright مقفول cheat حتى devmap.
3. **الظلال:** `renderer.cpp` يبدأ بلا ظلال عندما يسمّي mods.txt‏ `lite-graphics` (`kernel::ModsNamed` بجانب `MW2_NO_SHADOW`) — يسقط مسار الظل و512 MB ذاكرته.
4. **تعدد المودات في الشاشة:** نقرة تفعّل/تطفئ مودًا بجانب الآخرين (mods.txt عدة أسطر — الـ Runtime يقرأها كلها أصلاً)؛ `GameMods.setActive(List)` + `activeAll`؛ بوابة zombie-levels عبر `kernel::ModsNamed` (أي سطر لا السطر الأول).
5. **الاختبار (2027-01-02 بعد مراجعة كاملة وتنظيف):** 993 اختبار Kotlin — فشلان قديمان موثّقان فقط (DeviceLostTest، PadButtonSwapTest) وبقية الاختبارات ناجحة تشمل ModsTest (+اختبار التعدد) وZombieLevelsTest وLocaleResourcesTest؛ بناء v0.1.24 release أعيد بنجاح بعد التنظيف.
   - **تنظيف قبل النشر:** تصحيح قسم lite-graphics في `docs/mods.md` (كان يقول `r_fullbright 1` وصورة مغسولة — المود الفعلي يبقي الإضاءة: `r_fullbright 0`)، وإزالة تضمينين مكررين (`<string>` و`<vector>`) أضافهما الفرق في `runtime/kernel/kernel.h`.
6. **التثبيت على الهاتف متوقف: الهاتف انفصل عن adb** — APK جاهز في `app/build/outputs/apk/wawTu0/release/`.
