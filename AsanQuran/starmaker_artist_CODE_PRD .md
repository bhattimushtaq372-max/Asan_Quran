# CODE PRD — Noor-ul-Quran
### Package: `ui_kits/starmaker_artist`

| Field | Value |
|---|---|
| Document | Code PRD (2 of 2) — pair with `starmaker_artist_DESIGN_PRD.md` |
| Package name | `starmaker_artist` |
| Path | `ui_kits/starmaker_artist` |
| Type | Standalone Flutter package (screens + logic + assets), runnable via its own `example/` app |
| Stack | Flutter (stable) · Dart 3 · Riverpod · Drift (SQLite) · Clean Architecture |
| Reference app | `com.atq.quranemajeedapp.org.atq` |
| Version | 1.0 |
| Date | 12 Aug 2026 |

> **Stack assumption:** `ui_kits/<snake_case>` is your Flutter package convention, so this PRD is written for Flutter/Dart. If this module is meant to be Kotlin + Jetpack Compose instead, say so and I'll re-issue this file with the same structure mapped to Compose/Hilt/Room — the design PRD stays unchanged either way.

---

## 1. Scope

Build a **complete, self-contained, fully offline Quran reader** as a Flutter package. The package owns its screens, state, database, assets and theme. The host app only calls `StarmakerArtistApp()` or mounts `starmakerArtistRoutes`.

**Hard constraints (test-enforced):**

| # | Constraint | Enforcement |
|---|---|---|
| 1 | Runs on **all Android versions** — `minSdkVersion 21` (Android 5.0) → `targetSdkVersion 36` | CI builds + smoke test on API 21, 23, 26, 29, 31, 33, 34, 35 emulators |
| 2 | **No paid content, API, SDK or asset** — every dependency, font, text and icon is free/OSS/public-domain | `dependency_check` CI step + `LICENSES.md` audit |
| 3 | **Google Play policy compliant** — privacy policy, correct Data Safety, no sensitive permissions, no dark patterns | Pre-submit checklist §15 |
| 4 | **Fully offline** — 100% of core features work in airplane mode from first launch | Integration test runs with network disabled |
| 5 | **No ads, no IAP, no analytics by default** | No AdMob/Firebase-Analytics dependency in `pubspec.yaml` |

---

## 2. Technical analysis

### 2.1 The four real engineering problems

**P1 — Complex-script text rendering.** Nastaliq and Uthmani Arabic with harakat are the heaviest text this app draws. Flutter's text layout on Nastaliq at large sizes on API 21–23 devices can drop frames.
*Mitigation:* pre-measure and cache `TextPainter` results per (text, font, size, width) in an LRU cache; lazy-build ayah blocks via `SliverList` (never `Column` of 286 children); `RepaintBoundary` per `AyahBlock`; ship the Nastaliq font subset without unused Unicode ranges.

**P2 — Large offline dataset.** ~6,236 ayat × (Arabic + up to 3 translations + tafseer + word-by-word ≈ 78k words). Naive JSON parse at launch = 3–6 s freeze and 150 MB+ heap on low-end devices.
*Mitigation:* ship a **pre-built read-only SQLite file** in assets, copied to app documents on first run (with a determinate progress screen), then queried lazily by surah/page. Never load the full text into memory. FTS5 virtual tables for search built at asset-build time, not at runtime.

**P3 — Layout collapse / padding drift** (the recurring defect).
*Mitigation:* structural laws in DESIGN PRD §7 encoded as (a) a token-only theme extension, (b) custom lint rules, (c) a golden-test matrix, (d) an `overflow`-detecting test that fails the build on any `RenderFlex overflowed` log line.

**P4 — Fragmentation.** API 21 has no runtime permissions, no notification channels, no `WorkManager` guarantees, no predictive back; API 33+ has all four plus `POST_NOTIFICATIONS`.
*Mitigation:* a single `PlatformCapabilities` facade; every OS-dependent path has an explicit branch and an emulator test.

### 2.2 Content sourcing (free only)

| Content | Source | Licence handling |
|---|---|---|
| Arabic Uthmani text | Tanzil.net Uthmani text | Free for redistribution under Tanzil terms; ship unmodified + attribution in `SOURCES.md` and the in-app Sources screen |
| Urdu translation | Free/permitted translations only (e.g. public-domain or explicitly redistributable Tanzil translation files) | Record translator + licence per file; **do not ship any translation whose licence you cannot cite** |
| English translation | Public-domain translation | Same |
| Tafseer | Only texts with explicit free-redistribution permission | Same. If permission is unclear, ship without that tafseer rather than risk a takedown |
| Word-by-word | Free word-by-word corpus with a permissive licence | Same |
| Fonts | Amiri Quran, Noto Naskh Arabic, Noto Kufi Arabic, Scheherazade New, Lateef, Noto Nastaliq Urdu, Gulzar, Noto Sans Arabic, Inter, Fraunces — all OFL | `LICENSES.md` + in-app Licences screen |
| Audio (optional) | Free public recitation CDN, downloaded on explicit user action only | Never bundled; never auto-downloaded |
| Prayer times | Computed on-device (astronomical algorithm) — **no API** | — |
| City coordinates | Bundled offline city dataset with a free licence | — |

> **Rule:** every asset gets a row in `assets/SOURCES.md` with name, origin, licence and date fetched. A build fails if an asset file has no row.

---

## 3. Architecture

**Clean Architecture, 3 layers, feature-first.**

```
presentation  →  domain  ←  data
  (widgets,      (entities,   (drift DAOs,
   Riverpod       use cases,   asset loaders,
   notifiers)     repo IFs)    repo impls)
```

- `domain` has **zero** Flutter imports.
- `presentation` never touches Drift types.
- Every use case is a single-responsibility callable class.
- State: **Riverpod** (`riverpod_generator`), `AsyncNotifier` for anything I/O-bound.
- Navigation: **GoRouter**, declarative, deep-linkable (notification taps route to `/reader/:surah/:ayah`).
- Errors: `Result<T, Failure>` sealed class — no thrown exceptions across layer boundaries.

---

## 4. Package layout

```
ui_kits/starmaker_artist/
├── pubspec.yaml
├── README.md
├── LICENSES.md
├── CHANGELOG.md
├── analysis_options.yaml          # + custom lint rules (§12.3)
├── assets/
│   ├── db/quran.db                # pre-built, read-only, gzipped
│   ├── fonts/…                    # 10 OFL families, subset
│   ├── data/duas.json
│   ├── data/cities.json
│   ├── data/privacy_policy.md
│   ├── SOURCES.md
│   └── icons/                     # self-drawn SVG → vector_graphics
├── lib/
│   ├── starmaker_artist.dart      # single public export
│   └── src/
│       ├── app/
│       │   ├── app.dart           # StarmakerArtistApp
│       │   ├── router.dart
│       │   └── bootstrap.dart     # db copy, prefs, capabilities
│       ├── theme/
│       │   ├── tokens.dart        # colours, spacing, radii, motion  ← ONLY hex/dp in the package
│       │   ├── typography.dart
│       │   ├── reading_themes.dart
│       │   └── noor_theme.dart    # ThemeExtension<NoorTokens>
│       ├── components/            # C1–C24 from Design PRD §8
│       ├── core/
│       │   ├── platform/capabilities.dart
│       │   ├── result.dart
│       │   ├── extensions/
│       │   └── utils/text_measure_cache.dart
│       ├── data/
│       │   ├── db/ (drift schema, daos)
│       │   ├── prefs/
│       │   └── repositories/
│       ├── domain/
│       │   ├── entities/
│       │   ├── repositories/
│       │   └── usecases/
│       └── features/
│           ├── onboarding/  browse/  reader/  search/  bookmarks/
│           ├── notes/  khatm/  prayer/  qibla/  duas/  tasbeeh/
│           ├── settings/  themes/  audio/  about/  backup/
│           └── shell/       # bottom nav, exit handler
├── test/                          # unit + widget
├── test_goldens/                  # golden matrix (§12.2)
├── integration_test/
└── example/                       # runnable demo app
```

**Public API surface (everything else is `src/`, not exported):**

```dart
export 'src/app/app.dart'        show StarmakerArtistApp;
export 'src/app/router.dart'     show starmakerArtistRoutes;
export 'src/theme/noor_theme.dart' show NoorTheme, NoorTokens;
```

---

## 5. Dependencies (all free / permissive)

| Package | Purpose | Notes |
|---|---|---|
| `flutter_riverpod`, `riverpod_annotation` | State | |
| `go_router` | Navigation | |
| `drift`, `sqlite3_flutter_libs` | DB + FTS5 | Bundles SQLite → identical behaviour on API 21 |
| `shared_preferences` | Small prefs | |
| `path_provider` | App dirs | |
| `flutter_local_notifications` | Notifications, all API levels | |
| `permission_handler` | `POST_NOTIFICATIONS` on API 33+ | |
| `timezone` | Correct scheduling across DST | |
| `flutter_compass` (or raw sensors) | Qibla | Must handle no-magnetometer |
| `share_plus` | Share text/image | Uses system sheet — **no storage permission** |
| `file_picker` / `file_selector` | Backup restore | SAF-based, no storage permission |
| `screenshot` | Share-as-image render | |
| `flutter_svg` / `vector_graphics` | Icons | |
| `intl` | Dates, numerals | |
| `hijri` (or on-device calc) | Hijri date | Offline |
| `wakelock_plus` | Keep screen on | |
| `dio` or `http` | **Optional audio download only** | |
| `just_audio` | Audio playback | Only when a download exists |

**Explicitly forbidden:** AdMob, Firebase (any module), any analytics SDK, any paid API client, any package with a non-permissive licence, any package whose Android plugin raises `minSdk` above 21.

---

## 6. Database schema (Drift / SQLite)

### 6.1 Read-only content (shipped, in `quran.db`)

```sql
surahs(id INT PK, name_ar TEXT, name_ur TEXT, name_en TEXT, name_translit TEXT,
       ayah_count INT, revelation_type INT, revelation_order INT, start_page INT)

ayahs(id INT PK, surah_id INT, ayah_no INT, text_uthmani TEXT, text_simple TEXT,
      juz INT, hizb INT, ruku INT, page INT, manzil INT, sajda INT,
      UNIQUE(surah_id, ayah_no))

translations(id INT PK, code TEXT, name TEXT, author TEXT, lang TEXT,
             direction INT, licence TEXT, source TEXT)

translation_texts(translation_id INT, ayah_id INT, body TEXT,
                  PRIMARY KEY(translation_id, ayah_id))

tafseers(id INT PK, code TEXT, name TEXT, author TEXT, lang TEXT, licence TEXT)
tafseer_texts(tafseer_id INT, ayah_id INT, body TEXT,
              PRIMARY KEY(tafseer_id, ayah_id))

words(id INT PK, ayah_id INT, position INT, text_ar TEXT,
      gloss_ur TEXT, gloss_en TEXT, root TEXT)

juzs(id INT PK, start_ayah_id INT, end_ayah_id INT)
rukus(id INT PK, surah_id INT, start_ayah INT, end_ayah INT)
pages(id INT PK, start_ayah_id INT, end_ayah_id INT)
duas(id INT PK, category TEXT, title_ur TEXT, title_en TEXT,
     text_ar TEXT, translit TEXT, meaning_ur TEXT, meaning_en TEXT, reference TEXT)
cities(id INT PK, name TEXT, country TEXT, lat REAL, lng REAL, tz TEXT)
```

**FTS5** (built at asset-build time):
```sql
CREATE VIRTUAL TABLE fts_arabic     USING fts5(text_simple, content='ayahs');
CREATE VIRTUAL TABLE fts_translation USING fts5(body, content='translation_texts');
CREATE VIRTUAL TABLE fts_tafseer     USING fts5(body, content='tafseer_texts');
```
Arabic search normalises: strip harakat, unify alef forms (أ إ آ → ا), unify ya/alef-maqsura, unify ta-marbuta. Urdu search normalises Arabic/Urdu yeh and heh variants. Normalisation runs on both the index and the query.

### 6.2 User data (created at runtime, `user.db`)

```sql
bookmarks(id PK, ayah_id, folder_id, label, created_at)
bookmark_folders(id PK, name, colour, created_at)
notes(id PK, ayah_id, body, created_at, updated_at)
last_read(id PK=1, ayah_id, scroll_offset REAL, updated_at)
reading_sessions(id PK, started_at, ended_at, ayat_read, pages_read)
khatm_plan(id PK=1, total_days, started_at, pages_per_day, is_active)
khatm_progress(date PK, pages_done, completed INT)
streaks(id PK=1, current, longest, last_active_date)
tasbeeh_sessions(id PK, target, count, created_at)
prayer_settings(id PK=1, city_id, method, asr_juristic, high_lat_rule, offsets JSON)
downloads(reciter_code PK, surah_id, bytes, state)
settings_kv(key PK, value)
```

**Migrations:** Drift schema versioning from day one, generated verification files committed. Migration runs behind the "Preparing your Quran" screen (Design S31). Never lose user data on upgrade — migration tests required for every version bump.

---

## 7. Feature modules — implementation + acceptance criteria

### F01 Bootstrap
- On first run: copy gzipped `quran.db` from assets → documents dir, decompress in an isolate, verify row counts (`ayahs = 6236`), set `db_ready`.
- Show determinate progress if the copy exceeds 400 ms.
- **AC:** cold first launch on API 21 low-end device completes in ≤ 6 s; subsequent cold starts ≤ 1.5 s to interactive Home.
- **AC:** if copy fails (no space), show a blocking `ErrorState` with exact MB required and a retry.

### F02 Onboarding (S02–S03)
- Shown once, keyed by `onboarding_done`. Language, translation, reading theme captured.
- **AC:** zero permission requests during onboarding. Verified by an integration test asserting no permission channel call.

### F03 Home (S04)
- `CustomScrollView`. Continue-reading provider reads `last_read` (join to surah/ayah).
- **AC:** Home first frame renders from cached prefs without waiting on DB; DB-backed cards shimmer then fill.

### F04 Browse (S05)
- Four tabs share one `IndexedStack` of `CustomScrollView`s to preserve scroll position.
- Surah filter is in-memory over 114 rows (no DB query).
- **AC:** switching tabs preserves scroll offset; filtering 114 surahs is < 16 ms.

### F05 Reader (S06) — the critical path
- `SliverList.builder` over ayah indices; each item is a `RepaintBoundary(AyahBlock)`.
- Data loaded per surah in one query (Arabic + selected translation + tafseer + words joined), streamed into an immutable list.
- `ScrollablePositionedList`-style index tracking to save the exact ayah + offset (debounced 500 ms + on `dispose` + on `AppLifecycleState.paused`).
- Layer toggles rebuild only the affected sub-widgets (separate providers per layer flag).
- Slider layout = `PageView.builder` over pages; each page body is its own scroll view.
- **AC:** scrolling Al-Baqarah (286 ayat) with all layers on holds ≥ 55 fps on a mid-range device and ≥ 30 fps on API 21 reference hardware.
- **AC:** memory does not exceed 180 MB while scrolling Al-Baqarah with tafseer on.
- **AC:** killing the app mid-surah and reopening restores the same ayah, ±1 line.
- **AC:** toggling word-by-word does not change the currently-visible ayah.

### F06 Ayah actions / multi-select (S07–S08)
- Copy, share text, share image, bookmark, note, play, tafseer jump, page jump.
- Multi-select capped at 50 ayat for share (beyond that, offer "share as file").
- **AC:** selection highlight uses a background painter — `AyahBlock` padding is byte-identical selected vs unselected (golden test).

### F07 Reader settings (S09)
- All values in `settings_kv`, applied via a `ReadingPrefs` provider consumed by a `ReadingStyle` inherited widget.
- **AC:** changing Arabic font size updates the live preview and the reader in < 100 ms, with no scroll jump beyond the natural reflow of the current ayah.

### F08 Search (S11)
- FTS5 `MATCH` with prefix tokens; results paged 30 at a time; snippet via `snippet()`.
- Debounce 300 ms; queries run on the Drift background isolate.
- **AC:** a 3-character Urdu query over the full tafseer returns the first page in < 400 ms on mid-range hardware.
- **AC:** results highlight every occurrence of the normalised query.

### F09 Bookmarks & folders (S12)
- Undoable delete (soft-delete flag + 4 s timer, hard-delete after).
- **AC:** 1,000 bookmarks render smoothly; folder move is transactional.

### F10 Notes (S13–S14)
- Autosave draft to memory; explicit save to DB. Export → concatenated `.txt` via `share_plus`.
- **AC:** no storage permission requested on any API level.

### F11 Khatm plan & streak (S15–S16)
- Plan generates daily page targets; progress marked automatically as pages are scrolled past (page fully scrolled = counted) and manually.
- Streak increments once per calendar day in the device timezone; a day with ≥ 1 ayah read counts.
- **AC:** timezone/DST change does not double-count or break a streak (unit tests with fixed clocks).

### F12 Prayer times (S17)
- On-device astronomical calculation. 7 methods (MWL, ISNA, Egyptian, Makkah, Karachi, Tehran, Jafari), Hanafi/Standard Asr, 3 high-latitude rules, per-prayer manual offsets.
- **No location permission required.** Manual city picker over the bundled `cities` table with search.
- Optional "Use my location" appears only if the user taps it; denial is non-blocking and never repeats.
- **AC:** computed times match a reference table for 10 cities within ±1 minute.
- **AC:** the feature is fully usable with location permission permanently denied.

### F13 Qibla (S18)
- Bearing = great-circle initial bearing from selected city to Makkah (21.4225, 39.8262).
- Sensor smoothing: low-pass filter α = 0.15; accuracy indicator from sensor status.
- **AC:** on a device without a magnetometer, the degree-fallback UI shows and no crash occurs (tested with a fake sensor provider).

### F14 Duas (S19) & Tasbeeh (S20)
- Duas from bundled JSON → DB. Tasbeeh persists count across process death via `settings_kv`.
- **AC:** rotating or backgrounding during a tasbeeh session preserves the count.

### F15 Themes (S21) & Settings (S22)
- Reading theme is a `ThemeExtension`; switching cross-fades in `motion.slow`.
- **AC:** theme change does not rebuild the reader's scroll position.

### F16 Notifications (S23) — see §8

### F17 Audio downloads (S24)
- Optional. Per-surah download with resume, Wi-Fi-only option, cancel, delete, and a visible MB counter.
- Playback from local file only. Streaming is opt-in and clearly labelled.
- **AC:** with no downloads and no network, every non-audio feature works and the audio button shows a clear, non-error explanation.

### F18 About, Sources, Privacy, Licences (S25–S26)
- Privacy policy rendered from bundled markdown; also links to the hosted URL.
- **AC:** all three screens open with the network disabled.

### F19 Backup & restore (S27)
- JSON export of bookmarks, folders, notes, settings, last-read, khatm, streaks. Versioned schema field.
- Restore validates version, shows counts, offers merge or replace.
- **AC:** restore is atomic — a failed restore leaves the old data intact.

### F20 Share as image (S28)
- Render an off-screen `RepaintBoundary` at 1080×1350, `pixelRatio` computed for the target size, save to temp, share via system sheet.
- Auto-shrink type by 2 pt steps to a floor, then truncate with the reference appended.
- **AC:** no text ever overflows the canvas across the four templates and the longest ayah (2:282).

### F21 Shell & exit (S30) — see §9

---

## 8. Notifications — implementation

### 8.1 Manifest

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.VIBRATE" />
<!-- Only if the user enables "Precise prayer alerts": -->
<uses-permission android:name="android.permission.USE_EXACT_ALARM"
                 android:minSdkVersion="33" />
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM"
                 android:maxSdkVersion="32" />
```

**No** `INTERNET`-gated features on the critical path, **no** location permission, **no** storage permission, **no** `FOREGROUND_SERVICE`.

### 8.2 Channels (created on API 26+, skipped below)

| ID | Name | Importance |
|---|---|---|
| `daily_ayah` | Daily Ayah | Default |
| `reading_reminder` | Reading reminder | Default |
| `prayer_alerts` | Prayer alerts | High |
| `downloads` | Downloads | Low |

Small icon: monochrome `ic_stat_noor` (white-on-transparent, all densities) — a coloured launcher icon renders as a white square on API 21+.

### 8.3 Permission flow (matches DESIGN PRD §11)

```dart
Future<NotifResult> enable(NotifKind kind) async {
  if (!await _primerAccepted(kind)) return NotifResult.declined;   // primer sheet first
  if (caps.sdkInt >= 33) {
    final s = await Permission.notification.request();
    if (s.isPermanentlyDenied) return NotifResult.blocked;         // → inline "Open settings"
    if (!s.isGranted)          return NotifResult.declined;        // → snackbar, no re-prompt
  }
  await _createChannelIfNeeded(kind);
  await _schedule(kind);
  return NotifResult.enabled;
}
```

- Request happens **only** at the three triggers in DESIGN PRD §11.1.
- `blocked` state is persisted; the app never calls `request()` again — it deep-links to system settings.
- On every `AppLifecycleState.resumed`, re-check `areNotificationsEnabled()` and reconcile the Settings UI.

### 8.4 Scheduling

- Daily Ayah + reading reminder: `zonedSchedule` with `AndroidScheduleMode.inexactAllowWhileIdle`, `DateTimeComponents.time`. **Inexact by design** — avoids `SCHEDULE_EXACT_ALARM` policy review.
- Prayer alerts: inexact by default; `exactAllowWhileIdle` only if the user enables "Precise prayer alerts", with `canScheduleExactAlarms()` checked on Android 12+ and a link to the system setting if false.
- `timezone` package initialised with the device zone; reschedule on `TZ` change and on `BOOT_COMPLETED`.
- API 21–23 Doze/idle: use `AllowWhileIdle` variants; accept ±15 min drift and say so in the UI copy ("around 8:00 AM").
- Tapping a notification routes via GoRouter deep link `/reader/{surah}/{ayah}?highlight=1`, including from a cold start (`getNotificationAppLaunchDetails`).

---

## 9. Exit dialog — implementation

```dart
// features/shell/exit_handler.dart
PopScope(
  canPop: false,
  onPopInvokedWithResult: (didPop, _) async {
    if (didPop) return;
    if (!isHomeTab)        { goToHomeTab();      return; }
    if (scrollOffset > 0)  { animateToTop();     return; }
    if (_dialogOpen)       { _dismissDialog();   return; } // 2nd back = Stay
    final leave = await showExitDialog(context); // Design S30
    if (leave == true) {
      await ref.read(sessionRepo).flushNow();    // last-read + reading time
      await SystemNavigator.pop();
    }
  },
)
```

- Uses `PopScope` (not deprecated `WillPopScope`), so **predictive back on Android 14+** does not preview a false exit.
- No ads, no promo grid, no more-apps list inside the dialog.
- In-app review is requested at most once per 30 days after ≥ 5 sessions, via the official in-app review API, and only outside the dialog decision path — never gated on a rating.
- **AC:** an integration test asserts the app never exits on a single unconfirmed back press.

---

## 10. Android compatibility matrix

| API | Version | Special handling |
|---|---|---|
| 21–22 | 5.0–5.1 | No notification channels. No runtime permissions. MultiDex enabled. Avoid shadows and `BackdropFilter`. Vector drawables via support lib. `sqlite3_flutter_libs` supplies modern SQLite with FTS5 (system SQLite here lacks it). |
| 23 | 6.0 | Runtime permissions begin (none needed except optional location). |
| 24–25 | 7.0–7.1 | Multi-window layout must not break; test 50/50 split. |
| 26–27 | 8.0–8.1 | Notification channels required. Background execution limits — use scheduled alarms, not services. Adaptive icon. |
| 28 | 9 | Non-HTTPS blocked by default — fine, all optional downloads are HTTPS. |
| 29 | 10 | Scoped storage — we never touch external storage. Dark theme system setting honoured. |
| 30–31 | 11–12 | `SCHEDULE_EXACT_ALARM` gating; splash screen API; Material You available but never required. |
| 32 | 12L | Large-screen layout checks. |
| 33 | 13 | `POST_NOTIFICATIONS` runtime permission; themed monochrome icon; per-app language. |
| 34 | 14 | Predictive back; `USE_EXACT_ALARM` restrictions; foreground-service types (unused). |
| 35–36 | 15–16 | **Edge-to-edge enforced** — apply `SystemUiOverlayStyle` + `SafeArea` correctly on every screen; 16 KB page-size compatible native libs; verify no deprecated APIs. |

**Build config**

```gradle
minSdkVersion 21
targetSdkVersion 36
multiDexEnabled true
ndk { abiFilters "armeabi-v7a", "arm64-v8a", "x86_64" }
// R8 full mode; ProGuard keep rules for drift, sqlite3, flutter_local_notifications
// App Bundle + language/density/abi splits
```

---

## 11. Performance budgets (CI-enforced)

| Metric | Budget |
|---|---|
| Cold start to interactive (mid-range, warm DB) | ≤ 1.5 s |
| First-run DB setup (low-end API 21) | ≤ 6 s, with progress |
| Reader scroll (Al-Baqarah, all layers) | ≥ 55 fps mid-range / ≥ 30 fps API 21 |
| Jank frames during a 30 s reader scroll | < 1% |
| Peak memory in reader | ≤ 180 MB |
| Search first page (FTS5, tafseer) | ≤ 400 ms |
| Release APK (arm64 split) | ≤ 40 MB |
| Install size | ≤ 95 MB after DB expansion |
| Battery: idle background drain | ~0 (no services, no polling) |

---

## 12. Anti-collapse enforcement (the padding/overflow problem, solved in code)

### 12.1 Token-only theming

```dart
@immutable
class NoorTokens extends ThemeExtension<NoorTokens> {
  final NoorSpacing space;    // s1..s10
  final NoorLayout layout;    // gutter, radii, heights
  final NoorPalette colour;
  final NoorMotion motion;
}
```
Access is always `context.noor.space.s4`. **No literal `EdgeInsets.all(16)` anywhere.**

### 12.2 Golden test matrix

`test_goldens/` renders **every screen** across the DESIGN PRD §7.4 matrix:
5 widths × 4 font scales × 4 themes × 2 directions × 5 content states.
A test fails if:
- a golden differs beyond tolerance, **or**
- the Flutter error log contains `RenderFlex overflowed` / `A RenderFlex overflowed by`, **or**
- any rendered tap target measures < 48 dp, **or**
- any `Text` is clipped (measured height < intrinsic height).

```dart
testWidgets('no overflow across matrix', (t) async {
  final errors = <String>[];
  FlutterError.onError = (d) => errors.add(d.toString());
  for (final c in kMatrix) { await t.pumpNoor(screen, c); }
  expect(errors.where((e) => e.contains('overflowed')), isEmpty);
});
```

### 12.3 Custom lint rules (`custom_lint`)

| Rule | Fails on |
|---|---|
| `no_raw_edge_insets` | `EdgeInsets` with a numeric literal outside `theme/` |
| `no_raw_color` | `Color(0x…)` outside `tokens.dart` |
| `no_nested_scrollables` | A scrollable inside a scrollable on the same axis |
| `no_expanded_in_scroll` | `Expanded`/`Spacer` inside a `SingleChildScrollView` subtree |
| `row_text_must_flex` | `Text` directly inside `Row` without `Expanded`/`Flexible` |
| `no_shrinkwrap_long_list` | `shrinkWrap: true` with `NeverScrollableScrollPhysics` |
| `single_safearea` | Nested `SafeArea` |
| `scroll_needs_bottom_pad` | Scroll view without a bottom padding token |
| `no_fixed_height_text` | `SizedBox(height:)` wrapping a `Text` |
| `min_tap_target` | `IconButton` with a size below 48 |

### 12.4 The `Gap` convention
Spacing between siblings is `Gap(context.noor.space.s4)` only. `margin:` on list children is banned by review. Children own padding; parents own gaps.

### 12.5 Debug overlay
A `--dart-define=NOOR_GRID=true` build overlays the 4 dp grid and outlines every padding box — used during design review.

---

## 13. Testing strategy

| Layer | Coverage target | Contents |
|---|---|---|
| Unit (domain) | ≥ 90% | Use cases, prayer-time math vs reference tables, streak/DST logic, Arabic/Urdu search normalisation, khatm plan generation, bearing calculation |
| Data | ≥ 80% | DAO queries, FTS ranking, migrations (every version pair), backup/restore round-trip |
| Widget | All components C1–C24 | States, RTL, font scaling, tap targets |
| Golden | All 32 screens | §12.2 matrix |
| Integration | 12 flows | First run → read → bookmark → note → search → restore; notification opt-in on API 21 / 26 / 33; permanent-denial path; exit dialog; airplane-mode full pass; low-storage first run; backup/restore across a reinstall |
| Manual device | 8 emulators + 3 physical | API 21, 23, 26, 29, 31, 33, 34, 35; a 1 GB-RAM physical device is mandatory |

---

## 14. User stories with engineering acceptance criteria

| ID | Story | AC (testable) |
|---|---|---|
| U01 | Resume exactly where I left off | `last_read` written within 500 ms of scroll idle and on `paused`; restore lands within ±1 line |
| U02 | See Arabic + WBW + translation + tafseer together | One query per surah; layer toggles do not refetch |
| U03 | Change Arabic font and size instantly | Applied in < 100 ms; persisted; survives restart |
| U04 | Read at night without eye strain | Raat theme `#000000`, AA contrast asserted in test |
| U05 | Search Urdu tafseer | FTS5 result page < 400 ms; normalised matching for yeh/heh variants |
| U06 | Jump to 18:10 | Validation rejects out-of-range with inline error; navigation is O(1) |
| U07 | Unlimited bookmarks in folders | 1,000-row list scrolls at ≥ 55 fps; folder move transactional |
| U08 | Private notes, exportable | No storage permission; export via system share |
| U09 | One daily ayah notification | Fires within the OS window on API 21/26/33; tap deep-links to the ayah from cold start |
| U10 | Never asked for permissions I don't need | Manifest contains no location/storage/camera/contacts permissions |
| U11 | Khatm plan with daily target | Plan regenerates on change; progress survives DST and timezone change |
| U12 | Prayer times without location | Fully functional with location permanently denied |
| U13 | Qibla on a phone with no compass | Fallback UI, no crash, bearing shown in degrees |
| U14 | Everything works offline | Full integration suite passes with the network disabled |
| U15 | Back button doesn't kill my session | Exit dialog; single unconfirmed back never exits; state flushed before exit |
| U16 | Move to a new phone with my data | Backup/restore round-trip preserves all user tables |
| U17 | Know where the text comes from | Sources screen lists author, source and licence for every bundled text |
| U18 | App works on my old Android 5 phone | Smoke test green on API 21; APK ≤ 40 MB |

---

## 15. Google Play compliance checklist

- [ ] **Privacy policy** hosted at a public URL **and** bundled in-app (offline readable); linked from the store listing and Settings
- [ ] **Data Safety form:** no data collected, no data shared, no data sold; user data stays on device; optional audio downloads use HTTPS; deletion = uninstall or "Reset app"
- [ ] **Permissions:** only `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE` (+ exact-alarm only if the precise-prayer feature ships). Each has an in-context rationale
- [ ] **No** location, storage, contacts, camera, mic, phone, SMS, `QUERY_ALL_PACKAGES`, accessibility-service or device-admin
- [ ] **Notification policy:** opt-in only, user-controllable per channel, no promotional content, no notification spam
- [ ] **No ads, no IAP** — declared accurately in the listing
- [ ] **Families / content rating:** Everyone; questionnaire answered honestly
- [ ] **Target API level** meets the current Play requirement (36) with `minSdk 21`
- [ ] **App Bundle** (`.aab`) upload; 16 KB page-size compatible native libs
- [ ] **No copyright infringement:** every text and font licence recorded in `LICENSES.md` and shown in-app; no scraped paid tafseer, no ripped audio
- [ ] **Accurate store listing:** screenshots from the real app; no claims about features that need a network when the app is described as offline
- [ ] **Deceptive-behaviour check:** exit dialog contains no ads or misleading buttons; no forced ratings; no fake "update required" prompts
- [ ] **Account deletion policy:** N/A — no accounts; state this explicitly in the policy
- [ ] **Children's privacy (COPPA/GDPR-K):** no data collection, no ads → compliant; state in policy
- [ ] **In-app review** used only through the official API, unincentivised

---

## 16. Delivery plan

| Phase | Days | Output |
|---|---|---|
| 0 — Content pipeline | 3 | Build script producing `quran.db` + FTS from licensed sources; `SOURCES.md` |
| 1 — Foundation | 3 | Package skeleton, tokens, theme extension, lint rules, golden harness |
| 2 — Components | 4 | C1–C24 + component goldens |
| 3 — Data + domain | 4 | Drift schema, DAOs, repos, use cases, unit tests |
| 4 — Reader | 6 | S06–S10, perf budget met |
| 5 — Browse/Search/Bookmarks/Notes | 5 | S05, S11–S14 |
| 6 — Habit + utilities | 5 | S15–S20 |
| 7 — Settings, themes, about, backup | 4 | S21–S22, S25–S27 |
| 8 — Notifications + exit + shell | 3 | S23, S30, deep links |
| 9 — Onboarding + polish | 3 | S01–S03, S28–S29, S31–S32 |
| 10 — Compatibility + QA | 5 | Full API matrix, golden matrix green, perf profiling |
| 11 — Store prep | 2 | Assets, listing, Data Safety, policy |
| **Total** | **~47 dev-days** | |

---

## 17. Definition of done

- [ ] All 32 screens implemented and matching the design tokens exactly
- [ ] Golden matrix green; **zero** `RenderFlex overflowed` in any test log
- [ ] Custom lint rules pass with zero suppressions
- [ ] Full feature set verified in airplane mode from a fresh install
- [ ] Smoke + notification tests green on API 21, 23, 26, 29, 31, 33, 34, 35
- [ ] Performance budgets in §11 met and recorded
- [ ] `LICENSES.md` + `SOURCES.md` complete; every asset traceable to a free licence
- [ ] `pubspec.yaml` contains no ad, analytics or paid-API dependency
- [ ] Play compliance checklist §15 fully ticked
- [ ] Unit ≥ 90% (domain), data ≥ 80%; integration suite green
- [ ] Release `.aab` builds with R8 full mode, no missing ProGuard keeps
- [ ] `example/` app runs the package standalone
