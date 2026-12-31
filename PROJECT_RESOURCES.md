# PROJECT_RESOURCES.md

**آخر تحديث:** 2026-12-31

## 1. المشروع المرجعي

| البند | القيمة |
|---|---|
| المستودع | https://github.com/yassinsolim/waw-recomp |
| الترخيص | GPL-3.0-only |
| الإصدارات | https://github.com/yassinsolim/waw-recomp/releases |
| النقاش | https://yassin.app/discord |
| الحالة | v0.1.6 (2026-12-29) |
| الحجم | ~206 MB (شجرة العمل ~83 MB) |

**مشاريع مرتبطة (مصادر مشتركة):**
- `PaulCombal/mw2-recompiled` — Runtime وإعادة الترجمة الأصلية.
- `the-drk/mw3recomp` — إقلاع سطح المكتب.
- `mw2-android` (Player124413 / OpenPort-Labs، وfork ‏flavinxs0) — طبقة Android.
- `XenonRecomp` (hedge-dev) — المترجم الثابت (commit `ddd128bc` + `patches/xenonrecomp-mw2.patch`).
- `libadrenotools` + Mesa Turnip (StevenMXZ) — سائق Adreno فقط.
- `ffmpeg-xenia` — فك ترميز XMA.

## 2. الأدوات — حالة الفحص الفعلي (2026-12-31)

### 2.1 على الحاسوب (تم الفحص)

| الأداة | الإصدار | المسار | الحالة |
|---|---|---|---|
| adb / fastboot | 37.0.3 (1.0.41) | `D:\AndroidSdk\platform-tools` | ✅ موجود |
| Android SDK Platforms | 31–37.2 (يشمل **35 و36**) | `D:\AndroidSdk\platforms` | ✅ موجود |
| Build-Tools | 34.0.0، 35.0.0، 36.0.0 | `D:\AndroidSdk\build-tools` | ✅ موجود |
| NDK | **28.2.13676358** (المطلوب) + 25.2/27.0/27.3 | `D:\AndroidSdk\ndk` | ✅ موجود |
| CMake / Ninja | 3.22.1 | `D:\AndroidSdk\cmake\3.22.1` | ✅ موجود |
| JDK | 17 (داخل SDK) + Azul 21 | `D:\AndroidSdk\jdk17` | ✅ موجود |
| Gradle | 9.8.2 (المشروع يطلب wrapper ‏8.11.1 → يُنزَّل تلقائيًا) | `D:\gradle_home` | ✅ موجود |
| Python | 3.13.14 + Pillow 13.0.0 | WorkBuddy | ✅ موجود |
| Git | MinGit | `D:\git\MinGit` | ✅ موجود |
| Rust / cargo | موجود | `C:\Users\abde\.cargo` | ✅ موجود |
| Node / npm | 22.23.4 | WorkBuddy | ✅ موجود |
| Visual Studio Build Tools (MSVC) | — | — | ❌ غير موجود (يلزم لنسخة Windows فقط) |
| LLVM مستقل | — | — | ❌ غير موجود (لا يلزم: NDK فيه clang) |
| Arm Performance Studio (malioc) | — | — | ❌ غير موجود (اختياري) |

**موارد الحاسوب:** i3-4160 (4 خيوط)، 16 GB RAM، القرص D: به **73.9 GB** حر، القرص C: به 2.3 GB حر فقط.

### 2.2 على الهاتف (تم الفحص عبر ADB)

| العنصر | الحالة |
|---|---|
| `com.waw.recomp` | ✅ مثبت لكنه **0.1.0-infinix (debug)** — ليس الرسمي؛ يحتاج إزالة قبل تثبيت v0.1.6 |
| `com.recomp.toolchain` | ✅ **v3** (المطلوب = 3 ✓) |
| `waw.iso` على الهاتف | ❌ غير موجود |
| المساحة الحرة | ⚠️ 4.3 GB فقط |

### 2.3 ما نزّلناه فعلًا

| الملف | الحجم | المسار | الحالة |
|---|---|---|---|
| `waw-recomp` (مستودع، clone كامل) | 288 MB | `D:\New folder (24)\waw-recomp` | ✅ (commit `a06e637a`) |
| `waw-recomp-v0.1.6.apk` | 15,649,211 بايت | `D:\New folder (24)\downloads` | ✅ (موقّع: `CN=mw3-recomp releases, O=yassinsolim`) |
| حزمة الأدوات | 43 MB | على الهاتف | ✅ مثبتة مسبقًا |

### 2.4 ما يلزم تنزيله لاحقًا (عند الحاجة فقط)

| العنصر | الحجم | ملاحظة |
|---|---|---|
| Gradle wrapper 8.11.1 | ~130 MB | تلقائيًا عند أول بناء Gradle |
| NDK إضافي | — | غير مطلوب (28.2 موجود) |
| Visual Studio Build Tools | ~2–4 GB (تقدير) | لنسخة Windows فقط، غير ضرورية الآن |
| Arm Performance Studio | ~1 GB (تقدير) | اختياري |

### 2.5 جدول الأدوات المطلوبة (مرجعي)

| الأداة | الإصدار | الحجم | المصدر الرسمي | الغرض | الحالة |
|---|---|---|---|---|---|
| `waw-recomp-v0.1.6.apk` | 0.1.6 | 15.6 MB | GitHub Releases | التطبيق | ✅ منزَّل، غير مثبت |
| `com.recomp.toolchain` | 3 | 43 MB (‏~140 MB بعد الفك) | يُنزّله التطبيق | بناء كود اللعبة على الجهاز | ✅ مثبت على الهاتف |
| Python / Git / JDK / SDK / NDK / CMake / Ninja | — | — | — | بناء وتشغيل الأدوات | ✅ كلها موجودة |

## 3. ملفات المشروع المحلية

| الملف | الحجم | الحالة |
|---|---|---|
| `waw.iso` | 7,835,492,352 بايت | ✅ مطابق للقرص المرجعي (SHA-256 `6064e91a…5a8f3e`) |
| `REPORT_REFERENCE_PROJECT.md` | تقرير | ✅ |
| `AGENTS.md` / `PROJECT_STATUS.md` / `PROJECT_PLAN.md` / `PROJECT_RESOURCES.md` / `PROJECT_MEMORY.md` | إدارة | ✅ |

## 4. التوثيق المرجعي (داخل المستودع)

| الملف | المحتوى |
|---|---|
| `README.md` | نظرة عامة، مصفوفة الأجهزة، الحدود المعروفة |
| `docs/WAW-BRINGUP.md` | سجل الإقلاع الكامل: القرص، إعادة الترجمة، ما تم التحقق منه |
| `docs/android.md` | العتاد، المتطلبات، Mali، الأداء، السجلات |
| `docs/rendering.md` | الـ Renderer وتفاصيل Mali |
| `docs/ondevice-build.md` | البناء على الجهاز وحزمة الأدوات |
| `docs/runtime.md` | الـ Runtime |
| `docs/TESTING-MALI.md` | ما يُطلب من مختبر Mali (مصطلحاته قديمة `MW2_*`) |
| `docs/saves.md`، `docs/audio.md`، `docs/multiplayer.md`، `docs/unlocks.md`، `docs/game-library.md` | أنظمة فرعية |

## 5. مصادر خارجية للتحقق

- https://vulkan.gpuinfo.org — تقارير السائقين الحقيقية.
- Android Developers — متطلبات API 36 وصفحات 16 KB.
- Arm — إصلاحات وأخطاء سائقات Mali (erratum 3809538).

## 6. قواعد التثبيت

لا يُثبَّت أي شيء قبل عرض: الاسم، الإصدار، الحجم، المصدر، السبب، الفائدة، البدائل، المساحة — ثم موافقة المستخدم.
