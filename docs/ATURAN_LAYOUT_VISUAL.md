# Aturan Layout & Visual — RashVolt Road Legacy

Dokumen ini adalah kontrak kerja untuk UI, HUD, layout race, dan rasa visual.
Tujuannya bukan "terlihat bagus", tetapi **terbaca dalam 0,3 detik sambil mengendarai** dan **enak dimainkan di tangan manusia**.
Semua angka di bawah adalah default; penyimpangan harus dicatat di PR/commit.

## 1. Prinsip

1. **Gameplay dulu.** Tidak ada UI yang menutup jalur balap, lawan, atau area jempol.
2. **Hierarki 3 lapis:** gameplay > data kritis > dekorasi. Kalau ragu, hapus dekorasinya.
3. **Satu data, satu tempat.** Tidak boleh ada timer/posisi/progress/KO yang muncul dua kali.
4. **Terbaca di kecepatan tinggi.** Kontras, ukuran, dan posisi lebih penting daripada detail.
5. **Status jangan hanya warna.** Selalu ada teks: `LOW`, `HURT`, `WRECKED`, `POLICE`.
6. **Konsisten, bukan seragam.** Tema boleh beda aksen, tapi grid, tipografi, dan bentuk panel tetap sama.
7. **Anti-AI-slop.** Tidak ada ungu-biru gradien default, glassmorphism berlebihan, glow acak, atau semua elemen di tengah.

## 2. Zona Layar Race

| Zona | Portrait | Landscape |
|---|---|---|
| Status bar atas | tema, progress, KO, posisi, timer | sama + HP & BIKE |
| Playfield | ≥ 80% tinggi layar | ≥ 70% tinggi layar (360dp + nav 24dp) |
| Horizon | 41% dari `viewHeight` | 44% dari `viewHeight` |
| Anchor pemain | `viewHeight - 14dp` | `viewHeight - 14dp` |
| Dashboard | 110dp + nav inset | 84dp + nav inset |
| Mirror | 64dp | 64dp |
| Margin aman | 8dp | 12dp |

Aturan turunan:

- `viewHeight = tinggi layar - dashboardReserve`. Dunia tidak boleh digambar di belakang dashboard.
- Dashboard tidak boleh memakan lebih dari 30% tinggi layar landscape.
- Countdown dan ticker combat berada **di bawah** status bar, tidak menutupinya.
- Ticker combat tampil maksimal 1,7 detik; maksimal dua popup bersamaan.
- Pause adalah satu-satunya tombol interaktif di status bar; target 48dp.

## 3. Kepemilikan Data HUD

| Data | Portrait | Landscape |
|---|---|---|
| Tema & progress | atas | atas |
| KO | atas | atas |
| Posisi (`P3/17`) | atas | atas |
| Timer (`MM:SS`) | atas | atas |
| HP pemain | strip bawah | status bar atas |
| Kondisi bike | strip bawah | status bar atas |
| Target rival | strip bawah | hanya popup/ticker, bukan bar permanen |
| Speed, RPM, NOS, odometer | cluster bawah | cluster bawah |
| Mirror | bawah | bawah |

Larangan:

- Timer tidak boleh muncul lagi di strip bawah.
- Rank tidak boleh diulang di panel pemain.
- HP tidak boleh muncul di dua orientasi sekaligus pada layar yang sama.
- Nama rival dipotong dengan ellipsis, jangan mengecilkan font di bawah 10sp.

## 4. Tipografi

- **Chakra Petch** untuk semua data dan label HUD.
- **Press Start 2P** hanya untuk logo, stamp, dan angka countdown.
- Ukuran minimum data: **10sp**; data kritis (posisi, timer, HP) **11–12sp**.
- Body/menu: 12–16sp; tombol 12–14sp.
- Angka memakai kolom tetap agar tidak bergetar saat nilai berubah.
- `maxLines = 1`, `softWrap = false`, `overflow = Clip/Ellipsis` untuk baris data.
- Kontras teks kritis minimal 4.5:1 terhadap panel.

## 5. Warna & Material

- Panel gelap netral: `DashFaceplate` alpha 72–94%.
- Aksen mengikuti tema:
  - Alpine: biru/ hijau dingin.
  - Pacific: cyan/ pasir.
  - Mojave: amber/ bata.
  - Tokyo: magenta/ cyan.
- Maksimal **tiga warna aksen** per layar.
- Aksen hanya untuk aksi, status kritis, atau fokus. Bukan untuk dekorasi.
- Border 1–1.5dp, chamfer konsisten; hindari sudut bulat besar di semua elemen.
- Bar health: hijau >45%, kuning 22–45%, merah <22%, **plus teks status**.

## 6. Menu & Layar Sekunder

- Landscape: **two-pane** — navigasi 40% kiri, detail/aksi 60% kanan.
- Portrait: satu kolom; CTA utama di jangkauan jempol bawah.
- Satu aksi utama per layar. Aksi sekunder boleh, tapi harus lebih tenang.
- Kartu track menampilkan poster, nama, tema, jarak, dan reward.
- Hasil balap: rank, waktu, KO, cash di atas; detail di bawah.
- Tidak boleh ada scroll bersarang untuk konten utama.

## 7. Motion & Feedback

- Sense of speed: shake, garis kecepatan, dan FOV kick harus halus dan singkat.
- Camera shake maksimal 120ms; jangan getar terus-menerus.
- Hit feedback: flash 80–150ms, popup 1,2–1,7 detik.
- Countdown: 3–2–1–GO dengan teks + warna, bukan warna saja.
- Sediakan opsi kurangi gerak; matikan shake/flash saat aktif.
- Tidak ada flash >3Hz.

## 8. Kontrol & Playability

- Saat race, kontrol **tidak terlihat**; wajah tombol hanya muncul di tutorial/editor.
- Layout: joystick kiri, GAS kanan, PUNCH/KICK di atas; NOS berbagi tombol GAS (double-tap).
- Target sentuh minimal 48dp; jarak antar tombol minimal 8dp.
- Tidak ada kontrol di bawah dashboard atau di area notch.
- Posisi disimpan sebagai fraksi per orientasi; clamp ke safe area.
- Editor kontrol dan tutorial wajib memakai reserve dashboard yang sama dengan race.
- Feedback tekan: highlight singkat + haptic/suara bila tersedia.

## 9. Kamera & Dunia

- Horizon dan anchor mengikuti tabel zona.
- Tinggi sprite pemain: ±48% `visibleRoadHeight` landscape, ±25% portrait, dengan clamp 60–104dp / 54–96dp.
- Hop hanya mengubah **lift visual**; fisika `airborneHeight` tidak diubah.
- Seluruh sprite (bike + rider) harus tetap di bawah horizon; shadow tetap di tanah memakai tinggi asli.
- Mirror tidak boleh menutupi playfield; aspect dijaga.
- Urutan render: backdrop → road → aktor jauh → aktor dekat → pemain → HUD.

## 10. Performa

- Target 60fps; tidak ada alokasi di draw loop.
- Animasi per-frame dibaca dari `State<Float>` di dalam Canvas, bukan recomposition.
- Teks status diperbarui berkala (throttled), bukan tiap frame.
- Sprite dan backdrop di-cache; jangan decode bitmap di draw.
- CRT/scanline opsional dan bisa dimatikan.

## 11. Checklist Kelulusan

Race screen:

- [ ] Di 360×800 landscape (nav 24dp), playfield ≥70%.
- [ ] Dashboard ≤84dp + nav; portrait ≤110dp + nav.
- [ ] Semua target sentuh ≥48dp dan tidak tertutup dashboard.
- [ ] Setiap data muncul tepat sekali sesuai tabel kepemilikan.
- [ ] Tidak ada teks data <10sp; Press Start 2P hanya countdown/brand.
- [ ] Status kritis punya teks, bukan hanya warna.
- [ ] Hop 250 km/jam: sprite utuh di bawah horizon; shadow tetap di tanah.
- [ ] Screenshot portrait & landscape: tidak ada teks terpotong/ tumpang tindih.
- [ ] Playtest 5 menit: tester bisa menyebut posisi, waktu, dan HP tanpa berhenti bermain.

Menu/sekunder:

- [ ] Satu CTA utama; alur tidak buntu.
- [ ] Two-pane di landscape; satu kolom di portrait.
- [ ] Kartu track terbaca tanpa harus membuka detail.
- [ ] Tidak ada teks <10sp pada data.

## 12. Protokol Playtest Manusia

Minimal tiga sesi singkat, bukan sekali main:

1. **First-time:** bisa mulai race tanpa dijelaskan? Berapa detik sampai input pertama?
2. **Race 10 menit:** apakah sempat membaca HUD? Apakah salah tekan? Apakah hop terasa wajar?
3. **Retry:** setelah wipeout, apakah langsung paham cara lanjut?

Catat: waktu baca HUD, mis-tap, jumlah pause tak sengaja, dan komentar feel.
Referensi boleh dipakai untuk prinsip, **bukan menyalin aset**.

## 13. Referensi Rasa (bukan aset)

- **Road Rash (1994/2017):** bobot combat, dashboard, grit.
- **OutRun 2:** kejelasan horizon dan langit.
- **Burnout 3:** feedback tabrakan dan takedown.
- **Hang-On:** keterbacaan lean.
- **Mobile racer modern:** jangkauan jempol dan 60fps.

Ambil polanya, jangan asetnya.
