# Session Summary - RashVolt: Road Legacy

Dokumen ini untuk agen berikutnya. Tulis tanggal, branch, dan status verifikasi secukupnya agar mudah dilanjutkan.

- **Tanggal sesi:** 2026-12-22
- **Repo:** `rainkidz/rashvolt_road_legacy` (lokal: `rashvolt_road_legacy`)
- **Branch aktif:** `feat/2d-sprite-animations`
- **Commit terakhir:** `d312079` - Stop traffic for downed bikes instead of driving through
- **PR aktif:** [#1 feat(sprites): upgrade 2D sprite animations](https://github.com/rainkidz/rashvolt_road_legacy/pull/1) - OPEN, MERGEABLE, head `d312079`

## Status Saat Ini

- `:app:testDebugUnitTest` -> **157 tes lulus, 0 gagal**.
- `:app:assembleDebug` -> **BUILD SUCCESSFUL**.
- `:app:verifyRoborazziDebug` (RaceHudScreenshotTest) -> OK.
- `git diff --check` bersih; working tree bersih setelah commit terakhir.
- Branch sudah di-push ke `origin/feat/2d-sprite-animations`; CI Build Debug APK untuk setiap push hijau (lihat Riwayat CI).

## Pekerjaan Sesi Ini

### 1. Penutupan P2 (`63d452b`)

- Leaderboard Time Attack disimpan di Room v4 (`TimeAttackRecordStore`, `TimeAttackDao`) dan ditampilkan di dialog hasil.
- Drift mekanik + tes (`DriftTest`); audio ducking saat SFX penting; banner gagal simpan; workflow `release-apk.yml` untuk build release bertanda tangan.
- Hasil verifikasi saat itu: 147-148 tes lulus.

### 2. Tombol gas + nitro menyatu (`9a9d3a2`)

- Tombol NOS terpisah dihapus. Nitro dinyalakan/dimatikan dengan ketuk 2x cepat pada tombol gas yang sama; tap tunggal tetap gas biasa.
- Layout, tutorial, bantuan menu, dan `docs/ATURAN_LAYOUT_VISUAL.md` diperbarui; `RaceTouchControlsTest` menguji double-tap.

### 3. Rusa/pejalan kaki + mekanik terlindas (`e7693d0`)

- **Bayangan** oval untuk rusa dan pejalan kaki di `Retro3DCanvas.kt`; bayangan mengecil dan memudar saat korban terlempar.
- **Mobil menabrak rusa/pejalan kaki:** mobil berhenti permanen (`brakeStopTimer`/`hazardTimer` 999) dengan lampu hazard kiri-kanan berkedip; rusa rebahan mati; pejalan kaki terlempar lalu jatuh.
- **Motor rival kini berinteraksi:** menabrak rusa ikut `WIPEOUT`; menabrak pejalan kaki meloncat dan orangnya terlempar.
- **Dilindas:** motor aktif (pemain/rival) yang melindas rider `WIPEOUT` terbang, mendarat, lalu lanjut balapan; rider yang terlindas terpental lagi (`wipeoutFling*` di `Biker`, diintegrasikan di `updateWipeoutPhysics` dan dibaca `BikerSpriteRenderer`).
- Pass baru `resolveRunOverDowned()` setelah `resolveBikeToBikeCollisions()`.
- Tes: `CrossingObstacleTest` (10) dan `RunOverTest` (2).

### 4. Mobil berhenti untuk motor jatuh (`d312079`)

- **Akar masalah:** mobil lawan arah (lajur kanan) hanya mengawasi pemain aktif; biker `WIPEOUT`/`REMOUNTING` diabaikan sehingga mobil menembus motor/pengendara yang tergeletak.
- `blockingDownedBiker()` mendeteksi motor/pengendara jatuh di lajur mobil (memakai `wipeoutBikeSlideX` dan `wipeoutRiderOffsetX`), untuk kedua arah.
- Mobil mengerem bertahap, berhenti di garis aman (`trafficHalfLengthZ + 38f`), dan baru jalan lagi setelah rider selesai remount.
- Tes baru `DownedBikerTrafficTest` (2): mobil lawan arah vs pemain di lajur kanan, dan mobil searah vs rival jatuh.

## Keputusan Perilaku yang Disepakati

- Mobil vs pejalan kaki diperlakukan sama seperti rusa: korban terlempar/mati, mobil berhenti dengan hazard.
- "Lampu kuning dua-duanya" = lampu hazard kiri-kanan berkedip; mobil yang menabrak rusa/orang berhenti tetap (tidak jalan lagi).
- Motor pelindas hanya meloncat lalu lanjut balapan; tidak ikut jatuh.
- Mobil berhenti untuk motor jatuh bersifat sementara: berhenti selama jalur terhalang, jalan lagi setelah rider remount.

## Verifikasi yang Sudah Dijalankan

```powershell
# dari folder rashvolt_road_legacy
& "$env:TEMP\opencode\gradle-run.bat" :app:testDebugUnitTest :app:assembleDebug --console=plain --quiet --no-daemon --no-watch-fs
& "$env:TEMP\opencode\gradle-run.bat" :app:verifyRoborazziDebug --tests "com.example.ui.RaceHudScreenshotTest" --console=plain --quiet --no-daemon --no-watch-fs
git diff --check
```

Hasil: 157 tes lulus, `assembleDebug` sukses, golden HUD lolos, diff bersih.

## Riwayat CI (Build Debug APK)

- `51014775309` - Time Attack leaderboard/drift/audio/release CI - sukses.
- `51017318805` - gas/nitro double tap - sukses.
- `51024975175` - crossing shadows + rusa/orang/terlindas - sukses.
- `51084084630` - mobil berhenti untuk motor jatuh - sukses.

Workflow `build-debug-apk.yml` otomatis jalan pada push ke `main`/`feat/**`; tidak perlu trigger manual.

## Catatan Lingkungan Lokal (Windows)

- Gradle lokal: `%TEMP%\opencode\gradle-run.bat` (JDK Android Studio, `ANDROID_HOME` di `D:\Users\Tommy.Pradipta\AppData\Local\Android\Sdk`, Gradle 9.8.2).
- `app/build` adalah junction ke `%TEMP%\opencode\rashvolt-build` agar tidak terkunci OneDrive.
- **Jika Gradle menggantung lama:** hentikan proses `java` (daemon) lalu jalankan ulang dengan `--no-daemon --no-watch-fs`. Pada sesi ini build sempat menggantung 4+ jam karena daemon lama; setelah daemon dimatikan build normal (~1-2 menit). Cek juga `%GRADLE_USER_HOME%\daemon\9.8.2\` (di sini `D:\gradle-cache\.gradle`).
- Output PowerShell untuk git/gh sering bertanda "exit code 1" karena pesan stderr, padahal operasi berhasil. Cek `git log`, `git status`, atau output GitHub.
- Jangan commit `debug.keystore`, `.env`, `local.properties`, atau file scratch.

## Belum Dikerjakan / Tindak Lanjut

1. **Playtest manual** di perangkat/emulator: bayangan rusa/orang, tabrakan mobil vs rusa/orang, motor pelindas, mobil berhenti untuk motor jatuh, dan rasa lompatan/lemparan.
2. **Review & merge PR #1** ke `main` setelah CI hijau.
3. **Multiplayer real-time** tetap di luar scope.
4. **Perspektif horizon P2** sengaja tidak diubah karena tidak ada defect yang bisa direproduksi.
5. **Release build** butuh keystore release + password, serta `google-services.json` bila Firebase dipakai.

## File Penting

- `app/src/main/java/com/example/game/RoadRashGameEngine.kt` - mesin utama: `updateTraffic` (~1195), `blockingDownedBiker` (~1690), `updateCrossingObstacles` (~1745), `resolveRunOverDowned` (~2312), `triggerWipeout` (~2874), `updateWipeoutPhysics` (~3049).
- `app/src/main/java/com/example/model/GameModels.kt` - `Biker` (field `wipeoutFling*`), `CrossingObstacle` (field `fallProgress`/`fling*`), `TrafficVehicle`.
- `app/src/main/java/com/example/ui/Retro3DCanvas.kt` - render crossing + bayangan (~943-994).
- `app/src/main/java/com/example/ui/renderer/BikerSpriteRenderer.kt` - render wipeout rider + offset fling (~1615, ~1790-1900).
- `app/src/main/java/com/example/engine/TrackGenerator.kt` - lajur lalu lintas: searah `homeLaneX = -0.52`, lawan arah `+0.52`.
- `app/src/test/java/com/example/game/` - `CrossingObstacleTest.kt`, `RunOverTest.kt`, `DownedBikerTrafficTest.kt`, harness `EngineTestSupport.kt`.
- `.github/workflows/build-debug-apk.yml`, `.github/workflows/release-apk.yml` - CI build debug dan release.

## Riwayat Git Ringkas

- `63d452b` - P2: leaderboard Time Attack, drift, audio ducking, save banner, release CI.
- `9a9d3a2` - nitro menyatu ke tombol gas (double tap).
- `e7693d0` - bayangan crossing, aturan rusa/orang, mekanik terlindas.
- `d312079` - mobil berhenti untuk motor/pengendara jatuh.
