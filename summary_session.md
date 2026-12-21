# Summary Session — Perbaikan Gameplay Rashvolt Road Legacy

- **Tanggal sesi:** 2026-12-20 s/d 2026-12-21
- **Repo:** `rainkidz/rashvolt_road_legacy`
- **Branch kerja:** `fix/p0-gameplay` (upstream: `origin/fix/p0-gameplay`)
- **Base:** `main` @ `89b4f3e`
- **Pull Request:** [#2 — fix: P0 gameplay bugs + P1 depth (Time Attack, combat, themes, audio)](https://github.com/rainkidz/rashvolt_road_legacy/pull/2)
- **Plan lengkap (lokal, tidak di repo):** `C:\Users\Tommy.Pradipta\.opencode\plan-rashvolt-gameplay-fix-2026-12-20.md`

## Status Saat Ini

- P0 (Task 0–8) dan P1 (Task 9–16) **selesai, teruji, ter-commit, dan ter-push**.
- PR #2 berstatus **OPEN** (belum di-merge, belum di-review).
- GitHub Actions **Android Debug Build** hijau. Run terakhir:
  https://github.com/rainkidz/rashvolt_road_legacy/actions/runs/50721577008
  Artifact `app-debug` (±34,9 MB) tersedia di halaman run.
- Working tree bersih.

## Yang Sudah Diimplementasi

### P0 — perbaikan bug & aturan
- Hapus multiplayer online palsu (echo websocket, bot simulasi, lobby).
- Cooldown serangan pemain 0,44 dtk; `REMOUNTING` tidak bisa gas/setir/nitro.
- Stat motor (`baseTopSpeed`, `baseAccel`, `baseArmor`) dipakai fisika; upgrade engine/gearbox/armor berpengaruh.
- Lalu lintas searah didaur ulang setelah terlewati.
- Aturan DNF: motor hancur (`bikeHealth <= 0`) atau habis waktu → DNF; hadiah hanya 4 besar; biaya bengkel $300; kas minus → bangkrut (reset upgrade, nama/unlock/tema dipertahankan).
- AI scaling terhadap top speed pemain + rubber-band + nitro burst.
- Koreksi jumlah pembalap (`TOTAL_RIDERS = 17`), jarak trek, bacaan top speed HUD.

### P1 — kedalaman gameplay
- **Time Attack:** 45 dtk awal, 2 checkpoint masing-masing +35 dtk, tanpa rival, DNF "TIME UP", hasil tidak mencatat karier.
- **Handling:** nitro hanya aktif di ≥85% top speed efektif (latch sampai <75%); genangan air menurunkan grip setir.
- **Combat:** senjata rival bisa direbut saat `pendingAttackStrikeDelay > 0`; backhand 70% damage; hit memberi `staggerTimer` 0,25 dtk yang memblokir AI menyerang dan memperlambat 0,92×.
- **Rival:** 3 arketipe deterministik (`AGGRESSIVE`, `DEFENSIVE`, `BULLY`) + taunt dengan cooldown 8 dtk + bubble taunt di panel rival dashboard.
- **Polisi:** denda $250 sekali per wipeout dalam radius 600 dari polisi; polisi tidak menyerang pemain yang `WIPEOUT`/`REMOUNTING`.
- **Audio:** musik synth looping per tema (Alpine 128, Pacific 136, Desert 144, Tokyo 152 BPM); berhenti saat keluar balapan.
- **Tema & progresi:** layout kurva/elevasi dan kepadatan lalu lintas berbeda per tema; Room v2→v3 (`MIGRATION_2_3`, kolom `unlockedThemeOrdinal`); unlock tema berikutnya hanya jika finis 4 besar (non-DNF) di tema yang sedang terbuka; kartu trek terkunci bergembok di menu.
- **Cleanup:** edit nama rider di Garasi (trim, maks 16 char, tolak kosong); hapus `RoadSegment.scenery`/`sceneryX`, `SoundEvent.CHEER`.

## Verifikasi

- Unit test game (Robolectric + JUnit): `:app:testDebugUnitTest` → **62 tes, 20 suite, 0 gagal**.
  - Suite: `AiPacingTest`, `BikeStatsTest`, `CombatCooldownTest`, `CombatDepthTest`, `EngineSmokeTest`, `HandlingTest`, `MusicSynthTest`, `PoliceFineTest`, `ProfileNameTest`, `RaceOutcomeTest`, `RemountTest`, `RivalArchetypeTest`, `ThemeIdentityTest`, `ThemeProgressTest`, `TimeAttackTest`, `TopSpeedTest`, `TrafficRecycleTest`, plus tes bawaan (`ExampleUnitTest`, `ExampleRobolectricTest`, `GreetingScreenshotTest`).
- `:app:assembleDebug` → **BUILD SUCCESSFUL** (lokal dan di GitHub Actions).
- Grep akhir bersih: `echo.websocket`, `isOnlinePlayer`, `OnlineMultiplayer`, `sceneryX`, `SoundEvent.CHEER`, `isMultiplayer`, `NetworkRoom` tidak ada di `app/src`.

## Workflow CI

File: `.github/workflows/android-debug.yml`
- Trigger: `pull_request` ke `main`, `push` ke `main`, `workflow_dispatch` (manual hanya jalan setelah file ada di default branch).
- Step: JDK 21 Temurin + cache Gradle → install SDK `platforms;android-36.1`, `build-tools;36.0.0`, `platform-tools` (mencari `sdkmanager` di `$ANDROID_HOME/cmdline-tools`) → generate `debug.keystore` (karena gitignored) → `./gradlew :app:assembleDebug` → upload artifact `app-debug`.
- Catatan: `android-actions/setup-android@v3` **tidak dipakai** karena gagal (`sdkmanager tools` sudah dihapus). Annotation KSP `ApplicationManager.getApplication() is null` muncul di log sebagai `##[error]` tetapi non-fatal; run tetap sukses.

## Catatan Lingkungan Lokal (Windows)

- Gradle lokal dijalankan via `%TEMP%\opencode\gradle-run.bat` (JDK Android Studio + `ANDROID_HOME` + Gradle 9.8.2). Wrapper repo memakai Gradle 9.3.1.
- `app/build` di-set sebagai junction ke `%TEMP%\opencode\rashvolt-build` untuk menghindari file lock OneDrive; `app/build` gitignored.
- `debug.keystore` dibuat lokal di root repo (gitignored); CI membuatnya sendiri.
- Setelah commit, cek `git log --oneline -1` dan status push karena output PowerShell sering memotong/mengubah exit code.

## Belum Dikerjakan / Tindak Lanjut

1. **Playtest manual** di perangkat/emulator memakai checklist di plan (menu, garasi, balapan karier, wipeout dekat polisi, unlock tema, Time Attack, musik).
2. **Cek migrasi Room v2→v3** pada perangkat yang sudah punya database lama. `fallbackToDestructiveMigration()` masih aktif; kalau migrasi gagal, data profil bisa terhapus.
3. **Review & merge PR #2** ke `main`.
4. **Catatan copy:** `TOTAL_RIDERS = 17` (15 rival + polisi + pemain); sebelumnya menu bertuliskan 16 — bisa disesuaikan bila perlu.
5. **Di luar cakupan / ditunda (P2):** backend multiplayer real-time, drift/gearbox/hill jumps/ragdoll wipeout, perbaikan perspektif horizon, leaderboard Time Attack.
6. Release build belum dikonfigurasi di CI (butuh `KEYSTORE_PATH`/`STORE_PASSWORD`/`KEY_PASSWORD` + `my-upload-key.jks`, dan `google-services.json` untuk Firebase).

## Referensi File Penting

- `app/src/main/java/com/example/game/RoadRashGameEngine.kt` — mesin utama (fisika, combat, AI, Time Attack, DNF/payout).
- `app/src/main/java/com/example/model/GameModels.kt` — `Biker`, `RaceMode`, `TrackTheme`, `RivalArchetype`, `RIVAL_TAUNTS`, payout.
- `app/src/main/java/com/example/engine/TrackGenerator.kt`, `RetroSoundEngine.kt` — track/traffic per tema, musik & SFX synth.
- `app/src/main/java/com/example/data/` — `GarageRepository.kt`, `AppDatabase.kt`, `Entities.kt`.
- `app/src/main/java/com/example/ui/` — `MainMenuScreen.kt`, `ActiveRaceScreen.kt`, `GarageScreen.kt`, `hud/ClassicDashboardConsole.kt`.
- `app/src/test/java/com/example/game/` — seluruh tes gameplay (harness: `EngineTestSupport.kt`).
