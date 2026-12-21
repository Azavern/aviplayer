# UI.md — Spesifikasi Visual AVP (Android Video Player)

> Spesifikasi visual dan tampilan **khusus AVP**. Tidak memuat arsitektur, stack, atau langkah pengerjaan. Sumber, berurutan: PRD.md (§7, §9) → AVP_blueprint.md (§5 dan nilai konfigurasi §8) → referensi tambahan **Neumorphism.md** dan **Motion.md** (keduanya versi web, diadaptasi ke Android; lihat §0). Bila sumber bertentangan, yang urutannya lebih tinggi diikuti dan pertentangannya dicatat di §11.
> Tanda **⚠PT-xx** menunjuk Pertanyaan Terbuka di §11 (celah atau pertentangan; tidak ditebak).

## Daftar Isi

0. Cara Membaca & Pembacaan yang Diambil
1. Identitas Visual AVP
2. Token Visual (warna, kontras, bentuk, jarak, bayangan, tipografi, ikon, gerak)
3. Beranda: Kerangka, Navigasi & Pencarian
4. Tab Video
5. Tab Folder & Daftar Video dalam Folder
6. Tab Daftar Putar & Detail Playlist
7. Layar Player
8. Layar Kustomisasi (7 Halaman)
9. Tabel Nilai Konkret Proyek
10. Keadaan Visual per Layar
11. Catatan & Pertanyaan Terbuka

---

## 0. Cara Membaca & Pembacaan yang Diambil

Dua dokumen tambahan (Neumorphism.md dan Motion.md) ditulis untuk web (CSS, Tailwind, Alpine, hover, scroll). Pembacaan yang diambil untuk AVP:

1. **Yang dipakai**: palet warna, sistem bayangan, skala radius, jarak, tipografi, panduan ikon, token durasi dan easing, serta pola gerak yang punya padanan di layar sentuh. Satuan `px` pada referensi dibaca sebagai **dp** (teks sebagai **sp**).
2. **Yang tidak dipakai**: kode CSS/Tailwind/Alpine, hover, scroll reveal, stagger, transisi halaman penuh, tooltip hover, scroll progress, sticky header, dan tabel data bergaya web. Alasan per butir ada di §2.9.
3. **Struktur dan perilaku** tetap milik PRD/blueprint: Material Design 3, dark-first, empat mode tema, AMOLED `#000000`, 3 tab, slot system, dan nilai konkret blueprint.
4. **Lapisan "Soft UI" (Neumorphism)** diterapkan sebagai karakter permukaan pada tema **Terang dan Gelap** untuk layar Beranda, Daftar Putar, dan Kustomisasi — pasangan bayangan per tema mengikuti Neumorphism.md versi Android (§2–§3 dokumen itu). **AMOLED** memakai varian datar (tanpa bayangan ganda; pemisahan oleh garis tipis & tonal). **Layar Player tidak memakai** Soft UI: kontrolnya overlay transparan di atas video (PRD).
5. **Keputusan besar yang sudah diambil (3 November 2026):** aksen bawaan = lavender Primary referensi (PT-25, opsi a) dan nilai netral + bayangan tema Gelap diisi dari Neumorphism.md versi Android (PT-26), dan font dibundel Manrope + Inter (PT-27). Ketiga keputusan visual besar di daftar ini sudah tuntas.

---

## 1. Identitas Visual AVP

| Aspek | Ketetapan |
|---|---|
| Fondasi | Material Design 3; sudut membulat, elevasi halus, peran warna; **dark-first** (gelap dirancang lebih dulu) |
| Karakter permukaan | Soft UI pada tema Terang & Gelap (§0 butir 4); varian datar pada AMOLED |
| Mode tema bawaan | **Sistem** (mengikuti terang/gelap perangkat) |
| Mode tersedia | Sistem · Terang · Gelap · AMOLED |
| Warna aksen bawaan | **Lavender `#6655F5`** di Terang dan **biru `#7FB4F5`** di Gelap dan AMOLED |
| Dynamic color | Bawaan **mati**. Toggle "Gunakan Dynamic Color" hanya muncul pada **Android 12 ke atas**; di Android 10–11 toggle tidak ditampilkan |
| AMOLED | Seperti tema Gelap, kecuali **latar (`background`) dan permukaan (`surface`) = `#000000`** |
| Warna judul player bawaan | Putih `#FFFFFF` |
| Pemakaian aksen | Ikon folder, ikon tab terpilih, progres dan thumb seek bar, tombol aktif, FAB, elemen primer lainnya |
| Huruf | **Dibundel di dalam aplikasi**: Manrope (judul layar, label navigasi, tombol) dan Inter (isi, metadata, judul player, semua bacaan angka). Lihat PT-27 |
| Ikon | Material Icons keluarga **Rounded** |
| Gaya umum | Minimalis tapi informatif; tidak ada elemen dekoratif yang mengganggu keterbacaan |
| Gerak | Fade (kontrol), crossfade (pergantian konten), animasi ukuran (elemen memuai/menyusut), ripple pada semua yang dapat diketuk |
| Bahasa label | Bahasa Indonesia untuk semua label buatan aplikasi; nama file/metadata mengikuti aslinya |

Perilaku dasar: tema diterapkan instan di seluruh layar; semua warna berasal dari peran warna tema (tidak ada warna keras di komponen).

---

## 2. Token Visual

### 2.1 Warna: tema Terang (palet Soft UI)

| Token | Hex | Pemakaian di AVP |
|---|---|---|
| Background | `#E9EBF8` | Latar layar |
| Background Soft | `#EFF0FA` | Area sekunder (pengelompokan di Kustomisasi) |
| Surface | `#EAECF8` | Kartu (folder, playlist), panel, dialog, kontainer bar navigasi |
| Surface Light | `#F4F5FC` | Area terangkat |
| Surface Dark | `#DDE1F1` | Area inset: bar pencarian, input HEX, trek slider, trek switch mati |
| Surface Pressed | `#E4E7F6` | Keadaan ditekan pada permukaan (padanan *hover* referensi) |
| Text Primary | `#171A36` | Judul dan teks utama |
| Text Secondary | `#515A8C` | Deskripsi, metadata (nama folder pada chip, jumlah video, ukuran file), placeholder |
| Text Muted | `#858CAD` | **Tidak dipakai untuk teks informatif** (kontras 2,79:1; lihat §2.3) |
| Text Disabled | `#AEB3CA` | Teks nonaktif saja, dengan penanda tambahan (ikon/redup) |
| Border Subtle | `#DCE0F0` | Pemisah elemen |
| Divider | `#D7DBED` | Garis pemisah |
| Info (Blue) / latar | `#438BFA` / `#DCEBFF` | Informasi (ikon/isian) |
| Sukses (Green) / latar | `#25B993` / `#D9F5EC` | Sukses (ikon/isian) |
| Peringatan (Orange) / latar | `#F5A443` / `#FFF0DA` | Peringatan (ikon/isian) |
| Error (Red) / latar | `#E76B82` / `#FCE4E9` | Error (ikon/isian) |

Warna semantik dipakai sebagai **isian atau ikon yang selalu disertai label teks** dalam Text Primary/Secondary. Tidak dipakai sebagai warna teks pada latar terang (kontrasnya 1,7–2,8:1; §2.3).

**Aksen bawaan Terang** adalah lavender `#6655F5`. Pilihan aksen editor Tema tercantum di bawah ini.

Enam preset pada editor Tema adalah `#6655F5`, `#7FB4F5`, `#009688`, `#4CAF50`, `#FFB74D`, dan `#E91E63`. Palet kustom menggunakan tiga warna pilihan untuk aksen, latar, dan permukaan. Warna teks dan tingkat permukaan diturunkan dari palet agar kontrol terbaca.

### 2.2 Warna: tema Gelap dan AMOLED

| Elemen | Gelap | AMOLED |
|---|---|---|
| `background` | `#1D1C24` | `#000000` |
| `surface` | `#262531` | `#000000` |
| Tingkat permukaan lain | Surface Light `#302F40` (terangkat), Surface Dark `#14131B` (inset), Surface Pressed `#2D2C39` | Elevasi tonal sangat halus + garis tipis (`outlineVariant` `#1E1E28`, 1dp) agar kartu terbaca |
| Teks | Text Primary `#F1F2FA` / Text Secondary `#B4B9D4` (`onSurface` / `onSurfaceVariant`) | sama |
| Border / Divider | Border Subtle `#3A394A` / Divider `#343341` | `#1E1E28` |
| Aksen | Bawaan `#7FB4F5` atau pilihan pengguna | Bawaan `#7FB4F5` atau pilihan pengguna |

Tema Gelap memakai bayangan ganda versi gelap (§2.6b). Khusus AMOLED tidak ada bayangan ganda: pemisahan kartu dilakukan dengan garis tipis dan tonal, bukan bayangan (varian datar, Neumorphism Android §3.4).

### 2.3 Kontras terang: hasil hitungan (WCAG 2.x)

| Pasangan | Rasio | Hasil | Akibat di AVP |
|---|---|---|---|
| Text Primary di Background | 14,31:1 | Lulus | Judul dan teks utama |
| Text Secondary `#515A8C` di Background | 5,55:1 | Lulus 4,5:1 | Metadata dan placeholder |
| Secondary alt `#737B9F` di Background | 3,50:1 | Gagal teks biasa | Tidak dipakai |
| Placeholder alt `#9299B6` di Background | 2,37:1 | Gagal | Tidak dipakai |
| Text Muted `#858CAD` di Background | 2,79:1 | Gagal | Tidak untuk teks informatif |
| Text Disabled `#AEB3CA` di Background | 1,75:1 | Dikecualikan (nonaktif) | Wajib disertai penanda lain |
| Primary `#6655F5` di Background | 4,23:1 | Lulus 3:1 (ikon/indikator), gagal 4,5:1 | Bukan untuk teks kecil |
| Putih di Primary `#6655F5` | 5,02:1 | Lulus | Teks tombol |
| Putih di awal gradien `#8172FF` | 3,63:1 | Gagal teks biasa | Teks kecil di atas ujung terang gradien tidak aman |
| Putih di akhir gradien `#5946EF` | 5,92:1 | Lulus | — |
| Biru Material `#2196F3` (aksen lama, bukan bawaan lagi) di Background | 2,63:1 | **Gagal 3:1** | Alasan aksen bawaan diganti (PT-25) |
| Putih di `#2196F3` | 3,12:1 | Lulus hanya teks besar/ikon | Teks tombol kecil di atas biru lama gagal (PT-25) |
| `#2196F3` di `#000000` | 6,72:1 | Lulus | AMOLED aman |
| Surface vs Background | 1,008:1 | Sengaja (pemisahan oleh bayangan) | Bukan penanda interaksi (§2.6) |

Aturan turunannya: teks informatif memakai Text Primary/Secondary; kontrol interaktif punya penanda selain bayangan (label, ikon, isian aksen) dengan kontras ≥ 3:1; keadaan terpilih memakai isian aksen plus ikon terisi.

### 2.4 Bentuk (radius)

| Token | Nilai | Pemakaian di AVP |
|---|---|---|
| XS | 6dp | Lencana durasi (usulan) |
| Thumbnail | **8dp** | Thumbnail video 16:9 (blueprint; di luar skala referensi, ⚠PT-29) |
| SM | 10dp | Chip folder |
| MD | 14dp | Tombol, input, bar pencarian (14–16), segmented button |
| LG | 20dp | Kartu folder, kartu playlist, FAB (usulan) |
| XL | 24dp | Dialog, panel besar |
| 2XL | 30dp | Tidak dipakai |
| Full | 9999dp | Trek dan knob switch, swatches warna |

Radius bersarang: radius dalam = radius luar − padding.

### 2.5 Jarak

Basis kelipatan 4dp: 4 · 8 · 12 · 16 · 20 · 24 · 32 · 40 · 48 · 64.

| Pemakaian | Nilai |
|---|---|
| Margin layar | 16dp |
| Jarak antar item grid folder | **8dp** (blueprint) |
| Padding kartu folder (grid ±160dp lebar) | 16dp |
| Padding kartu playlist | 20dp |
| Jarak antar kartu playlist | 16dp |
| Jarak antar item daftar video | 12dp |
| Dalam komponen | 8–16dp |
| Antar bagian di Kustomisasi | 32dp |

### 2.6 Bayangan (Soft UI, tema Terang)

Format: `offset x, y / blur`: bayangan gelap di (+x, +y) dan sorotan putih di (−x, −y).

| Token | Gelap | Sorotan | Pemakaian |
|---|---|---|---|
| XS | 3/3/6 `#D2D6E7` | −3/−3/6 `#FFFFFF` | Elemen kecil |
| SM | 5/5/10 `#D1D5E7` | −5/−5/10 `#FFFFFF` | Tombol, kartu folder (grid rapat), kontainer bar bawah |
| MD | 8/8/16 `#CDD2E5` | −8/−8/16 `#FFFFFF` | Kartu playlist |
| LG | 12/12/24 `#CBD0E3` | −12/−12/24 `#FFFFFF` | Dialog, panel besar |
| Inset | inset 4/4/8 `#D1D5E7` | inset −4/−4/8 `#FFFFFF` | Bar pencarian, input HEX, trek slider, trek switch, kontrol terpilih |
| Ditekan | inset 3/3/6 `#D1D5E7` | inset −3/−3/6 `#FFFFFF` | Tombol saat ditekan |

Aturan:
- Kartu dalam grid folder memakai **SM**, bukan MD, karena jarak 8dp antar item tidak cukup untuk bayangan MD (⚠PT-31).
- Daftar video **datar** (tanpa bayangan): konten padat berulang; referensi sendiri menyarankan tabel/daftar data tidak diberi efek neumorphism berlebihan (⚠PT-31).
- Bayangan bukan satu-satunya penanda interaksi atau keadaan terpilih (§2.3).

### 2.6b Bayangan (Soft UI, tema Gelap)

Format sama dengan §2.6: bayangan gelap di (+x, +y), sorotan di (−x, −y) — di tema Gelap sorotan bukan putih, melainkan biru-abu terang (pasangan bayangan gelap dari Neumorphism.md versi Android §3).

| Token | Gelap | Sorotan | Pemakaian |
|---|---|---|---|
| XS | 3/3/6 `#101222` | −3/−3/6 `#2A2E4C` | Elemen kecil |
| SM | 5/5/10 `#101222` | −5/−5/10 `#2A2E4C` | Tombol, kartu folder (grid rapat), kontainer bar bawah |
| MD | 8/8/16 `#0E1020` | −8/−8/16 `#2C3050` | Kartu playlist |
| LG | 12/12/24 `#0E1020` | −12/−12/24 `#2C3050` | Dialog, panel besar |
| Inset | inset 4/4/8 `#101222` | inset −4/−4/8 `#2A2E4C` | Bar pencarian, input HEX, trek slider, trek switch, kontrol terpilih |
| Ditekan | inset 3/3/6 `#101222` | inset −3/−3/6 `#2A2E4C` | Tombol saat ditekan |

Aturan pemakaian sama dengan §2.6 (daftar video tetap datar; bayangan bukan satu-satunya penanda interaksi atau keadaan terpilih). AMOLED: tanpa bayangan sama sekali — lihat §2.2.

### 2.7 Tipografi

Manrope untuk judul, navigasi, tombol; Inter untuk isi dan metadata. Bobot 750 pada referensi dipakai hanya bila font variabel mendukungnya; selain itu 700 atau 800.

**Pembundelan (PT-27, diputuskan 3 November 2026):** kedua font **dibundel di dalam aplikasi** sebagai font variabel (lisensi OFL) — aplikasi offline-only, jadi tidak ada unduhan font saat runtime. Alternatif yang ditimbang dan **tidak dipilih**: font sistem (kehilangan karakter Soft UI) dan Montserrat (huruf paling lebar, paling lemah di ukuran kecil, karakternya font branding — kalah dari Manrope untuk judul dan dari Inter untuk teks).

**Dua penajaman pemakaian:** (1) judul di dalam player memakai Inter, bukan Manrope — ia adalah nama file di atas video pada ukuran 10–22 sp dan sering berjalan (marquee), jadi keterbacaan didahulukan (lihat §7.6). (2) **Semua bacaan angka memakai Inter dengan angka tabular** (`fontFeatureSettings = "tnum"`): teks durasi posisi/total, label kecepatan (mis. `1.25×`), persentase indikator gestur, selisih seek (`+00:30`), dan angka pada lencana — lebar digit yang tetap mencegah teks bergoyang saat nilainya berubah tiap detik. Aturan angka ini mengalahkan penugasan font per elemen khusus untuk bagian angkanya.

| Skala | Font | Ukuran | Bobot | Tinggi baris | Pemakaian di AVP (usulan, ⚠PT-35) |
|---|---|---|---|---|---|
| Display | Manrope | 40sp | 800 | 1,15 | Tidak dipakai |
| H1 | Manrope | 32sp | 800 | 1,2 | Tidak dipakai |
| H2 | Manrope | 26sp | 750 | 1,25 | Tidak dipakai |
| H3 | Manrope | 21sp | 700 | 1,3 | Judul layar (Kustomisasi, Detail playlist) |
| H4 | Manrope | 18sp | 700 | 1,35 | Nama playlist, nama folder, judul keadaan kosong |
| Body Large | Inter | 16sp | 400 | 1,6 | Nama video di daftar |
| Body | Inter | 14sp | 400 | 1,6 | Teks isi, label kontrol |
| Body Small | Inter | 13sp | 400 | 1,5 | Metadata (ukuran file, jumlah video) |
| Caption | Inter | 12sp | 400 | 1,4 | Lencana durasi, label kecil |
| Button | Manrope | 14sp | 700 | 1,2 | Label tombol, label navigasi bawah |
| Statistic | Manrope | 28sp | 800 | 1,2 | Tidak dipakai |

Judul di player mengikuti **TitleConfig** (§7.6), bukan tabel ini. Teks panjang: ellipsis di akhir; marquee hanya pada judul player.

### 2.8 Ikon

Keluarga **Rounded** (blueprint). Ukuran: kecil **16dp** (chip, lencana), standar **20dp** (item menu), besar **24dp** (bar navigasi, kontrol player, FAB). Semua kontrol interaktif punya area sentuh 48×48dp. Warna ikon: aksen atau Text Secondary; jangan mencampur gaya ikon dalam satu layar (⚠PT-28).

### 2.9 Gerak

**Durasi**

| Token | Durasi | Pemakaian di AVP |
|---|---|---|
| Instant | 100ms | Umpan balik tekan |
| Fast | 150ms | Keluar menu, thumb seek membesar, label orientasi masuk/keluar |
| Normal | 200ms | Fade kontrol player, switch, animasi ukuran kecil, menu masuk, perpindahan tab |
| Moderate | 300ms | Dialog, perubahan layar kecil |
| Relaxed | 450ms | Tidak dipakai |

**Easing**: Standard `cubic-bezier(0.2, 0.8, 0.2, 1)` (umum), Enter `cubic-bezier(0, 0, 0.2, 1)`, Exit `cubic-bezier(0.4, 0, 1, 1)`, Linear (spinner, pemuat).

**Pola per komponen**

| Komponen | Gerak | Durasi |
|---|---|---|
| Tekan tombol/kartu (Terang) | Ripple + skala 0,97 + bayangan menjadi inset | 100–150ms |
| Overlay kontrol player | Fade masuk/keluar | 200ms (usulan, ⚠PT-36) |
| Pergantian tab | Crossfade konten | 200ms (usulan, ⚠PT-36) |
| Menu ⋮ | Fade + geser −8dp + skala 0,95→1; keluar kebalikannya | 200ms masuk / 150ms keluar |
| Dialog | Scrim fade 200ms; panel fade + skala 0,95→1 + geser 12dp→0, 250ms; keluar 150ms | 250ms |
| Switch | Knob geser + warna trek berubah bersamaan | 150–200ms |
| Thumb seek bar | Membesar saat diseret (animasi skala) | 150ms |
| Elemen memuai/menyusut | Animasi ukuran | 200ms |
| Shimmer | Gradien bergeser tanpa henti sampai data siap | 1500ms, ease-in-out |
| Spinner (player memuat) | Berputar | 700ms, linear |

**Tidak diadopsi dari Motion.md** (⚠PT-33): hover (tidak ada di layar sentuh), scroll reveal dan stagger (tidak ada di PRD/blueprint), transisi halaman penuh, tooltip, accordion, scroll progress, sticky header, Alpine/IntersectionObserver.

**Pengurangan animasi**: bila pengguna memilih mengurangi/menghapus animasi di sistem, transisi di atas menjadi perubahan instan atau fade minimal; shimmer menjadi blok statis; teks berjalan (marquee) pada judul player berhenti dan memakai ellipsis (⚠PT-37). Animasi tidak boleh menghalangi interaksi.

---

## 3. Beranda: Kerangka, Navigasi & Pencarian

### 3.1 Kerangka layar (portrait)

```
┌──────────────────────────────────┐
│ [Bilah atas: pencarian + ⚙ menu] │  ← ⚠PT-21
│                                  │
│   Konten tab aktif               │
│   (Video / Folder / Daftar Putar)│
│                          [FAB]  │
│         (Mini-player)            │  ← Bila ada video terakhir
│     (Video  [ikon]  [ikon])      │  ← Hanya tab aktif berlabel
└──────────────────────────────────┘
```

Beranda tampil **portrait** (⚠PT-22). Latar layar = Background.

### 3.2 Navigation bar bawah (3 tab)

| Tab | Label | Ikon terpilih | Ikon tidak terpilih |
|---|---|---|---|
| Video | "Video" | `VideoLibrary` terisi | `VideoLibrary` outline |
| Folder | "Folder" | `Folder` terisi | `Folder` outline |
| Daftar Putar | "Daftar Putar" (⚠PT-01) | `PlaylistPlay` terisi (auto-mirrored) | `PlaylistPlay` outline (auto-mirrored) |

- Navbar berbentuk pill melayang dengan jarak dari tepi layar dan area gestur sistem. Permukaan sedikit tembus pandang dengan garis tepi tipis menjaga kontras di atas daftar. Permukaan ini menjadi pengganti blur latar agar tampilan konsisten pada rentang Android yang didukung.
- Hanya tab aktif menampilkan label. Indikator lembut bergerak bersama perubahan lebar tab aktif, dan semua tab memiliki nama untuk pembaca layar.
- Ketuk tab atau geser horizontal untuk berpindah halaman. Posisi gulir Video, Folder, dan Daftar Putar disimpan terpisah. Geser antarhalaman dinonaktifkan saat mencari dengan keyboard terbuka, di dalam folder, atau dalam mode pilih.
- Mini-player tampil sebagai permukaan terpisah dengan celah di atas navbar. Keduanya turun setelah konten bergulir vertikal dan naik lagi setelah gulir berhenti. Tombol kembali ke atas ikut turun sampai margin bawah, lalu kembali ke atas bilah. Ketiganya menyingkir saat keyboard tampil. Item terakhir punya ruang agar tetap dapat ditekan.
- Saat memilih video, satu bilah melayang menggantikan navbar dan mini-player. Lima ikon memiliki nama aksesibilitas: Putar, Tambah ke Playlist, Ganti Nama, Informasi File, dan Hapus. Hapus memakai warna destruktif. Ganti Nama aktif hanya saat tepat satu video dipilih.

### 3.3 Bilah pencarian
- Komponen pencarian M3 (*docked*/*search bar*), tinggi 48dp, radius 14–16dp, **inset** (Surface Dark + bayangan inset); placeholder Text Secondary; ikon pencarian 24dp.
- Muncul di atas konten saat diaktifkan dan menyaring daftar berdasarkan **nama file** seiring pengetikan.
- Hasil kosong memakai keadaan kosong pencarian (§10.1).

### 3.4 Umpan balik operasi pustaka

- Toast teks singkat mengikuti tampilan dan aksesibilitas sistem Android. Sukses tulis menampilkan **Berhasil**. Kegagalan menampilkan **Gagal** dan menyertakan alasan pendek bila diketahui.
- Berlaku untuk ganti nama dan hapus video, hapus massal, buat/ganti nama/hapus playlist, tambah atau keluarkan video, simpan urutan, serta Putar dari mode pilih yang otomatis menyimpan playlist.
- Hapus massal menunggu hasil izin sistem jika diperlukan. Jika hanya sebagian file terhapus atau data terkait gagal diperbarui, toast menampilkan **Gagal** dengan alasan sesuai hasil.
- Jika ganti nama membuang simbol yang tidak valid, toast menjelaskan perubahan tersebut, termasuk ketika nama bersih sama dengan nama sebelumnya. Nama yang kosong sesudah disaring gagal dan file tetap utuh.
- Membuka layar, mencari, membuka informasi, memilih item, atau membatalkan dialog sebelum operasi tulis tidak memunculkan toast hasil.

---

## 4. Tab Video (Daftar Video)

Daftar vertikal; satu item per baris; item **datar** (tanpa bayangan), jarak antar item 12dp.

### 4.1 Anatomi item video

```
┌─────────────────────────────────────────────┐
│ ┌───────────────┐  Nama file video maks      │
│ │  thumbnail    │  dua baris, ellipsis…   ⋮  │
│ │  16:9, r=8dp  │  [📁 NamaFolder]           │
│ │        [12:34]│                  215,94 MB │
│ └───────────────┘                            │
└─────────────────────────────────────────────┘
```

| Elemen | Spesifikasi |
|---|---|
| Thumbnail | Rasio **16:9**, radius **8dp**, placeholder **shimmer** saat memuat |
| Lencana durasi | Pojok **kanan bawah** thumbnail; latar gelap semi-transparan (±60–80% opak), teks putih Caption 12sp, radius XS 6dp (⚠PT-08, ⚠PT-09) |
| Nama file | Body Large 16sp, maks **2 baris**, ellipsis di akhir, Text Primary |
| Chip folder | Di bawah nama; ikon folder 16dp + nama folder; gaya chip *tonal*; teks Text Secondary 13sp; radius SM 10dp |
| Ukuran file | Kanan bawah item; Body Small 13sp, Text Secondary; format lokal Indonesia, mis. "215,94 MB", "1,2 GB" (⚠PT-03) |
| Menu `⋮` | Di kanan item; ikon 24dp; area sentuh 48×48dp |
| Interaksi | Ketuk item untuk memutar, tekan lama untuk memilih, atau ketuk `⋮` untuk membuka menu |

### 4.2 Menu `⋮` per item
Menu menempel pada tombol titik tiga dan menyorot baris video selama terbuka. Menu dapat muncul di atas atau di bawah tombol sesuai ruang di antara header dan bilah bawah. Isinya bisa digulir saat ruang terbatas.

**Putar** tampil sebagai aksi utama. Di bawahnya ada **Pilih**, **Tambah ke Playlist**, **Ganti Nama**, dan **Informasi File**. **Hapus** terpisah sebagai aksi destruktif dan membuka konfirmasi yang menyebut nama file. Semua aksi memakai ikon dan label.

**Informasi File** tampil sebagai dialog tengah. Label berada di kolom kiri dan nilai di kanan. Nama file dan lokasi tampil utuh dengan pembungkusan baris. Isi tabel dapat digulir dalam tinggi terbatas, sementara tombol **Tutup** tetap di luar guliran. Resolusi, lokasi, dan tanggal yang tidak tersedia ditandai di tabel.

Urutan **Waktu** di pustaka memakai tanggal file **Diubah** dari MediaStore. Jika nilainya tidak tersedia, gunakan **Ditambahkan**. Tanggal seri diurutkan menurut nama lalu lokasi file agar stabil. Dialog informasi file menampilkan kedua tanggal secara terpisah; tanggal yang kosong ditampilkan sebagai tidak tersedia.

### 4.3 Placeholder shimmer
Beberapa baris shimmer yang meniru item (thumbnail 16:9 + dua baris teks). Warna shimmer Terang: `#E0E3F2` → `#F2F3FA` → `#E0E3F2`, radius 12dp, 1500ms; padanan tonal pada Gelap/AMOLED.

---

## 5. Tab Folder & Daftar Video dalam Folder

### 5.1 Daftar folder
Daftar bergulir dalam 1, 2, 3, atau 4 kolom dengan jarak antarkartu 8dp. Ikon Tampilan folder di header membuka pilihan dan menandai mode aktif. Aplikasi menyimpan pilihan. Reset mengembalikan bawaan **4 kolom**.

Setiap kartu menampilkan ikon folder berwarna aksen, nama dengan elipsis, dan jumlah video. Pada mode 1 kolom, ikon berada di samping nama satu baris dan jumlah; ukuran kotak ikon mengikuti 20% lebar sel dengan batas 48–96dp. Pada mode 2, 3 dan 4 kolom, ikon memenuhi lebar konten di atas teks terpusat dengan nama hingga dua baris. Inset horizontal mengikuti 4% lebar sel dengan batas 4–12dp per sisi. Gambar folder Material mengisi 20/24 lebar kotak ikonnya. Ukuran ikon tidak mengubah pilihan tersimpan atau bawaan 4 kolom.

Ketuk kartu untuk membuka folder. Tekan lama untuk melihat nama lengkap, jumlah video, dan lokasi dalam dialog. Lokasi hanya tampil ketika informasi diminta. Folder bernama sama tetap memakai path masing-masing sebagai kunci daftar.

### 5.2 Daftar video dalam folder
Memakai anatomi item §4, dibatasi pada folder yang dipilih. Navbar disembunyikan. Geser ke kanan untuk menggeser dan memudarkan halaman detail sambil menampakkan grid di belakangnya. Tarikan yang pendek atau batal mengembalikan detail. Kontrol tutup pada nama folder dan tombol Kembali juga membuka kembali grid. Saat memilih video, Kembali lebih dulu keluar dari mode pilih.

---

## 6. Tab Daftar Putar & Detail Playlist

### 6.1 Kartu playlist
Daftar vertikal kartu: Surface, radius LG 20dp, bayangan MD, padding 20dp, jarak antar kartu 16dp.

```
┌────────────────────────────────────────┐
│ ┌──┐┌──┐┌──┐   Nama Playlist (tebal)    │
│ │t1││t2││t3│   12 video · 1j 23m         │
│ └──┘└──┘└──┘                             │
└────────────────────────────────────────┘
```

- Kolase maksimal **4 thumbnail pertama** dalam satu bidang 120dp dengan rasio 16:9: 1 gambar penuh; 2 gambar atas–bawah; 3 gambar dengan satu di kiri setinggi bidang dan dua bertumpuk di kanan; 4 gambar dalam grid 2×2. Sudut luar 8dp, jarak dalam 2dp, tiap gambar memakai crop. Playlist tanpa thumbnail tetap memakai placeholder.
- Nama playlist H4 18sp tebal; "jumlah video · total durasi" di bawahnya (Body Small, Text Secondary).
- **FAB `+`** pojok kanan bawah: isian aksen, radius LG, bayangan SM, ikon 24dp, area ≥ 48dp.
- Kosong: keadaan kosong dengan ilustrasi (§10.1).

### 6.2 Detail playlist
- Detail dibuka di tab Daftar Putar. Navbar disembunyikan dan geser horizontal antar-tab dinonaktifkan.
- Geser ke kanan untuk menggeser dan memudarkan detail sambil menampakkan daftar playlist. Tarikan pendek atau batal mengembalikan detail. Tombol kembali di header dan tombol Kembali sistem juga kembali ke daftar playlist.
- Playlist kosong menampilkan aksi utama **Tambah Video** di tengah. Jika berisi, header menampilkan nama, jumlah video, dan ikon Putar Semua serta Tambah Video dengan label aksesibilitas. Daftar entri bisa diputar, diurutkan lewat tekan lama dan seret, atau dikeluarkan dari playlist.

### 6.2a Durasi playlist biasa (2.11.0; dialog 2.13.0)
- Buat dan **Edit Playlist** memakai komponen dialog nama/durasi yang sama dari FAB, detail, Tambah ke Playlist satu video, dan Tambah ke Playlist pilihan. Label **Nama playlist** berada di atas field dengan placeholder **Ketik nama playlist**. Berikutnya label **Durasi playlist** dan field pemilih; dropdown di bawahnya memuat **Selamanya**, **1 / 3 / 7 / 30 hari**, serta **Tanggal dan jam custom** berikon kalender. Pilihan aktif mempunyai centang dan latar tonal tema. Batal serta tombol utama Buat/Simpan berada di kanan bawah; nama kosong, nama Today, dan operasi simpan menonaktifkan tombol utama. Garis field yang fokus memakai aksen tema.
- Preset memakai hari kalender lokal dari saat menyimpan; jam mengikuti resolusi zona sistem saat loncatan DST. Custom membuka popup tambahan di atas dialog utama, dengan dropdown **Tanggal, Bulan, Tahun, Jam, Menit**. Pada ruang kecil/font besar, field tersusun vertikal dan popup dapat digulir; daftar tahun memakai lazy list. Hari mengikuti panjang bulan/tahun kabisat. Waktu lokal wajib valid dan di masa depan; gap DST ditolak, overlap memakai offset pertama. Batal tidak mengganti pilihan sebelumnya. Sesudah Tetapkan, pratinjau **Berakhir [hari, tanggal, jam] (waktu lokal)** hanya tampil saat dipilih. Revisi terbaru Veo menghapus penjelasan dan cadangan ruang kosong; tinggi mengikuti konten aktual.
- Selamanya berarti timestamp kosong; playlist lama dan Playlist NN otomatis tetap permanen. Edit mempertahankan timestamp tepatnya sampai pilihan diubah; pilih hari/custom untuk memperpanjang atau Selamanya untuk membatalkannya. Daftar dan detail tetap menampilkan **Permanen** atau **Kedaluwarsa [tanggal, jam, zona]**. Input dipertahankan saat konfigurasi berubah dan kegagalan; selama simpan, input/aksi tutup dikunci untuk mencegah pengiriman ganda.
- Saat aplikasi terlihat, satu timer mengikuti kedaluwarsa terdekat. Periksa ulang ketika foreground, tab/daftar/detail playlist dibuka serta jam/zona berubah. Ketika aplikasi tertutup, penghapusan menunggu aplikasi aktif lagi. Playlist kedaluwarsa dan entri relasinya dihapus; file video, posisi putar, antrean dan sesi yang sedang berjalan tidak disentuh. Detail/pemilih menutup ketika playlist induk hilang.

### 6.2b Today (2.12.0)
- Today adalah playlist harian dengan nama terkunci dan penanda internal. Nama dicadangkan tanpa membedakan kapital pada buat/edit; playlist lama yang bertabrakan tetap disimpan dengan ID dan entri sama, memakai nama tersedia `Today (2)` dan seterusnya. Today tidak menjadi tujuan Tambah ke Playlist, tidak dapat disusun ulang, dan tidak memakai durasi playlist biasa.
- Isi hanya video dengan **DATE_ADDED valid** sejak 00.00 hari lokal sampai awal hari berikutnya, urutan lama ke baru dengan identitas MediaStore sebagai pemutus seri. Timestamp kosong/0 tidak disertakan; **tidak memakai DATE_MODIFIED atau DATE_TAKEN sebagai pengganti**. Penjelasan ini tersedia lewat Info Today. Sorting pustaka tetap memakai aturan sebelumnya.
- Dibuat otomatis setelah video pertama ditemukan, bertambah saat perubahan pustaka, foreground atau refresh, dan hilang saat hari berganti. Pergantian zona/jam menjadwalkan ulang pemeriksaan. Menghapus Today menyimpan snapshot identitas yang sudah diketahui dan waktu penghapusan; rename/refresh saja tidak menghidupkannya kembali. Video baru sesudah penghapusan dapat memunculkannya lagi. Kontrol Today hanya berada di detail playlist Today; tidak ada kontrol Today pada daftar playlist, termasuk keadaan kosong.
- **Keluarkan video selesai otomatis** aktif secara bawaan dan tersimpan. Posisi aktual di dekat akhir (sisa maksimal 3 detik) atau akhir pemutaran menandai selesai; klip maksimal 3 detik harus mencapai akhir aktual agar baru dibuka tidak dianggap selesai; video aktif baru dikeluarkan saat selesai atau berpindah/meninggalkan sesi. Pratinjau drag tidak dihitung; seek yang telah diterapkan dihitung. A–B aktif tidak dianggap akhir video. Pengeluaran hanya dari Today, tidak mengubah snapshot antrean atau file asli. Pengeluaran manual menjadi pengecualian hari ini.
- **Pulihkan playlist** mengembalikan semua video hari ini serta membersihkan pengecualian hari itu, tanpa membuat salinan permanen. Riwayat resume lama tidak dipakai untuk mengeluarkan video yang dipulihkan. Pada loop/replay, tontonan berikutnya dapat mengeluarkannya lagi setelah selesai; pause/resume atau prepare ulang di posisi akhir lama tidak memulai siklus palsu.
- **Simpan Playlist** membuka pilihan **Isi tersisa**, **Semua video hari ini**, atau **Pilih sendiri dari hari ini**. Pilihan sendiri menampilkan checkbox dan nomor urutan memilih. Salinan permanen bernama tanggal Indonesia, misalnya `Senin 14 Desember 2026`, dengan suffix `(2)`, `(3)` jika perlu. Isi kosong tidak dapat disimpan; perubahan hari atau video hilang menolak simpan dan mempertahankan dialog. Selama menulis, aksi dikunci; pembatalan sebelum menulis tidak membuat salinan.
- Di bawah header Today terdapat **Today · Opsi** dan chevron di kiri, serta tombol **Info** berikon di kanan. Opsi memuat Pulihkan playlist, Simpan playlist dan centang Keluarkan video selesai otomatis. Kontrol ini hanya dirender pada detail Today, baik berisi maupun kosong setelah video dikeluarkan. Daftar playlist kosong maupun berisi playlist biasa tidak merender Opsi/Info Today. Info membuka **Tentang Today** berisi tiga paragraf tentang tanggal penambahan valid, pengecualian tanggal kosong dan file asli tetap tersimpan, dengan tombol Tutup. Warna mengikuti tema aktif. Baris video tetap thumbnail, judul, durasi dan X; aksi Putar Semua Today memakai isian utama. Detail kosong menjelaskan pemulihan/simpan semua. Perilaku baseline sampai 2.12.0 diterima Veo di Redmi; tampilan kandidat 2.13.0 memerlukan tes tersendiri.

### 6.3 Pemilih video untuk playlist
- Layar khusus menampilkan nama playlist dan tab Video dan Folder. Aksi **Tambah ke Playlist** dan **Hapus dari playlist** berada di bar melayang. Mini-player dan navbar utama disembunyikan selama memilih.
- Pencarian, urutan video, jumlah terpilih, dan pilih/lepas semua tersedia di luar bar aksi. Pilihan bertahan saat mengganti tab, mencari, dan keluar-masuk folder. Ketuk folder untuk membukanya atau tekan lama untuk memilih seluruh isinya. Angka terpilih menunjukkan pilihan sebagian atau penuh.
- Badge pada baris video menunjukkan jumlah kemunculan di playlist. Pilih semua hanya berlaku pada hasil yang terlihat. Tambahan masuk ke akhir playlist menurut urutan memilih. Saat memilih massal dari daftar folder, urutannya mengikuti urutan folder pada layar dan urutan video aktif di dalam setiap folder.
- Tambah tetap bisa dipakai untuk video yang sudah ada. Abaikan duplikat melepas duplikat dari pilihan sehingga sisanya dapat ditambahkan lewat aksi berikutnya. Bila semuanya duplikat, pemilih tetap terbuka dengan pilihan kosong.
- Hapus aktif hanya bila semua pilihan ada di playlist. Untuk entri berulang, Hapus satu mengeluarkan kemunculan pertama dalam urutan playlist dari setiap video terpilih. Hapus semua mengeluarkan semua kemunculannya. File video tetap tersimpan.
- Batal kembali ke detail playlist. Tambah atau hapus yang berhasil kembali ke detail setelah transaksi selesai. Kegagalan menampilkan hasil dan mempertahankan pilihan.

---

## 7. Layar Player

Layar ini **tidak memakai Soft UI**: kontrol adalah overlay transparan di atas video (PRD), sehingga tidak ada bayangan ganda atau kartu.

### 7.1 Prinsip tampilan
- Immersive: bilah sistem tersembunyi; layar tetap menyala.
- Orientasi **tidak dikunci landscape**; tampil benar di portrait dan landscape (mode: Otomatis / Landscape / Portrait).
- Latar area video hitam. Kontrol berupa overlay transparan yang muncul/hilang dengan **fade** (200ms, ⚠PT-36).
- Ikon kontrol putih dengan kontras terjaga di atas video (⚠PT-08 untuk scrim).

### 7.2 Diagram layout overlay (posisi bawaan)

**Landscape**

```
┌──────────────────────────────────────────────────────────────┐
│ [←] [🔒]  Judul video…                [⟳] [1.0x] [▭rasio] [⋮]│  ← Bar atas (⚠PT-04, ⚠PT-05)
│                                                              │
│                 Area video (memenuhi layar)                  │
│                                                              │
│ ══════════════●══════════════════════   01:23 / 23:51        │  ← Seek bar + waktu
│                  [⏮]   [▶/⏸]   [⏭]                    [📷]  │  ← Kontrol bawah
└──────────────────────────────────────────────────────────────┘
```

**Portrait (letterbox)**

```
┌──────────────────────────┐
│ [←][🔒] Judul… [⟳][1.0x][▭][⋮]│  ← Bar atas
│                          │
│ ┌──────────────────────┐ │
│ │ video, rasio asli    │ │  ← lebar penuh, pita hitam atas/bawah
│ └──────────────────────┘ │
│                          │
│ ═════●════════ 01:23/23:51│
│    [⏮] [▶/⏸] [⏭]    [📷]│
└──────────────────────────┘
```

Aturan layout: tombol di tepi atas dan bawah layar agar terjangkau di kedua orientasi; di portrait kontrol berada di tepi layar (di atas pita hitam), bukan menempel pada video; di landscape video memenuhi layar. Posisi vertikal video di portrait: ⚠PT-16.

### 7.3 Posisi bawaan tombol (slot system)

Mengikuti PRD (FR-CST-02) dan nilai bawaan model konfigurasi:

| Slot | Isi bawaan |
|---|---|
| Kiri atas | **LOCK** (kunci) |
| Kanan atas (kiri→kanan) | **ORIENTATION** (rotasi), **SPEED** (kecepatan), **SCREEN_RATIO** (rasio) |
| Tengah (kiri→kanan) | **PREVIOUS**, **PLAY_PAUSE**, **NEXT** |
| Kiri bawah | kosong |
| Kanan bawah | **CAPTURE** |
| Slot kosong | **EMPTY** (placeholder) |

### 7.4 Tampilan tiap tombol

| Slot | Tampilan |
|---|---|
| PLAY_PAUSE | Ikon Play saat jeda; ikon Pause saat berjalan |
| PREVIOUS / NEXT | Ikon SkipPrevious / SkipNext |
| LOCK | Ikon Lock bila terkunci; LockOpen bila tidak |
| CAPTURE | Ikon CameraAlt |
| SPEED | Tombol teks "`1.0x`" (kecepatan aktif); ketuk membuka pemilih kecepatan (⚠PT-06) |
| SCREEN_RATIO | Ikon AspectRatio; mengganti fit ↔ fill |
| **ORIENTATION** | Ikon sesuai mode + **label mode kecil**: `ScreenRotation` (Otomatis), `StayCurrentLandscape` (Landscape), `StayCurrentPortrait` (Portrait) |

**Tombol rotasi (ORIENTATION)** di kanan atas, di samping kecepatan dan rasio:
- Ikon + label selalu menunjukkan **mode aktif**.
- Setiap ketukan berpindah mode dengan siklus **Otomatis → Landscape → Portrait → Otomatis**; setiap pergantian menampilkan **label sesaat** di layar: "Otomatis" / "Landscape" / "Portrait" (⚠PT-17).
- Petunjuk kecil opsional saat rotasi perangkat terkunci pada mode Otomatis: "Rotasi HP terkunci — ketuk tombol rotasi" (opsional di blueprint; ⚠PT-17).
- Logika matriks orientasi ada di Blueprint-Workflow.md (§A7).

### 7.4a Panel titik tiga
Menu **Pengaturan pemutaran** mengikuti mockup Veo 2.9.0: slider Volume dan Kecerahan dengan persen di kanan, lalu Mode pemutaran dengan nama mode aktif dan empat ikon berurutan Ulang Semua, Ulang Satu Video, Acak Semua, Sekali Putar/Lalu Tutup. Mode aktif memakai isian aksen, garis tepi, serta status pilihan untuk pembaca layar. Setelahnya: Lanjutkan sebagai audio dan toggle otomatisnya, PiP dan toggle otomatisnya, Trek Audio, Subtitle, Ulangi A–B. Aksi memakai ikon, pintu submenu memakai chevron. Seluruh warna mengikuti tema aktif. Portrait satu kolom; landscape dua kolom (slider/mode di kiri, aksi di kanan) dengan chevron tepi untuk collapse/expand kanan. Keadaan kanan disimpan; saat collapse, kiri memakai ruang yang tersedia. Portrait tetap menampilkan semua aksi tanpa menghapus pilihan landscape. Panel dapat digulir pada ruang pendek/font besar; stack, Back, ketukan luar, dan LOCK tetap memakai host popup yang sama.

Baris **Trek Audio** membuka dialog terpisah. Dialog menampilkan trek aktif, bahasa, codec, kanal, dan alasan trek yang tidak bisa dipilih. Video tanpa audio dan video dengan satu trek punya keterangan masing-masing. Cakupan **File ini**, **Folder ini**, atau **Global** menentukan tempat pilihan disimpan. Secara otomatis, player mencoba preferensi video, folder asal, bahasa global, lalu trek bawaan file. Auto melewati lapisan yang lebih umum. Untuk trek tanpa kode bahasa, pilihan hanya bisa disimpan ke File ini. Layar Kustomisasi → **Trek Audio** mengatur toggle, cakupan bawaan, bahasa global, serta penghapusan preferensi folder atau video. Dialog tidak dapat dibuka saat LOCK aktif.

Panel titik tiga, Trek Audio, dan Subtitle berbagi satu lapisan modal. Saat Trek Audio terbuka, panel digantikan sampai pengguna kembali. Back atau satu ketukan luar kembali satu tingkat. Dua ketukan luar menutup semua popup dan mempertahankan visibilitas kontrol serta status putar. Tiga ketukan luar menutup popup, menunggu animasi selesai, menyembunyikan kontrol, lalu melanjutkan item yang sama jika masih dijeda. Ketukan dipisahkan oleh jendela sekitar timeout double-tap sistem. Drag, multi-touch, dan sentuhan selama transisi tertahan di lapisan modal. Auto-hide dijeda saat lapisan modal aktif, dan meninggalkan player membuang stack serta aksi tertunda.

Baris **Subtitle** membuka popup daftar file SRT/VTT UTF-8 per video. Pilih file dari daftar, pilih Nonaktif, atau tambahkan dokumen lewat pemilih Android. File valid tetap tersimpan saat beralih ke file lain atau memilih Nonaktif. File yang sudah hilang tetap ada dengan keterangan Tidak tersedia. File baru yang gagal dibuka tidak ditambahkan dan tidak mengganti pilihan aktif. Tanpa pilihan tersimpan, pemutar mengikuti subtitle bawaan video.

Popup Subtitle juga mengelola beberapa folder terotorisasi lewat pemilih folder Android dengan akses baca persisten. Pemindaian hanya membaca isi langsung saat video berganti atau popup dibuka. Nama dasar persis diprioritaskan, diikuti suffix setelah titik, garis bawah, atau tanda hubung. Satu-satunya kandidat yang bernama persis diaktifkan otomatis jika video belum punya pilihan. Kandidat lain tersedia di daftar tanpa membuka popup otomatis. Pilihan per video termasuk Nonaktif tetap menang. Menghapus izin folder membuang kandidat deteksi dari folder tersebut, sementara riwayat tersimpan tetap tampil sebagai Tidak tersedia. File yang sama lewat jalur manual dan folder tampil sekali.

Subtitle SRT/VTT memakai teks putih dengan latar transparan dalam area aman di antara kontrol atas dan bawah. Ukuran teks mengikuti skala font sistem. Pengaturan **Outline subtitle** berlaku untuk semua video dan disimpan. **Ikuti file** (bawaan) dan **Selalu aktif** menambahkan outline hitam pada SRT/VTT. **Nonaktif** menghilangkan outline aplikasi.

Panel titik tiga menyediakan tombol **Gambar dalam gambar (PiP)** dan toggle **PiP otomatis saat Home** yang mati secara bawaan. Otomatis hanya berlaku saat video sedang bermain; tombol eksplisit juga tersedia saat pause. PiP menampilkan video dan subtitle, dengan play/pause serta kembali penuh dari kontrol sistem. Popup dibuang sebelum masuk dan tidak dipulihkan. LOCK tetap berlaku saat kembali ke layar penuh. Penutupan PiP menyimpan resume dan melepas sesi; layar mati juga menghentikan pemutaran. PiP memakai sesi player retained yang sama, tanpa membuat pemutar kedua.

Panel **Ulangi A–B** mengatur A dan B dari posisi video, mengaktifkan atau mematikan loop, dan menghapus rentang sesi. B harus sesudah A. A saja belum mengulang. Seekbar memberi penanda pada kedua titik. Seek manual keluar rentang mematikan loop, sementara Next/Prev membuang rentang item lama. Loop A–B mendahului mode putar antrean.

Panel titik tiga menyediakan **Lanjutkan sebagai audio** serta toggle **Audio latar otomatis**, bawaan mati. Otomatis hanya menahan sesi yang berniat bermain; tombol eksplisit juga bisa dipakai saat pause. Layar mati mengikuti toggle audio otomatis. Membuka pemilih subtitle tidak memulai sesi latar otomatis. Audio latar memakai sesi yang sama, dengan permukaan dan renderer video dilepas. Notifikasi menyediakan kembali ke player, play/pause, Stop, serta prev/next bila tidak terkunci. Saat LOCK aktif, seek dan prev/next juga diblokir pada pengendali sesi. Membuka mini-player atau notifikasi menyambung ke antrean dan posisi sesi aktif. Stop atau membuang aplikasi dari recent mengakhiri sesi.

Bila PiP otomatis dan audio latar otomatis aktif, Home memprioritaskan PiP. Layanan audio disiapkan saat meninggalkan player untuk memungkinkan audio mengambil alih bila PiP tidak dipakai atau ditutup saat video masih bermain. Perilaku handoff MIUI perlu dibuktikan di Redmi.

### 7.5 Seek bar kustom
- **Bukan** slider M3 bawaan; dibuat kustom agar warna dapat diatur penuh. Datar (tanpa bayangan) karena berada di atas video.
- *Track* latar: warna sekunder redup. *Track* progres: **warna aksen** tema. *Thumb* dapat diseret.
- Saat diseret, thumb **membesar** (animasi skala, 150ms).
- Penanda waktu `posisi / total`. Format `mm:ss` bila < 1 jam, `HH:mm:ss` bila ≥ 1 jam (mis. "01:23:45 / 23:51:00").
- Saat gestur seek horizontal aktif, bar menampilkan **posisi pratinjau**, bukan posisi sebenarnya.

### 7.6 Judul video (mengikuti TitleConfig)

| Properti | Rentang | Bawaan |
|---|---|---|
| Ukuran font | **10–22 sp** | 14 sp |
| Jumlah baris | **1 atau 2** | 1 |
| Tebal | ya/tidak | tidak |
| Marquee (teks berjalan) | ya/tidak | **ya** |
| Warna | bebas (swatches + HEX) | putih `#FFFFFF` |

Teks terlalu panjang: ellipsis di akhir; dengan marquee aktif teks berjalan (⚠PT-12). Keluarga huruf judul: **Inter** (bobot mengikuti toggle Tebal di atas) — dipilih untuk keterbacaan nama file di atas video pada ukuran kecil dan saat berjalan; lihat PT-27.

### 7.7 Indikator gestur

| Gestur | Zona | Indikator |
|---|---|---|
| Seret vertikal | Paruh **kiri**, di luar pita awal yang ditahan | Ikon kecerahan + persentase |
| Seret vertikal | Paruh **kanan**, di luar pita awal yang ditahan | Ikon volume + persentase |
| Seret horizontal | Seluruh lebar, di luar pita awal yang ditahan | Teks selisih "**+00:30**" / "**-00:30**" + seek bar menampilkan posisi pratinjau; seek sungguhan saat jari diangkat |
| Ketuk dua kali | Kiri / kanan | Animasi ripple di zona yang diketuk: "**⏪ 10s**" (kiri), "**10s ⏩**" (kanan); angka mengikuti langkah seek |
| Ketuk satu kali | Di mana saja | Tampil/sembunyikan kontrol |

Posisi dan lama tampil indikator: ⚠PT-11, ⚠PT-36. Saat kunci aktif, semua gestur diabaikan kecuali membuka kunci (⚠PT-15).

Kandidat 2.13.0 menahan **geser** yang dimulai dalam tepi 24dp atas/bawah, baik kontrol terlihat maupun tersembunyi. Pita lama 72dp atas/124dp bawah tetap menahan drag biasa ketika kontrol terlihat. Posisi down menentukan batas sampai lepas; drag dari tengah tidak dihentikan saat melewati tepi. Ketukan tunggal/ganda/tiga/dan seterusnya tidak disaring oleh pita ini dan mempertahankan perilaku sebelumnya. Tahan diam tetap tersedia; gerakan lanjutan untuk step/lock speed dari tepi tipis diabaikan. Tombol/seekbar yang memiliki sentuhan, LOCK serta lapisan popup tetap diprioritaskan.

### 7.8 Perilaku tampil/sembunyi kontrol
- Kontrol hilang otomatis setelah **±3 detik** tanpa interaksi saat video **berjalan**; timer di-reset setiap interaksi.
- Jeda tidak memaksa perubahan visibilitas; ketuk tunggal tetap membalik tampil/sembunyi. Double-tap pause/skip dan drag seek mempertahankan visibilitas yang ada, sesuai perilaku yang telah diterima Veo.
- Ketuk layar menampilkan/menyembunyikan; transisi **fade**.

### 7.9 Konfirmasi capture
Pesan singkat (snackbar) setelah berhasil: "**Frame berhasil disimpan ke Galeri**". Teks kegagalan: ⚠PT-10.

### 7.10 Portrait vs landscape: ringkasan visual

| Aspek | Portrait | Landscape |
|---|---|---|
| Video | Rasio asli (letterbox), lebar penuh | Memenuhi layar |
| Kontrol | Tetap terjangkau, di tepi layar | Di tepi layar |
| Perubahan | Hanya tata letak yang menyesuaikan; video tidak mulai ulang | sama |

---

## 8. Layar Kustomisasi (7 Halaman)

Kerangka: **baris tab bergulir** dengan **Judul · Tombol · Tema · Whitelist · Audio · Trek Audio · Umum**. Layar tampil portrait (⚠PT-22). Setiap perubahan **langsung tersimpan dan langsung terlihat** di pratinjau. Permukaan memakai Soft UI (Terang) / tonal (Gelap, AMOLED): panel = Surface radius XL 24dp, input dan trek = inset, tombol = SM + efek tekan.

Kontrol yang dipakai di editor:

| Kontrol | Spesifikasi visual |
|---|---|
| Slider pengaturan | Trek utuh 3 dp dan pegangan lingkaran polos 18 dp. Panel player, ukuran judul, dan Audio berbagi gaya ini. Aksen dipakai saat kontrasnya memadai, dengan warna teks tema sebagai fallback tampilan. |
| Segmented button | Radius MD; segmen terpilih = isian aksen lembut + ikon centang (bukan hanya bayangan) |
| Switch | Trek 48×28dp, knob 20dp putih; mati = Surface Dark, hidup = aksen; geser 150–200ms; area sentuh 48dp |
| Swatches | Lingkaran 40dp, area sentuh 48dp; terpilih = cincin + ikon centang |
| Input HEX | Tinggi 48dp, radius 14–16dp, inset, label terlihat |
| Tombol sekunder | Surface, bayangan SM, label Manrope 14sp |

### 8.1 Tab Judul
- **Ukuran judul** 10–22 sp dengan langkah 0,5 sp, diikuti pilihan **1 baris** atau **2 baris**, sakelar **Teks tebal**, dan **Teks berjalan**.
- **Warna judul** memakai swatch preset atau dialog warna yang sama dengan tab Tema. Kotak saturasi dan kecerahan, slider rona, dan input HEX langsung memperbarui pratinjau untuk warna valid.
- **Pratinjau** tetap terlihat di bawah saat panel kontrol digulir. Pratinjau memakai bar judul player, termasuk posisi slot kanan atas saat ini. Nama diambil dari video terakhir. Jika belum tersedia nama file yang aman ditampilkan, editor menandai bahwa judulnya contoh.
- Saat kontrol disentuh atau dialog warna terbuka, judul satu baris tampil diam. Jika panjang dan marquee aktif, teks mulai bergerak lagi sesudah pengaturan dilepas.

### 8.2 Tab Tombol
- Ikon info sejajar dengan **Atas Kanan**. Dialog menjelaskan cara menukar slot dan alasan area Kiri Atas terkunci.
- Ketuk slot untuk menandainya dengan ikon tukar dan garis tepi yang lebih tebal. Ketuk slot lain untuk menukar posisinya atau ketuk slot yang sama untuk membatalkan. Slot **Kosong** dapat menjadi tujuan pemindahan.
- **Reset ke Default** memulihkan susunan tombol (§7.3).
- Di bawah Reset, pilihan **Maju** dan **Mundur** masing-masing punya preset 5, 10, 15, dan 30 detik, serta **Kustom** untuk bilangan bulat 1–180 detik. Lingkaran pilihan menandai satu nilai aktif di tiap arah. Baris pilihan membungkus sesuai lebar layar.

### 8.3 Tab Tema
- Mode **Sistem**, **Terang**, **Gelap**, atau **AMOLED** menonaktifkan palet kustom dan menyimpannya untuk dipakai kembali.
- **Material You** tersedia di Android 12 ke atas dan bawaan aplikasi mati. AMOLED memakai hitam murni pada latar dan permukaan saat memakai aksen Material You.
- Pilih aksen bawaan atau preset. Aksen lama yang sudah tersimpan tetap berlaku dan tampil di daftar jika di luar preset baru.
- Palet kustom memakai satu set **Aksen**, **Latar**, dan **Permukaan** untuk semua mode dan mematikan Material You saat diaktifkan. Ketuk contoh warna untuk membuka kotak saturasi dan kecerahan, slider rona, serta input HEX. Perubahan warna valid langsung tampil dan disimpan. Peringatan kontras dapat muncul tanpa menghalangi penyimpanan.
- **Aksen bawaan** memulihkan aksen mode. **Reset tema** mengembalikan mode Sistem, mematikan Material You, dan menghapus palet kustom setelah konfirmasi.

### 8.4 Tab Whitelist
- **Switch** di atas: "**Mode Whitelist Saja**" ON/OFF.
- Daftar semua folder dengan **checkbox** di kiri (batas checkbox kontras ≥ 3:1).
- Mode **OFF**: daftar tampak abu-abu (nonaktif) tetapi tetap terlihat, dengan penanda selain warna redup.
- Mode **ON**: hanya folder tercentang yang tampil di tab Folder.
- Teks info: "**Folder yang dicentang akan tampil di halaman Folder**".

### 8.5 Tab Audio
- Kartu Suara splash dan Musik latar memiliki sakelar serta slider volume aplikasi 0–100%. Bawaan masing-masing aktif pada 50%. Nilai tersimpan per kanal.
- Slider Audio memakai pegangan lingkaran polos dan trek ramping. Tombol Tes suara splash memutar suara dengan pengaturan yang sedang aktif. Pada peluncuran biasa, suara mengikuti splash Canvas, termasuk alur lewati splash.
- Musik latar masuk dengan crossfade, berlangsung di luar player, dan berhenti saat aplikasi masuk background, layar mati, fokus audio diambil, atau sesi video hidup (termasuk pause, PiP dan audio latar). Splash WAV dan crossfade-nya tetap dipakai. Musik bawaan mempertahankan loop sebelum bagian hening di ujung trek.
- **Sumber musik latar** menawarkan **Bawaan / File / Folder**, nama sumber dan lagu aktif, pilih/ganti, kembali ke Bawaan, serta segarkan/coba lagi. Pemilih Android hanya meminta akses baca persisten. MP3, AAC/M4A dan WAV diperiksa lewat extractor/decoder; mono/stereo dan sample rate dikonversi secara bertahap dengan buffer tetap, tanpa mendekode lagu penuh ke memori atau menyalinnya.
- Folder hanya isi langsung, diurutkan nama tanpa membedakan kapital lalu nama asli/URI sebagai pemutus seri. Satu lagu diputar pada satu waktu, lagu tunggal loop sendiri, akhir folder kembali ke awal. Lagu rusak dilewati dan percobaan dibatasi satu putaran; semua gagal, folder kosong, file hilang atau izin dicabut memberi pesan serta aksi pemulihan. Pilihan baru yang gagal validasi tidak mengganti sumber aktif.
- Posisi lagu lanjut selama proses aplikasi yang sama ketika output berhenti sementara; proses mati mulai dari awal. Ganti sumber memulai pilihan baru. Resume mengikuti posisi blok PCM yang sudah dirender sehingga dapat mendahului audio terdengar sebesar antrean output, bukan janji presisi frame. Crossfade antarlagu kustom ditunda. Dukungan codec/format nyata dan performa lagu panjang menunggu tes Redmi checkpoint 2.10.0. Grant yang dipakai subtitle dan backsound bersama tidak dicabut saat salah satu mengganti sumber.

### 8.6 Tab Umum
- Bagian **Abaikan Intervensi** memuat satu toggle **Telepon**, bawaan aktif: aplikasi tidak menambah jeda panggilan pada perilaku 2.8.0 yang sudah dites.
- Saat dimatikan, panggilan masuk/berlangsung yang dilaporkan Telecom atau mode audio Android menjeda video yang berniat bermain, lalu melanjutkan sesudah panggilan selesai. Pause manual/Stop membatalkan lanjut otomatis; video yang sudah pause tetap pause. Musik aplikasi lain dan headset tetap memakai penanganan audio focus sebelumnya.
- OFF meminta izin status telepon, tanpa membaca nomor atau riwayat. Penolakan mempertahankan nilai sebelumnya dan menyediakan aksi izin/pengaturan; pencabutan izin ditangani tanpa crash dengan penjelasan keterbatasan deteksi. Tidak ada akses notifikasi atau izin jaringan. WhatsApp yang tidak melapor lewat Telecom/mode audio tidak dapat diidentifikasi secara andal; jalur aktual MIUI harus dites pada checkpoint.


---

## 9. Tabel Nilai Konkret Proyek

| Parameter | Nilai | Bawaan |
|---|---|---|
| Rasio thumbnail | 16:9 | — |
| Radius thumbnail | 8dp | — |
| Kolom daftar folder | 1, 2, 4 | 4 |
| Jarak antar item grid | 8dp | — |
| Baris nama video / nama folder | maks 2 / maks 1 | — |
| Kolase thumbnail playlist | Maksimal 4, bidang 120dp × rasio 16:9; susunan 1 / 2 atas–bawah / 3 kiri+kanan bertumpuk / 4 grid 2×2 | — |
| Tab navigasi | 3 (Video, Folder, Daftar Putar) | Video |
| Tema bawaan | Sistem | Sistem |
| Aksen bawaan | `#6655F5` (Terang) / `#7FB4F5` (Gelap dan AMOLED) | Mengikuti mode |
| Dynamic color | opsional, Android 12+ | mati |
| AMOLED background/surface | `0xFF000000` | — |
| Ukuran font judul | 10–22 sp, langkah 0,5 | 14 sp |
| Baris judul | 1 atau 2 | 1 |
| Judul tebal | ya/tidak | tidak |
| Marquee judul | ya/tidak | ya |
| Warna judul | `0xFFFFFFFF` | putih |
| Swatches aksen preset | 8–10 | — |
| Auto-hide kontrol | ±3 detik (3.000 ms) | 3 detik |
| Langkah seek ketuk dua kali | 10 detik (10.000 ms) | 10 detik |
| Zona gestur | kiri < 33%, tengah 33–67%, kanan > 67% lebar layar | — |
| Kecerahan (rentang efektif) | 1% – 100% | ikut sistem |
| Sensitivitas seek horizontal | 1,5 (nilai internal; ⚠PT-18) | 1,5 |
| Mode orientasi | Otomatis / Landscape / Portrait | Otomatis |
| Siklus tombol rotasi | Otomatis → Landscape → Portrait → Otomatis | — |
| Label mode sesaat | "Otomatis" / "Landscape" / "Portrait" | — |
| Susunan tombol bawaan | §7.3 | — |
| Format waktu seek bar | `mm:ss` (<1 jam) / `HH:mm:ss` (≥1 jam) | — |
| Format durasi total playlist | "1j 23m" / "23 mnt" | — |
| Format ukuran file | "215,94 MB" / "1,2 GB" | — |
| Teks konfirmasi capture | "Frame berhasil disimpan ke Galeri" | — |
| Filter folder | Semua / Whitelist saja | Semua |
| Radius kartu / dialog | 20dp / 24dp | — |
| Bayangan kartu playlist / kartu folder | MD / SM | — |
| Tinggi bar pencarian, input | 48dp | — |
| Switch (trek × knob) | 48×28dp × 20dp | — |
| Swatches | 40dp (sentuh 48dp) | — |
| Target sentuh minimum | 48×48dp | — |
| Font | Manrope (judul) + Inter (isi) | — |
| Ukuran ikon | 16 / 20 / 24dp | — |
| Durasi gerak | 100 / 150 / 200 / 300ms | — |
| Shimmer / spinner | 1500ms / 700ms | — |

---

## 10. Keadaan Visual per Layar

> Struktur mengikuti PRD (FR-HOME-05). Teks di dalam tanda kutip pada keadaan kosong/error/tanpa izin adalah **usulan** karena sumber tidak menetapkan redaksinya (⚠PT-10). Ikon besar pada keadaan kosong ditempatkan dalam lingkaran kontainer aksen lembut (padanan Primary Soft).

### 10.1 Beranda (semua tab)

| Keadaan | Tampilan |
|---|---|
| **Memuat** | Tab Video: beberapa baris shimmer (thumbnail 16:9 + 2 baris teks). Tab Folder: kartu shimmer dalam grid 2 kolom. Navigation bar tetap tampil |
| **Berisi** | Daftar/grid sesuai §4–§6 |
| **Kosong — Video** | Ikon video besar redup + judul + satu kalimat penjelasan; tanpa aksi |
| **Kosong — Folder** | Ikon folder besar redup + judul + penjelasan. Termasuk bila filter whitelist tidak meloloskan folder apa pun |
| **Kosong — Daftar Putar** | **Ilustrasi** + judul + ajakan menekan FAB `+` |
| **Kosong — Pencarian** | Ikon pencarian + "tidak ada hasil" + teks kueri |
| **Tanpa izin** | **Layar penuh khusus**, bukan daftar kosong: ikon kunci/video, judul, penjelasan mengapa akses video dibutuhkan, tombol utama bergaya aksen "**Izinkan Akses**". Navigation bar tidak menampilkan konten |
| **Error** | Ikon peringatan (isian warna Peringatan/Error + label teks) + pesan singkat + tombol "Coba Lagi" |

### 10.2 Detail playlist

| Keadaan | Tampilan |
|---|---|
| Memuat | Indikator memuat di tengah |
| Berisi | Daftar entri yang bisa diseret; ikon Putar Semua dan Tambah Video |
| Kosong | Tombol Tambah Video di tengah |
| Gagal dimuat | Aksi coba lagi di tengah |

### 10.3 Player

| Keadaan | Tampilan |
|---|---|
| **Memuat** | Latar hitam + indikator memuat di tengah; kontrol tampil |
| **Berjalan** | Video + overlay kontrol (hilang otomatis ±3 detik); ikon Pause |
| **Jeda** | Video diam; kontrol **tetap tampil**; ikon Play |
| **Terkunci** | Gestur dan tombol dibekukan; hanya ikon kunci yang berfungsi (⚠PT-15) |
| **Selesai** | Kontrol tampil; ikon Play (perilaku lanjutan: lihat Blueprint-Workflow.md) |
| **Error** | Latar hitam + ikon peringatan + pesan "video tidak dapat diputar" + aksi kembali |

### 10.4 Kustomisasi

| Keadaan | Tampilan |
|---|---|
| Memuat | Shimmer ringan pada tab aktif |
| Berisi | Lima tab editor. Pratinjau tersedia di tab yang membutuhkannya. |
| Whitelist tanpa folder | Teks kosong di dalam daftar |

---

## 11. Catatan & Pertanyaan Terbuka

### 11.1 Keputusan yang perlu Anda ambil (dampak visual besar)

- **PT-25 — Aksen bawaan dan kontras. [SELESAI — diputuskan 3 November 2026: opsi (a)]** Aksen bawaan diganti dari biru Material blueprint `#2196F3` menjadi lavender Primary referensi: `#6655F5` untuk tema Terang dan `#8B7FFF` untuk tema Gelap/AMOLED (varian diterangkan dari Neumorphism.md versi Android §2.1). Dasar keputusan adalah hitungan §2.3: `#2196F3` di atas Background terang hanya 2,63:1 (gagal batas 3:1 untuk ikon folder, indikator tab, dan progres) dan teks putih di atasnya 3,12:1 (gagal 4,5:1 untuk teks tombol kecil), sedangkan `#6655F5` memberi 4,23:1 pada Background dan 5,02:1 dengan teks putih. Biru lama tetap terdokumentasi di §2.3 sebagai pembanding; sebagai pilihan pengguna, peran biru pada swatches diwakili Blue `#438BFA`. Brief redesign memperbarui aksen bawaan Gelap dan AMOLED menjadi `#7FB4F5`. Aksen pilihan lama tetap terbaca dari preferensi yang sama.
- **PT-26 — Netral tema Gelap. [SELESAI — diputuskan 3 November 2026]** Nilai netral tema Gelap diisi dari Neumorphism.md versi Android (§2.2–§2.3 dokumen itu): background `#191B2B`, surface `#1C1E30`, Surface Light `#262842`, Surface Dark `#12131F`, Surface Pressed `#23253E`, teks `#F1F2FA` / `#B4B9D4`, border `#2C2F4D`, divider `#272A44` — lihat §2.2 dokumen ini. Brief redesign memperbarui warna bawaan Gelap dan AMOLED. Nilai aktif tercantum di §2.2.
- **PT-27 — Font. [SELESAI — diputuskan 3 November 2026]** Font **dibundel di dalam aplikasi**: **Manrope** (judul layar, label navigasi, tombol) + **Inter** (isi, metadata, judul player, dan semua bacaan angka dengan `tnum`), keduanya font variabel berlisensi OFL. Aplikasi offline-only sehingga tidak ada unduhan font saat runtime. Pembagian peran menurut kekuatan masing-masing: Inter sebagai font kerja utama (x-height tinggi, terbaca di 12–14 sp, angka tabular untuk durasi/kecepatan/persentase), Manrope untuk karakter judul yang membulat dan selaras Soft UI. Judul player sengaja memakai Inter (nama file di atas video, 10–22 sp, marquee). Yang ditimbang dan ditolak: font sistem (karakter hilang) dan Montserrat (paling lebar, paling lemah di ukuran kecil, karakter branding). Rincian di §2.7.

### 11.2 Pertentangan antar sumber (diselesaikan)

| # | Pertentangan | Keputusan di file ini |
|---|---|---|
| PT-01 | Label tab ketiga: PRD FR-HOME-01 "**Daftar Putar**"; blueprint §5 "**Putar**" | Pakai **"Daftar Putar"** (PRD). Konfirmasi bila terlalu panjang untuk bilah bawah |
| PT-02 | Posisi tombol: diagram blueprint §5 menaruh kecepatan di bawah, kunci di kiri bawah, tanpa rasio; PRD FR-CST-02 dan nilai bawaan model konfigurasi menaruh kunci di kiri atas dan rotasi/kecepatan/rasio di kanan atas | Pakai **PRD** (§7.3). Diagram §5 dianggap ilustrasi lama |
| PT-03 | Ukuran file: blueprint §5 "kanan bawah item"; blueprint §7 menaruhnya di kolom teks | Pakai **§5** (kanan bawah item) |
| PT-28 | Ikon: referensi menyarankan Lucide (outline); blueprint memakai Material Icons Rounded dan menetapkan ikon terisi/outline per tab | Pakai **Material Rounded** (blueprint). Ukuran 16/20/24dp diambil dari referensi |
| PT-29 | Radius thumbnail 8dp (blueprint) tidak ada di skala referensi (6/10/14/20/24) | Pakai **8dp** (nilai blueprint eksplisit) |
| PT-30 | PRD/blueprint: ripple pada semua yang dapat diketuk; Motion.md: tekan = skala 0,97 + bayangan inset | Dipakai **keduanya** pada permukaan Soft UI (Terang); hanya ripple pada konten datar dan player. Konfirmasi bila terasa berlebihan |
| PT-31 | Lingkup Soft UI: referensi mengajarkan efek pada card, tombol, input; PRD meminta overlay transparan di player, blueprint meminta daftar video padat; jarak grid 8dp (blueprint) terlalu rapat untuk bayangan MD | Soft UI **tidak** dipakai di player dan daftar video (datar); kartu grid memakai bayangan **SM**; jarak 8dp dipertahankan |
| PT-20 | Dialog dan aksi playlist belum dirinci di dokumen lama | Menu video tetap membuka pilihan playlist tujuan. Detail membuka pemilih Video/Folder dan konfirmasi kemunculan sesuai §6.3. |
| PT-24 | Blueprint mencantumkan Shuffle, sementara PRD menetapkan Putar Semua | Detail mengikuti brief redesign dengan ikon Putar Semua dan Tambah Video. |
| PT-32 | Referensi memakai Text Muted `#858CAD` untuk placeholder/metadata dan beberapa warna semantik untuk teks; kontrasnya 1,7–2,8:1 (§2.3), padahal referensi sendiri (§10) mensyaratkan AA | Metadata dan placeholder memakai **Text Secondary**; warna semantik hanya sebagai isian/ikon dengan label teks |
| PT-33 | Motion.md memuat hover, scroll reveal, stagger, transisi halaman, tooltip, accordion, scroll progress, sticky header | **Tidak diadopsi** (§2.9): tidak ada padanan di layar sentuh atau tidak ada di PRD/blueprint |

### 11.3 Celah (tidak diputuskan; butuh keputusan pemilik)

- **PT-04** — Tata letak bar atas player: posisi tombol Kembali, Judul, dan menu `⋮` relatif terhadap slot kiri atas (LOCK) dan kanan atas tidak ditetapkan; diagram §7.2 adalah usulan.
- **PT-05** — Isi menu `⋮` di bar atas player tidak ditetapkan (hanya ada di diagram blueprint). Blueprint menyebut Kustomisasi dapat dibuka dari player; PRD tidak.
- **PT-06** — Daftar nilai kecepatan dan bentuk pemilih kecepatan.
- **PT-07** — Warna swatches preset (8–10) tidak disebutkan sumber utama; §2.1 menawarkan kandidat dari referensi.
- **PT-08** — Opasitas lencana durasi dan ada/tidaknya scrim gradien pada overlay kontrol (DESIGN.md hanya memberi kisaran umum).
- **PT-09** — Format teks lencana durasi (`mm:ss` vs "23 mnt"); "1j 23m"/"23 mnt" hanya jelas untuk total durasi playlist.
- **PT-10** — Redaksi dan ikon keadaan kosong/error/tanpa izin (selain "Izinkan Akses" dan teks konfirmasi capture), termasuk teks saat capture gagal.
- **PT-11** — Posisi indikator gestur (kecerahan/volume/seek) di layar.
- **PT-12** — Interaksi marquee dengan "2 baris": blueprint tidak membedakan; tampilan bila keduanya aktif belum jelas.
- **PT-13** — Editor tombol: kiri bawah kosong secara bawaan dan tidak ada slot EMPTY dalam susunan bawaan, sehingga belum jelas bagaimana tombol dipindah ke kiri bawah.
- **PT-14** — Bila Dynamic Color aktif, apakah swatches/HEX dinonaktifkan atau disembunyikan.
- **PT-15** — Saat kunci aktif: bagaimana ikon kunci tetap terlihat/terjangkau ketika kontrol tersembunyi, apakah kontrol tampil lagi setelah dibuka, dan perilaku tombol rotasi saat terkunci (PRD: tombol dibekukan).
- **PT-16** — Posisi vertikal video di portrait: blueprint §10F menyebut "video letterbox di atas"; PRD hanya "letterbox". Spek ini memakai posisi tengah sampai ada keputusan.
- **PT-17** — Lama tampil label mode orientasi sesaat; petunjuk "Rotasi HP terkunci" opsional di blueprint dan tidak ada di PRD.
- **PT-18** — PRD FR-GST-03 menyebut langkah seek "dapat diatur" (10 detik) dan blueprint menyebut sensitivitas seek "bisa dikustomisasi", tetapi Kustomisasi hanya punya 4 tab tanpa editor untuk keduanya.
- **PT-19** — Daftar aplikasi asal yang dikenali (selain contoh WhatsApp) dan sumber ikon lencananya.
- **PT-21** — Ikon dan posisi pintu masuk ke layar Kustomisasi di Beranda.
- **PT-22** — Orientasi Beranda dan Kustomisasi: PRD tidak menyebutnya; blueprint mengunci keduanya portrait. Diikuti blueprint (tidak bertentangan dengan keputusan terkunci, yang melarang kunci landscape pada player).
- **PT-23** — Tampilan "end screen" akhir playlist (blueprint: "end screen atau kembali ke Beranda").
- **PT-34** — Gradien tombol utama: referensi memakai Primary Gradient `#8172FF → #5946EF`; aturan turunan gradien dan tone "Light/Soft/Dark" untuk aksen kustom belum ada. Sampai diputuskan, tombol utama memakai isian aksen solid. Ujung terang gradien (`#8172FF`) di bawah 4,5:1 dengan teks putih.
- **PT-35** — Pemetaan elemen → skala tipografi (§2.7) adalah usulan; juga keluarga huruf judul player.
- **PT-36** — Durasi gerak elemen yang tidak disebut sumber: fade kontrol, perpindahan tab, lama tampil indikator gestur dan penanda ketuk dua kali (angka §2.9 adalah usulan dari token referensi).
- **PT-37** — Pengurangan animasi: perilaku marquee dan shimmer saat pengguna mengurangi animasi di sistem (usulan di §2.9) tidak ada di PRD/blueprint.
- **PT-38** — Konversi satuan: referensi memakai px (web); dokumen ini membacanya sebagai dp (teks sebagai sp) tanpa penskalaan. Konfirmasi bila ingin skala berbeda.
- **PT-39** — Dimensi yang tidak ditetapkan sumber: tinggi baris item video, ukuran ikon folder, ukuran dan offset strip thumbnail playlist, ukuran lencana aplikasi asal.

### Polesan kandidat 2.13.0: ikon folder dan popup
- Veo memilih ikon folder opsi B: punggung lebih gelap, bibir terang, muka dengan gradasi halus dari warna tema. Artwork memakai batas optis ikon lama; ukuran sel, jarak, label, pilihan 1/2/3/4 kolom dan pilihan tersimpan tetap. Tidak ada blur atau bitmap per ikon.
- Dialog nama/durasi, custom, Info Today dan Simpan Today berbagi token PopupAppearance: radius dialog24/menu16/field12dp, warna permukaan bertingkat dari surface/onSurface, elevasi bayangan dialog12/menu8dp. Dropdown memakai tingkat lebih terang; field memakai surface. Ini tahap polesan komponen playlist/Today, bukan perubahan seluruh popup player/pengaturan.
- Revisi terbaru Today · Opsi memakai teks dan chevron tanpa bidang tombol; Info berupa ikon saja dengan target sentuh 48dp dan label aksesibilitas Tentang Today. Pemisah sebelum pilihan auto-remove, callback, dan aturan Today tetap.
- Pada popup custom lebar ponsel, tanggal/bulan berbagi baris dan tahun memakai baris penuh. Layar lebar dapat memakai tiga kolom; font besar tetap bertumpuk. Pemilih tahun tidak mengandalkan ellipsis untuk empat digit pada Redmi. Popup tambahan tetap tidak mengubah tinggi dialog induk.

### Revisi kandidat: playlist, grid dan heading detail
- Dialog buat/edit menghapus penjelasan kedaluwarsa dan ruang pratinjau kosong. Pratinjau custom/error tetap tampil saat relevan; tinggi kini mengikuti konten aktual sesuai koreksi gap Veo, menggantikan cadangan tinggi tetap sebelumnya.
- Header detail playlist hanya berisi Back dan judul. Judul lebih dari32 karakter memakai basicMarquee ketika benar-benar melampaui ruang. Jumlah video dan aksi edit/putar/tambah berada di baris berikutnya. Tidak mengubah antrean maupun aturan Today.
- Grid folder2/3/4 kolom mencadangkan dua baris nama dan dua baris metadata, sehingga kartu dan label sejajar meski nama pendek/panjang. Layout1 kolom tetap seperti sebelumnya.
- Umum → Tampilkan heading di detail, bawaan aktif, tersimpan di DataStore; hanya detail folder/playlist yang terpengaruh. Selector playlist dan mode pilih biasa mempertahankan heading, jumlah terpilih serta pilih semua. Ikon pengaturan memakai VectorDrawable dari aset Veo (1.000byte; SVG8.588byte), ditint onSurface.
- Membuat playlist lewat FAB membuka selector video milik playlist baru. Jalur Buat Baru sambil menambahkan video/pilihan tetap mempertahankan aksi tambah yang telah dipilih.
- Konfirmasi duplikat menampilkan jumlah pada judul, keterangan singkat, tombol utama Abaikan video duplikat dan tombol tonal Tambah duplikat bertumpuk selebar dialog. Back/ketuk luar tetap membatalkan konfirmasi; callback abaikan/tambah tidak diubah.

### Perbaikan thumbnail video lokal (2.13.1 / code 21)
- Semua permukaan thumbnail berbagi pemilih frame Coil: coba 1 detik, 5 detik, 10%, lalu 25% durasi, dijepit untuk video pendek dan tanpa mengulang titik identik. Frame datar atau hampir seluruhnya hitam dilewati; adegan gelap yang masih memiliki detail dapat dipakai. Ini heuristik gambar, bukan jaminan pemilihan adegan terbaik.
- Ekstraksi di luar thread UI, maksimal satu decoder thumbnail aktif, dengan sisi gambar maksimal 480 piksel sebelum JPEG disimpan di disk LRU Coil. Placeholder tiap komponen dipertahankan. Cache menyimpan hasil gambar maupun kegagalan/tidak ada frame layak, sehingga tidak mengekstrak ulang setiap gulir selama entri masih tersimpan. Identitas cache mencakup path, ukuran, waktu perubahan file, dan versi kebijakan; perubahan isi tanpa perubahan kedua metadata file tidak dapat dideteksi.
- Tes thumbnail Redmi dinyatakan lulus oleh Veo. Checkpoint ditetapkan menjadi 2.13.1 dengan versionCode tetap 21 atas perintah Veo sesudah tes APK 2.13.0/code21. Pemutaran, frame capture, dan data playlist tidak diubah.
