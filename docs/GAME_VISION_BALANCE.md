# Game Vision & Balance Contract — RashVolt Road Legacy

Dokumen ini melengkapi [`AGENTS.md`](../AGENTS.md) dan [`docs/ATURAN_LAYOUT_VISUAL.md`](ATURAN_LAYOUT_VISUAL.md).
Tujuannya menjaga visi *Road Rash* klasik, angka durability/combat, serta daftar animasi wajib tetap konsisten lintas sesi dan model AI.

---

## 1. Identitas Inti & Game Feel
- **Fantasi pemain:** balapan jalan raya arcade berkecepatan tinggi, adu bodi bahu-ke-bahu yang brutal, dan ancaman traffic/polisi yang progresif seperti *Road Rash* (1991 / II / 3 / 1994 3DO/PC).
- **Baca cepat 0,3 detik:** siluet motor/mobil/polisi harus terbaca jelas dari jauh hingga dekat tanpa glitch slicing atau flicker skala.
- **Anti-frustrasi:** pemain harus bisa bertahan dari beberapa kecelakaan dan pertempuran jarak dekat; DNF `BIKE WRECKED` seharusnya jarang terjadi kecuali pemain menabrak berulang kali secara ceroboh.

---

## 2. Invariant Durability Motor & Combat Balance
Semua perubahan di `RoadRashGameEngine.kt` dan `GarageRepository.kt` wajib menjaga kontrak berikut:

- **Daya tahan starter (`RAT 250`, `baseArmor = 70f`, `115.5 HP`):** tahan **~7–10 kali tabrakan** sebelum `BIKE WRECKED`.
- **Daya tahan motor upgrade / kelas atas (`~200 HP` + armor multiplier):** tahan **~12–18 kali tabrakan**.
- **Angka damage `bikeHealth` per kejadian (sebelum `playerDamageTakenMult`):**
  | Insiden | Damage `bikeHealth` | Catatan |
  |---|---:|---|
  | Adu banteng mobil (`isOncoming`) | `18f` | `applyWipeoutBikeDamage = false` |
  | Tabrak / ditabrak keras mobil searah | `14f` | `applyWipeoutBikeDamage = false` |
  | Tabrak objek pinggir jalan (pohon/batu/tiang) | `12f` | `applyWipeoutBikeDamage = false` |
  | Tabrak rusa | `10f` | `applyWipeoutBikeDamage = false` |
  | Wipeout murni (tanpa impact objek/mobil) | `7f` (ringan) / `11f` (berat) | `applyWipeoutBikeDamage = true` |
  | Serempetan ringan / bump / pejalan kaki | `1.5f–3.5f` | Tidak langsung wipeout |
  | Pukulan / senjata melee | `0f` | Hanya mengurangi stamina rider |
  | Tendangan keras melee | `5%–6%` dari hit damage | Dampak ringan ke rangka |
- **Aturan tanpa double-damage:** setiap collision handler yang sudah memotong `bikeHealth` secara eksplisit **WAJIB** memanggil `triggerWipeout(..., applyWipeoutBikeDamage = false)`.
- **Kerusakan motor bersifat kumulatif:** saat player remount dari wipeout, `bikeHealth` **TIDAK BOLEH** di-auto-heal/di-floor (mis. `0.50f`). Hanya stamina rider yang pulih (`62%`).
- **Jeda dramatis DNF:** sebelum mengunci `dnfReason = "BIKE WRECKED"`, tunggu sampai animasi jatuh terakhir settle (`wipeoutTimer <= 1.65f`).

---

## 3. Kontrak Visual & Animasi Wajib
- **State berkendara player (90% waktu layar):**
  - `LEAN` (6×4), `TURN_SLOW` (3×1), `WHEELIE` (4×1), `TUCK` (4×1), `BRAKE` (4×1), `JUMP` (4×1).
  - Indikator kerusakan motor bertahap (zero-alloc): asap abu-abu saat `bikeHealth < 50%`, asap hitam pekat + percikan overheat `< 3Hz` saat `< 25%`.
- **State combat & wreck:**
  - `PUNCH` (4×1), `KICK` (4×1), `WEAPON_CHAIN` (4×1), `WEAPON_CROWBAR` (4×1), `WEAPON_BATON` (4×1), `HIT` (3×1).
  - Multi-frame `bikeWreckPlayer` (4×1, tanpa rider) untuk fase tipping → airborne tumble → slide → rest.
  - 4 variasi jatuh crash-specific (`ENDO`, `HIGHSIDE`, `HEAD_ON`, `LOWSIDE`) untuk **player**, **rival**, dan **polisi**.
- **Aturan livery garage:** setiap `SpriteSheetStrip` milik player (`player*`, `*Player`, `riderVictorySheet`) **WAJIB** didaftarkan di `applyPlayerBikeLivery(...)` dalam `SpriteAssetCache.kt` agar berubah warna konsisten untuk 4 motor garage (`RAT 250`, `KAMIKAZE 500`, `DIABLO 750`, `CORSAIR 1000`).
- **Integritas sprite sheet & metrik:**
  - Semua 16 near-tier traffic car sheets wajib `6×4` (bukan `6×3`).
  - Dimensi gambar habis dibagi `(cols, rows)`, **0 row-seam hits** (`alpha > 20` di garis potong antar baris).
  - Setiap `loadStrip(...)` wajib memiliki entri `PrebakedSheetMetrics` dengan panjang `bottomMargins == cols`.
  - Tidak ada alokasi objek di draw loop; lompatan (`JUMP`) di-clamp di bawah horizon; shadow tetap di tanah.

---

## 4. Checklist Playtest & Verifikasi
- **Gate otomatis sebelum commit/push:**
  - `python3 scripts/audit_game_assets.py` (audit semua sprite sheet, seam, prebaked metrics, livery wiring, dan invariant durability)
  - `git diff --check`
  - `./gradlew :app:processDebugResources :app:compileDebugKotlin :app:compileDebugJavaWithJavac :app:compileDebugUnitTestKotlin --no-daemon --no-configuration-cache`
- **Tinydroid (Android 11 / API 30):** cocok untuk mengaudit ~90% visual inti (HUD, skala sprite, grounding ban, animasi wheelie/tuck/brake/jump, weapon swings, traffic cars dekat, bike wreck, police tumbles, asap kerusakan).
- **HP asli Android 13+ (API 33):** wajib untuk verifikasi akhir shader AGSL `RuntimeShader` (`ScreenPostProcess.kt`: radial motion blur, chromatic aberration, horizon DoF, emissive bloom, ACES color grading).
