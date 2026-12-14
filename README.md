# مفكرتي المصورة · PhotoJournal

**An offline, Arabic-first photo journal for Android.** One photo, a title, a note, a mood, a date and a place — everything stays on the device. No account, no cloud, no ads.

<p>
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Compose" src="https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.09-4284F4?logo=jetpackcompose&logoColor=white">
  <img alt="minSdk" src="https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white">
  <img alt="targetSdk" src="https://img.shields.io/badge/targetSdk-35-3DDC84?logo=android&logoColor=white">
  <img alt="version" src="https://img.shields.io/badge/version-1.2-1E88E5">
  <img alt="license" src="https://img.shields.io/badge/license-MIT-green">
  <img alt="CI" src="https://github.com/fahad4x4/photojournal/actions/workflows/build.yml/badge.svg">
</p>

[English](#english) · [العربية](#العربية)

---

## لقطات الشاشة · Screenshots

من نسخة تصحيح على Motorola Edge 20 Pro (Android 13) ببيانات تجريبية — بلا أي بيانات مستخدم حقيقية.
دليل الالتقاط في [`docs/screenshots/README.md`](docs/screenshots/README.md).

*Captured on a debug build (Motorola Edge 20 Pro, Android 13) with sample data — no real user data.*

| | |
|---|---|
| ![الرئيسية](docs/screenshots/home.png) **الرئيسية** — شبكة الذكريات ورفّ الرحلات | ![المحرّر](docs/screenshots/editor.png) **المحرّر** — صورة وعنوان ومزاج وتاريخ |
| ![التقويم](docs/screenshots/calendar.png) **التقويم** — الشهر بمصغّرات الأيام | ![الإحصائيات](docs/screenshots/stats.png) **الإحصائيات** — السلاسل وتوزيع المزاج والنشاط |
| ![الخريطة](docs/screenshots/map.png) **الخريطة** — دبابيس الصور ومسار الرحلة وإسناد OpenStreetMap | ![المجلة](docs/screenshots/magazine.png) **المجلة** — غلاف ملف HTML المصدَّر |

---

## English

### Overview

A daily journal built around photos rather than text. Each entry holds a photo, a title, a note, a mood, a date and an optional place, and is browsable as a card grid, a month calendar with thumbnails, or map pins. Everything is local: the app asks for no storage or camera permission, and Android cloud backup is disabled for it.

| Field | Value |
|---|---|
| **Package** | `com.fahad.photojournal` |
| **Version** | 1.2 (versionCode 3) |
| **Min / Target SDK** | 26 (Android 8.0) / 35 |
| **Stack** | Kotlin 2.0, Jetpack Compose + Material 3 |
| **Build** | AGP + Gradle 8.7, JDK 17, KSP, Hilt |

### Features

- **Home** — card grid of memories, instant search, and an advanced filter (text, date range, mood, place) resolved in a single SQL query rather than in memory.
- **Editor** — pick a photo through the system Photo Picker (no permission), add title, note, mood, date and location, with immediate press feedback and haptics on key actions.
- **Detail** — full view, edit, share as text and images through `FileProvider`, and a "open in maps" action.
- **Calendar** — month grid starting on Sunday, each day showing its thumbnail or a mood-coloured dot, with a quick panel of that day's memories.
- **Statistics** — entries, photos, distinct places, longest and current streak, mood distribution, top places, and a 12-week activity map (newest on the right in RTL).
- **Map** — MapLibre 11 with the OpenFreeMap style: no API key, no account. Photo pins are drawn as a native symbol layer so they stay glued to the ground while panning. Three ways to set a location: current position, search by name, or move the map and confirm the centre.
- **Trips** — every journey is its own journal. One scope object feeds all screens, so switching trip re-filters calendar, map and statistics at once.
- **Magazine export** — build a printable magazine of a trip (cover, images, route map, typography) in the background and save it through the system file picker.
- **Backup & restore** — one ZIP holding `manifest.json` and the photos, exported and imported by you. Nothing goes over the network.
- **Lock** — PIN and/or biometrics to open the app, plus hiding the app's contents in the recents screen.
- **Daily reminder** — a notification at the time you choose.
- **Privacy** — no storage or camera permission; photos are copied into app-private storage and thumbnails generated there; nothing is written to the public gallery; `android:allowBackup="false"` with extraction rules that block cloud copies. Location is requested only when you pick "current location", and `INTERNET` is used solely for map tiles and place names.

### Architecture

```
com.fahad.photojournal
├── MainActivity.kt · AppLocale.kt · PhotoJournalApp.kt
├── di/            Hilt module (Room, repository, photo store)
├── domain/        Models, EntryFilter, StatsCalculator (pure), repository contract
├── data/          Room entity/DAO/converters, repository impl, PhotoStore + thumbnails
└── ui/            Theme, reusable components, home · editor · detail · calendar · stats · map
```

MVVM with `ViewModel` + `StateFlow` and a single `Theme.kt` holding colours, spacing, shapes, typography and motion.

### Build

Requires JDK 17 and Android SDK 35.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew :app:assembleDebug     # debug build (suffix .debug)
./gradlew :app:assembleRelease   # release build (needs keystore.properties)
./gradlew :app:testDebugUnitTest # unit tests (JVM, no emulator)
./gradlew :app:installDebug      # install on a connected device
```

### Signing

The release key is **not** part of this repository. Copy the template and fill your own values — paths are resolved relative to the project root:

```properties
storeFile=keys/release.jks
storePassword=CHANGE_ME
keyAlias=CHANGE_ME
keyPassword=CHANGE_ME
```

Without it the project still compiles; the release APK is simply unsigned.

### Status

The app is functional end to end: entries, filtering, calendar, statistics, map, trips, magazine export, backup/restore, lock and the daily reminder are all implemented. JVM unit tests for the pure calculators, the filter and the text normaliser live in [`app/src/test`](app/src/test) and run with `./gradlew :app:testDebugUnitTest`. GitHub Actions builds the APK and runs the tests on every push and pull request ([`build.yml`](.github/workflows/build.yml)), and publishes a signed APK for `v*` tags ([`release.yml`](.github/workflows/release.yml)). Remaining work is motion polish and broader RTL and dark-mode testing.

### License

MIT — see [LICENSE](LICENSE). The app name and icons identify this project; forks should ship under a different name.

### Attribution

- **Fonts** — the app and the exported magazine use **IBM Plex Sans Arabic** (Arabic + Latin), licensed under the SIL Open Font License 1.1. The app bundles the full faces; the magazine embeds only the subsets it needs. License text: [`docs/fonts/OFL.txt`](docs/fonts/OFL.txt).
- **Map** — rendered with [MapLibre Native for Android](https://maplibre.org/) (BSD 2-Clause). Tiles and style come from [OpenFreeMap](https://openfreemap.org/) (MIT), and the map data is © OpenStreetMap contributors, available under the ODbL 1.0. The required attribution is shown on the map screen.

---

## العربية

مفكرة يومية قائمة على الصور: صورة + عنوان + ملاحظة + مزاج + تاريخ، وكل شيء محلي على الجهاز.

- الحزمة: `com.fahad.photojournal`
- minSdk 26 · targetSdk 35 · Kotlin 2.0 · Compose (BOM 2024.09) · Material3
- MVVM + Repository + Hilt + Room + Coil، وكل النصوص عربية مع RTL كامل

### التشغيل

```bash
export ANDROID_HOME=$HOME/Android/Sdk
export JAVA_HOME="$(dirname $(dirname $(readlink -f $(which java))))"   # JDK 17

./gradlew :app:assembleDebug            # بناء
./gradlew :app:testDebugUnitTest        # اختبارات الوحدة (JVM، بلا محاكي)
./gradlew :app:installDebug             # تثبيت على الجهاز/المحاكي
adb shell am start -n com.fahad.photojournal.debug/com.fahad.photojournal.MainActivity
```

نسخة التصحيح تحمل اللاحقة `.debug` في معرّف الحزمة حتى يمكن تثبيتها بجانب نسخة أخرى.

### بنية الحزم

```
com.fahad.photojournal
├── MainActivity.kt          نقطة الدخول، فرض العربية، إخفاء أشرطة تمرير النظام
├── AppLocale.kt             فرض لغة ar + اتجاه RTL على مستوى السياق
├── PhotoJournalApp.kt       @HiltAndroidApp
├── di/AppModule.kt          Room + المستودع + مخزن الصور
├── domain/
│   ├── model/               Entry, Mood, EntryFilter
│   ├── stats/               StatsCalculator (حسابات خالصة: سلاسل، توزيع، نشاط)
│   └── repository/          EntryRepository (العقد)
├── data/
│   ├── local/               EntryEntity, EntryDao, EntryDatabase, Converters
│   ├── repository/          EntryRepositoryImpl (تحويل صف ↔ نموذج)
│   └── media/               PhotoStore (نسخ الصور + نسخة مصغّرة), PhotoFiles
└── ui/
    ├── theme/Theme.kt       ★ الملف الوحيد: ألوان + مسافات + حواف + خطوط + حركة
    ├── components/          PhotoScreen, Pressable, SearchField, MoodPicker, DateStepper,
    │                        EntryCard, BottomTabBar, EmptyState, FilterBar, ConfirmDialog
    ├── home/                HomeScreen + HomeViewModel
    ├── editor/              EditorScreen + EditorViewModel
    ├── detail/              DetailScreen + DetailViewModel
    ├── screens/             شاشات المراحل القادمة (تقويم/خريطة/إحصاء/إعدادات)
    ├── navigation/          Routes + AppTabs
    └── PhotoJournalRoot.kt  NavHost + شريط التبويبات
```

### قرارات التصميم (أسلوب Apple بتنفيذ أندرويد)

| الفكرة | التنفيذ في Compose |
|---|---|
| Large Titles تتقلّص | عنوان كبير داخل المحتوى + شريط شبه شفاف يظهر تدريجياً حتى 55% من التمرير |
| شريط سفلي شفاف | خلفية `barBackground.copy(alpha=0.95f)` + خط شعر علوي، والمحتوى يمرّ تحته |
| ظلّ حافة التمرير | تدرّج رأسي 20dp بدل خط فاصل حاد |
| بطاقات iOS | زوايا 20–24dp، ظلال ناعمة، تدرّج داكن أسفل الصور للنص |
| استجابة فورية | `Pressable`: تصغير 0.96 يوم اللمس (لا على الإفلات)، بدون ripple |
| الحركة | زنبرك من `response` (0.26–0.4s) و`damping 1.0`، ويُلغى عند تقليل الحركة |
| Haptics | استجابة لمسية للأزرار المهمة فقط (إضافة، حفظ، تبويب) |
| الخطوط | تتبّع حروف = 0 (العربية موصولة)، والتسلسل من الوزن + ارتفاع السطر |
| RTL | كل الحشوات `start/end`، والتاريخ بصيغة عربية، واللغة مفروضة في `AppLocale` |

### الخصوصية

- بلا إذن تخزين أو كاميرا: الصور عبر Photo Picker، والكاميرا عبر تطبيق النظام.
- الموقع يُطلب فقط عند اختيار «موقعي الحالي»، و`INTERNET` مستخدم لبلاطات الخريطة وأسماء الأماكن فقط.
- النسخ الاحتياطي أرشيف zip يختار المستخدم مكانه بنفسه، ولا يمرّ بشبكة.
- الصور تُنسخ إلى `files/photos` والنسخ المصغّرة إلى `files/thumbs`، ولا شيء في المعرض العام.
- `android:allowBackup="false"` وقواعد استخراج بيانات تمنع النسخ السحابي التلقائي.

### حالة المراحل

- [x] **المرحلة 1** — الهيكل، الثيم، Room، الرئيسية (شبكة + بحث)، الإضافة، العرض
- [x] **المرحلة 2** — التعديل، الحذف بتأكيد (مع حذف ملفات الصور)، المشاركة عبر FileProvider،
      والتصفية المتقدمة (نص + تاريخ + مزاج + مكان) في استعلام SQL واحد (نوع/تاريخ/مزاج/مكان)
- [x] **المرحلة 3** — الموقع (الحالي / بحث بالاسم / اختيار من الخريطة) وخريطة الذكريات بدبابيس صور
- [x] **المرحلة 4** — التقويم الشهري بصور مصغّرة لكل يوم + الإحصائيات (أيام، سلاسل، مزاج، أماكن، نشاط)
- [x] **المرحلة 5** — التذكير اليومي، القفل (PIN + بصمة)، الإعدادات، النسخ الاحتياطي والاستعادة (zip)
- [x] **إضافات** — الرحلات كنطاق مستقل، وتصدير «مجلة» قابلة للطباعة في الخلفية
- [x] **اختبارات الوحدة** — `app/src/test`: الحسابات الخالصة، والتصفية، وتطبيع النص (`./gradlew :app:testDebugUnitTest`)
- [x] **CI** — GitHub Actions: بناء APK وتشغيل الاختبارات عند كل دفع/طلب سحب، ونشر APK موقّع عند وسم `v*` (`.github/workflows/`)
- [ ] المرحلة 6 — صقل الحركات، واختبار RTL والوضع الداكن

### كيف تعمل التصفية

معيار واحد لكل شيء: `EntryFilter` في طبقة النطاق يحوّل النطاقات الجاهزة إلى تاريخين،
ثم يستعلم DAO بها في جملة واحدة:

```sql
WHERE (:query = '' OR title LIKE … OR note LIKE … OR locationName LIKE …)
  AND (:mood IS NULL OR mood = :mood)
  AND (:fromDay IS NULL OR epochDay >= :fromDay)
  AND (:toDay IS NULL OR epochDay <= :toDay)
  AND (:place = '' OR locationName LIKE …)
```

لا تصفية في الذاكرة، فتبقى سريعة مع آلاف الصفوف. و`null` تعني «تجاهل هذا المعيار»،
والنص يُؤجَّل ٢٠٠ مللي ثانية أثناء الكتابة فقط.

### الحذف والمشاركة

- الحذف: تأكيد صريح أولاً، ثم حذف ملفات الصور والمصغّرات، ثم حذف الصف — بهذا الترتيب حتى لا تبقى صور يتيمة.
- المشاركة: النص دائماً، والصور عبر `FileProvider` (بلا إذن تخزين): صورة → `SEND`، عدة صور → `SEND_MULTIPLE`.

### الموقع والخريطة (المرحلة 3)

- **المزوّد:** MapLibre 11 + نمط OpenFreeMap (`tiles.openfreemap.org/styles/liberty`) — بلا مفتاح API ولا حساب.
  الإسناد (OpenStreetMap) ظاهر على الخريطة كما تشترطه الرخصة.
- **الدبابيس:** تُرسم بطبقة الرموز الأصلية في MapLibre (`SymbolManager`) لا بإسقاط يدوي على Compose،
  فتبقى ملتصقة بالأرض أثناء السحب والتقريب، والنقر يُلتقط من الخريطة نفسها.
  كل دبوس صورة دائرية من النسخة المصغّرة للذكرى، أو دائرة بلون المزاج إن لم توجد صورة.
- **ثلاث طرق لإضافة موقع:** الموقع الحالي (FusedLocationProviderClient)، البحث بالاسم (Geocoder)،
  أو تحريك الخريطة وتأكيد المركز (مع محاولة معرفة اسم المكان).
- **الأذونات:** لا يُطلب إذن الموقع إلا عند اختيار «موقعي الحالي»، وبعد نافذة شرح صريحة.
  البحث والاختيار من الخريطة يعملان بلا أي إذن موقع.
- **الإنترنت:** مطلوب فقط لبلاطات الخريطة وأسماء الأماكن؛ عند فشله تُعرض بطاقة واضحة مع زر إعادة المحاولة،
  وكل الذكريات تبقى قابلة للعرض والتعديل.
- **من الذكرى إلى الخارج:** زر الموقع في شاشة العرض يفتح تطبيق الخرائط المثبّت (`geo:` ثم رابط ويب كبديل).

### التقويم والإحصائيات (المرحلة 4)

- **التقويم** يبدأ بالأحد (كما هو معتاد هنا)، ويعرض شبكة الشهر كاملة مع أيام الشهر السابق/التالي باهتة.
  كل يوم سُجّلت فيه ذكرى يظهر بصورته المصغّرة، وإن لم تكن هناك صورة تظهر نقطة بلون المزاج.
  الأيام القادمة/الفارغة لا تُفتح (لا إجراء بلا نتيجة). الضغط على يوم يفتح لوحة بذكرياته (حتى ٣) للوصول السريع.
  التنقّل بين الشهور بحركة أفقية قصيرة في اتجاه الحركة.
- **الإحصائيات** تُحسب من نفس قائمة الذكريات التي تعرضها الشاشة الأخرى (`StatsCalculator` دالة خالصة بلا أندرويد،
  قابلة للاختبار وحدها): أيام مسجّلة، عدد الذكريات والصور، أماكن مختلفة، أطول سلسلة، السلسلة الحالية،
  توزيع المزاج بأشرطة ملوّنة، أكثر ٣ أماكن، وخريطة نشاط لآخر ١٢ أسبوعاً (الأحدث على اليمين في RTL).
- **السلسلة الحالية** تُحسب من اليوم أو أمس، حتى لا تنكسر قبل نهاية اليوم.

### الإسناد

- **الخطوط** — التطبيق و«المجلة» المصدَّرة يستخدمان **IBM Plex Sans Arabic** (عربي + لاتيني) تحت رخصة SIL Open Font License 1.1. التطبيق يحمل الأوزان كاملة، والمجلة لا تُضمّن إلا المجموعة الفرعية اللازمة. نص الرخصة: [`docs/fonts/OFL.txt`](docs/fonts/OFL.txt).
- **الخريطة** — تُرسم بـ [MapLibre Native for Android](https://maplibre.org/) (رخصة BSD 2-Clause)، والبلاطات والنمط من [OpenFreeMap](https://openfreemap.org/) (رخصة MIT)، وبيانات الخريطة © مساهمو OpenStreetMap تحت رخصة ODbL 1.0. الإسناد المطلوب ظاهر على شاشة الخريطة.
