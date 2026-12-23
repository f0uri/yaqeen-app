# يقين — Yaqeen

تطبيق إسلامي لأندرويد: قرآن، مواقيت صلاة، أذكار، حديث.
Native Kotlin + Jetpack Compose. Package: `com.user.yaqeen`.

## Phase 1 (this code)
- Home: next prayer + live countdown, today's times, continue reading, daily ayah.
- Prayer times computed locally (solar algorithm, no network). Default method:
  Morocco (Fajr 19°, Isha 17°, Dhuhr/Maghrib +5 min). Other methods + Hanafi
  Asr toggle in settings. Location permission with Marrakech fallback.
- Quran: all 114 surahs bundled offline (plain JSON asset, 1.38 MB; APK compresses it), reader with
  font-size control and last-read bookmark.
- Athkar: Hisn al-Muslim, 132 chapters bundled offline (plain JSON asset, 110 KB),
  tap counter with real repeat counts.
- Hadith: book list structure (full data = phase 2).
- Floating glass capsule navigator with fitted sliding droplet + search island.
  Western digits (123456789) everywhere, no emojis in UI, no blue press squares.
- Adhan foundation: exact-alarm scheduling, boot/timezone rescheduling,
  high-importance notification (audio playback = phase 2).
- Silent in-app OTA: `version.json` in repo root checked on launch and from
  settings, progress bar, PackageInstaller session install
  (`USER_ACTION_NOT_REQUIRED`, fallback to system dialog).
- Icon: Arabic letter yaa calligraphy droplet/flame, deep green on cream,
  two gold dots; adaptive vector + monochrome (no binary icon needed to build);
  Play Store 512 PNG is generated locally and not part of the source snapshot.

## Data sources and licenses
- Quran text: AlQuran Cloud API, `quran-uthmani` edition (Tanzil Uthmani text),
  https://api.alquran.cloud — fetched once by `tools/fetch_data.py`, validated
  (exactly 114 surahs / 6236 ayahs / canonical per-surah counts) and bundled.
  Ayah text is displayed exactly as received; never hand-edited.
- Athkar: Hisn al-Muslim official API, https://www.hisnmuslim.com/api/ar/
  (132 chapters, text + repeat counts stored verbatim).
- `tools/validate_data.py` re-validates the bundled assets offline; CI runs it
  before every build.

## Build
Golden set A (android-build-checklist): AGP 8.7.3 + Gradle 8.9 + JDK 17 +
compile/target SDK 35 + minSdk 26 + Kotlin 2.0.21 (Compose plugin same version)
+ Compose BOM 2024.10.01. No Gradle wrapper in repo; CI installs Gradle 8.9.
Local Gradle does not run on the dev VM — CI is the build proof.

- `.github/workflows/build.yml`: push/PR → validate data → debug APK artifact.
- `.github/workflows/release.yml`: tag `v*` → release APK → GitHub Release
  `yaqeen.apk` (the OTA download target). Release signing activates when the
  secrets exist: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
  `KEY_PASSWORD`. Set them before the first public release so OTA updates
  install over existing installs (same signing key required).

## OTA release checklist
1. Bump `versionCode` (+1, never reuse) and `versionName` in `app/build.gradle.kts`.
2. Update `version.json` (version, versionCode, apkUrl, changelog).
3. Tag `v<versionName>` and push; release workflow publishes `yaqeen.apk`.
4. Repo must stay PUBLIC (raw version.json + release asset are fetched anonymously).

## Phase 2
- Reciters audio: per-surah download + offline playback, ayah highlighting.
- Hadith full data (10 Arabic books, lazy sections, search).
- Tafsir (downloadable), tilawah hide-verse mode.
- Adhan audio playback (foreground service, per-prayer voices).
- Home-screen widgets (Glance), qibla compass, tasbeeh, khatmah tracker.
- Play Store: targetSdk 36 golden set B, store listing, privacy policy,
  developer account.
