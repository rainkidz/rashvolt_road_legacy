# Session Summary - RashVolt: Road Legacy

Dokumen ini untuk agen berikutnya. Tulis tanggal, branch, dan status verifikasi secukupnya agar mudah dilanjutkan.

- **Tanggal sesi:** 2026-12-20 s/d 2026-12-21
- **Repo:** `rainkidz/rashvolt_road_legacy` (lokal: `rashvolt_road_legacy`)
- **Branch aktif:** `feat/2d-sprite-animations`
- **Commit terakhir:** `daefd68` - merge `fix/p0-gameplay` ke `feat/2d-sprite-animations`
- **Base kedua branch:** `main` @ `89b4f3e`
- **PR aktif:** [#1 feat(sprites): upgrade 2D sprite animations](https://github.com/rainkidz/rashvolt_road_legacy/pull/1) - OPEN, MERGEABLE, head `daefd68`
- **PR #2 (`fix/p0-gameplay`):** sudah ditutup karena seluruh isinya masuk lewat merge ke `feat/2d-sprite-animations`.

## Status Saat Ini

- Upgrade sprite 2D (feat) dan seluruh perbaikan P0/P1 (fix) sudah **digabung dalam satu branch**.
- `:app:testDebugUnitTest` -> **62 tes lulus, 0 gagal**.
- `:app:assembleDebug` -> **BUILD SUCCESSFUL**; APK di `app/build/outputs/apk/debug/app-debug.apk` (~68 MB).
- Semua konflik merge sudah diselesaikan; tidak ada marker konflik tersisa di `app/src`.
- Working tree bersih dan branch sudah di-push ke `origin/feat/2d-sprite-animations`.
- CI `.github/workflows/build-debug-apk.yml` trigger pada `push` ke `feat/**` dan `pull_request` ke `main`; `.github/workflows/android-debug.yml` juga trigger pada PR ke `main`.

## Isi Merge (P0/P1 yang Dipertahankan)

### P0 - bug & aturan main
- Multiplayer online palsu dihapus total (`OnlineMultiplayerManager`, `MultiplayerLobbyScreen`, `MultiplayerModels`, referensi websocket/network state).
- Cooldown serangan pemain 0,44 dtk; `REMOUNTING` memblokir gas/setir/nitro.
- Stat motor (`baseTopSpeed`, `baseAccel`, `baseArmor`, `baseHandling`, `baseGrip`) dipakai fisika lewat helper `GarageRepository`.
- Lalu lintas searah didaur ulang setelah terlewati.
- DNF jika motor hancur atau waktu habis; hadiah hanya 4 besar; biaya bengkel $300; kas minus -> bangkrut (upgrade di-reset, nama/unlock/tema dipertahankan).
- AI scaling dari top speed pemain + rubber-band + nitro burst.
- `TOTAL_RIDERS = 17` (15 rival + polisi + pemain), jarak trek konsisten, top speed HUD dari max `topSpeedReached`/`peakSpeedReached`.

### P1 - kedalaman gameplay
- **Time Attack:** 45 dtk awal, 2 checkpoint masing-masing +35 dtk, tanpa rival, DNF "TIME UP", tidak mencatat karier.
- **Handling:** nitro hanya aktif di >=85% top speed efektif (latch sampai <75%); genangan air mengurangi grip setir (`puddleGrip = 0.55f`) di atas fisika puddle feat (wobble, spray, slip-out).
- **Combat:** senjata rival bisa direbut saat `pendingAttackStrikeDelay > 0`; backhand 70% damage; hit memberi `staggerTimer` 0,25 dtk.
- **Rival:** 3 arketipe deterministik (`AGGRESSIVE`, `DEFENSIVE`, `BULLY`) + taunt cooldown 8 dtk.
- **Polisi:** denda $250 sekali per wipeout dalam radius 600; polisi tidak menyerang pemain `WIPEOUT`/`REMOUNTING`.
- **Audio:** musik synth looping per tema (Alpine 128, Pacific 136, Desert 144, Tokyo 152 BPM), berhenti saat keluar balapan.
- **Tema & progresi:** layout kurva/elevasi dan lalu lintas beda per tema; Room v2->v3 (`MIGRATION_2_3`, `unlockedThemeOrdinal`); unlock tema hanya jika finis 4 besar non-DNF; kartu trek terkunci di menu.
- **Cleanup:** edit nama rider di Garasi (trim, maks 16 karakter, tolak kosong); `RoadSegment.scenery`/`sceneryX` dan `SoundEvent.CHEER` dihapus.

## Keputusan Resolusi Konflik Penting

- **`RoadRashGameEngine.kt`**: memakai tuning feat (`equippedBike`, `playerTopSpeed`, `playerBaseHandling`, dst.) tetapi perilaku fix dipertahankan: gating nitro, puddle grip, remount 0,95 dtk + denda polisi, combat stagger/steal/backhand, AI pacing/arketipe.
- **`GarageRepository.kt`**: hanya satu roster. Top-level `val bikeRoster: List<BikeModel> = GarageRepository.BIKE_ROSTER`; `GarageRepository.BIKE_ROSTER` adalah sumber data tunggal (termasuk `baseHandling`/`baseGrip`).
- **`GameModels.kt`**: `CrossingObstacle`/`CrossingObstacleType` (feat) dan `WRECK_REPAIR_COST`/`RacePayout`/`computePayout` (fix) hidup berdampingan.
- **`TrackGenerator.kt`**: memakai `rawCurveAt`/`rawElevationAt` feat dengan scaling per tema (`themeScale = 1f + theme.ordinal * 0.09f`) agar `ThemeIdentityTest` tetap membedakan layout; scenery field feat yang dihapus tidak dikembalikan.
- **`GarageScreen.kt`**: memakai `AlertDialog` edit nama dari feat; duplikat overlay dari fix dihapus; `items(bikeRoster)` dengan `isUnlocked` dari `unlockedBikes`.
- **`MainActivity.kt`**: state `selectedMode` dari fix, `isSoundMuted` via `collectAsState()`; semua referensi multiplayer dihapus.
- **Test:** `BikeStatsTest` dihitung dari helper `GarageRepository` (bukan angka hardcoded lama); `ExampleRobolectricTest` mengharapkan `"RashVolt: Road Legacy"` sesuai nama app feat.

## Verifikasi yang Sudah Dijalankan

```powershell
# dari root repo
& "$env:TEMP\opencode\gradle-run.bat" :app:testDebugUnitTest --console=plain
& "$env:TEMP\opencode\gradle-run.bat" :app:assembleDebug --console=plain
```

Hasil: 62 tes lulus, `BUILD SUCCESSFUL`, APK debug terbentuk.

Suite test: `AiPacingTest`, `BikeStatsTest`, `CombatCooldownTest`, `CombatDepthTest`, `EngineSmokeTest`, `HandlingTest`, `MusicSynthTest`, `PoliceFineTest`, `ProfileNameTest`, `RaceOutcomeTest`, `RemountTest`, `RivalArchetypeTest`, `ThemeIdentityTest`, `ThemeProgressTest`, `TimeAttackTest`, `TopSpeedTest`, `TrafficRecycleTest`, plus `ExampleUnitTest`, `ExampleRobolectricTest`, `GreetingScreenshotTest`.

## Catatan Lingkungan Lokal (Windows)

- Gradle lokal: `%TEMP%\opencode\gradle-run.bat` (JDK Android Studio, `ANDROID_HOME` di `D:\Users\Tommy.Pradipta\AppData\Local\Android\Sdk`, Gradle 9.8.2). Wrapper repo memakai Gradle 9.3.1.
- `app/build` adalah junction ke `%TEMP%\opencode\rashvolt-build` agar tidak terkunci OneDrive.
- Jika Gradle melaporkan task `UP-TO-DATE` padahal direktori build kosong / gagal menghapus file: jalankan `gradle-run.bat --stop` lalu build ulang. Ini pernah terjadi dan bukan masalah kode.
- `debug.keystore` dibuat lokal (gitignored); CI membuatnya sendiri.
- Output PowerShell untuk git/gh sering ditandai "exit code 1" karena pesan stderr, padahal operasi berhasil. Cek `git log`, `git status`, atau output GitHub.

## Belum Dikerjakan / Tindak Lanjut

1. **Playtest manual** di perangkat/emulator: menu, garasi, balapan karier, wipeout dekat polisi, unlock tema, Time Attack, musik, dan remount.
2. **Cek migrasi Room v2->v3** di perangkat dengan database lama. `fallbackToDestructiveMigration()` masih aktif; jika migrasi gagal, data profil bisa terhapus.
3. **Review & merge PR #1** ke `main` setelah CI hijau.
4. **Catatan copy:** `TOTAL_RIDERS = 17` (15 rival + polisi + pemain); sesuaikan teks menu jika perlu.
5. **Ditunda (P2):** backend multiplayer real-time, drift/gearbox/hill jump/ragdoll wipeout, perbaikan perspektif horizon, leaderboard Time Attack.
6. **Release build** belum dikonfigurasi di CI (butuh keystore release + password, serta `google-services.json` bila Firebase dipakai).

## File Penting

- `app/src/main/java/com/example/game/RoadRashGameEngine.kt` - mesin utama (fisika, AI, combat, Time Attack, DNF/payout).
- `app/src/main/java/com/example/model/GameModels.kt` - model biker, mode balapan, tema, arketipe, payout.
- `app/src/main/java/com/example/engine/TrackGenerator.kt` - trek/lalu lintas per tema.
- `app/src/main/java/com/example/engine/RetroSoundEngine.kt` - musik dan SFX synth.
- `app/src/main/java/com/example/data/GarageRepository.kt` - roster motor, helper stat efektif, progres.
- `app/src/main/java/com/example/data/AppDatabase.kt`, `Entities.kt` - Room v3 dan migrasi.
- `app/src/main/java/com/example/ui/` - `MainMenuScreen.kt`, `ActiveRaceScreen.kt`, `GarageScreen.kt`, `RaceResultsDialog.kt`, `hud/ClassicDashboardConsole.kt`.
- `app/src/test/java/com/example/game/` - test gameplay; harness di `EngineTestSupport.kt`.
- `.github/workflows/build-debug-apk.yml`, `.github/workflows/android-debug.yml` - CI build debug APK.

## Riwayat Git Ringkas

- `89b4f3e` - base `main` sebelum kedua branch.
- `1fbe91f` - puncak `feat/2d-sprite-animations` sebelum merge (sprite upgrade).
- `14ed6d3` - puncak `fix/p0-gameplay` (P0/P1 + `summary_session.md`).
- `daefd68` - merge commit di `feat/2d-sprite-animations`, sudah di-push.
