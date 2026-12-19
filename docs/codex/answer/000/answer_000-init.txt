Patch AviPlayer selesai di working tree `feat/aviplayer-update-2026-12-14`, dari commit `0a54484bf0d6d132295ac9cdfbdc23b3b54f773f` (v1.2.0). **`assembleDebug`, `lintDebug`, dan `git diff --check` lulus.** Pengujian di Redmi Note 11 masih menunggu. [APK debug](../../../../app/build/outputs/apk/debug/app-debug.apk)

### Implementasi dan hasil pemeriksaan

- **Aturan repo.** Saya merevisi `AGENTS.md` terlebih dahulu dan meninjau diff-nya sebelum mengubah fitur. Aturannya sekarang mencakup prioritas keputusan Veo, orientasi `SENSOR_*` per sesi, batas build dan signing, serta perilaku player dan Folder yang perlu dijaga. PRD lama masih menyebut AUTO mengikuti kunci rotasi dan menyimpan mode. `UI.md` §7.3 dan §7.5 masih mencatat susunan tombol lama dan seekbar beraksen. Patch mengikuti keputusan terbaru Veo. `README.md` masih menunjuk ke folder induk dan Milestone 0, sedangkan `SETUP.md` masih menggambarkan alur push/pull serta opsi membuat wrapper. Dokumen tersebut hanya dicatat. [AGENTS.md](../../../../AGENTS.md)
- **Font.** Manrope dipakai untuk judul, nama folder dan playlist, navigasi, dan aksi. Inter dipakai untuk isi, metadata, nama file, teks dialog, dan judul player. Bacaan angka memakai Inter `tnum`, termasuk waktu, speed `0.75×`/`1.25×`, indikator gesture, hitungan seleksi, ukuran, tanggal, dan nilai pengaturan. Ukuran, bobot, line height, dan letter spacing yang sudah dipakai dipertahankan. Splash AviPlay tetap memakai artwork Canvas. BOM yang dipin memetakan Compose UI Text ke 1.12.1. API font variabel mendukung Android API 26 ke atas, sehingga mencakup minSdk 29. Kedua TTF di APK cocok dengan SHA-256 aset sumber. [Dokumentasi Compose](https://developer.android.com/develop/ui/compose/text/fonts#variable-fonts)
- **Rasio dan slot.** `FIT` menampilkan seluruh gambar. `FILL` memakai `RESIZE_MODE_ZOOM` Media3 1.11.1, yang memperbesar satu dimensi sambil mempertahankan rasio asli. Bingkai video dipusatkan, sehingga bagian yang berlebih terpotong di tengah. Toggle hanya memperbarui ukuran permukaan. Mode bertahan saat rotasi dan pindah video dalam satu sesi, lalu kembali ke `FIT` pada sesi baru. Bawaan kanan atas `SCREEN_RATIO, MUTE`, diikuti titik tiga serta baterai dan jam. Baris bawah **Kunci | Kecepatan | Sebelumnya–Putar/Jeda–Berikutnya | Screenshot | Rotasi**. Saat terkunci, rasio diganti spacer polos 48 dp dan LOCK tetap di slotnya. [Kode resize Media3](https://github.com/androidx/media/blob/1.11.1/libraries/ui/src/main/java/androidx/media3/ui/AspectRatioFrameLayout.java) · [Layout PlayerView](https://github.com/androidx/media/blob/1.11.1/libraries/ui/src/main/res/layout/exo_player_view.xml)
- **Durasi double-tap.** Maju dan mundur menyimpan nilai masing-masing. Preset `5/10/15/30`; nilai lama `45` tampil sebagai **Kustom 45 dtk**. Pemeriksaan Kotlin menerima `1`, `180`, `45`, dan menormalkan `005` ke `5`. Input `0`, `181`, kosong, lebih dari tiga digit, huruf, desimal, tanda, spasi, dan digit non-ASCII ditolak. Nilai simpan yang rusak jatuh ke 10 detik. Label ripple dan lompatan mengikuti nilai per arah, dengan posisi dijepit ke awal atau akhir video.
- **Folder.** Detail tetap di tab Folder. Header menutup detail ke grid, dan tombol kembali sistem keluar dari seleksi lebih dulu. Posisi gulir grid disimpan. Pencarian Video dan isi folder punya daftar serta status muat masing-masing. Refresh menargetkan grid atau isi folder yang sedang tampil. Sortir global, hitungan, pilih semua, info/hapus batch, dan antrean player mengikuti daftar yang tampil. Pemeriksaan Kotlin mencakup pindah tab, kembali ke detail, detail kosong, dan pemisahan refresh. Navigasi dan interaksi Android masih perlu diuji di perangkat.

| Font | Berkas resmi, versi, dan axis | Ukuran | SHA-256 |
|---|---|---:|---|
| Manrope | `Manrope[wght].ttf`, 4.505, `wght` 200–800. [Google Fonts](https://github.com/google/fonts/blob/main/ofl/manrope/Manrope%5Bwght%5D.ttf) · [OFL 1.1](../../../../licenses/manrope-OFL.txt) | 164.700 B | `3ae11c49db0455a3cc33e37d380f20fdb8c7f8b41dc07625c177e3d87a9d6ae6` |
| Inter | `Inter[opsz,wght].ttf`, 4.001 `git-66647c0bb`, `opsz` 14–32, `wght` 100–900. Tabel GSUB memuat `tnum`. [Google Fonts](https://github.com/google/fonts/blob/main/ofl/inter/Inter%5Bopsz%2Cwght%5D.ttf) · [OFL 1.1](../../../../licenses/inter-OFL.txt) | 876.576 B | `29160a80ff49ddcab2c97711247e08b1fab27a484a329ce8b813d820dc559031` |

| Pemeriksaan layout dengan `sanitized()` dan siklus JSON Kotlin | Hasil |
|---|---|
| Default segar, Reset, dan default simpan v1.2.0 | Susunan bawaan baru. Layout lama dengan bagian kustom tetap dipertahankan. |
| 36 pasangan pertukaran, termasuk silang kiri/kanan bawah, SPEED di kiri, ORIENTATION berpindah dari pojok, LOCK di kanan atas, dan tombol samping di tengah | Susunan hasil pertukaran bertahan setelah encode/decode. |
| `EMPTY` di bawah, rasio lama, duplikat, kiri atas lama terisi, tombol hilang, dan bawah berlebih | `EMPTY` yang sah bertahan, kemunculan pertama menang, kontrol dilengkapi, dan kelebihan bawah dipindah ke kanan atas. Setiap tombol fungsional muncul sekali dan bawah tetap 2+2. |

### Gesture dan drag-seek

Matriks ini diperiksa dari jalur pointer di kode. Visibilitas kontrol diambil saat jari pertama menyentuh layar.

| Sentuhan | Kontrol sembunyi | Kontrol tampil |
|---|---|---|
| Ketuk tunggal, double-tap, atau tekan-tahan di ruang kosong pita 72 dp atas / 124 dp bawah | Berfungsi | Berfungsi, termasuk langkah dan kunci hold-speed |
| Drag biasa mulai di pita | Seek, volume, atau kecerahan mengikuti arah | Ditahan sampai jari diangkat, termasuk bila jari masuk ke tengah. Pelepasan tidak memicu ketukan atau hold-speed. |
| Drag mulai di tengah lalu masuk ke pita | Tetap berlanjut | Tetap berlanjut |
| Sentuhan yang diambil kontrol lain atau sistem, dan LOCK aktif | Sentuhan yang dikonsumsi dihormati. Saat LOCK aktif, overlay kunci menang. | Sama |

VLC Android memakai komponen awal 3 detik plus pangkat empat dan menjepit hasil ke batas video. Media3 memetakan posisi seekbar secara proporsional ke durasi. mpv memberi contoh langkah tetap 5 detik lewat tombol. Untuk AviPlayer saya memilih kurva berbasis jarak, dengan respons awal yang serupa di kedua orientasi dan jangkauan lebih besar untuk geseran lebar. [VLC Android](https://github.com/videolan/vlc-android/blob/master/application/vlc-android/src/org/videolan/vlc/gui/video/VideoTouchDelegate.kt#L362-L382) · [Media3 DefaultTimeBar](https://github.com/androidx/media/blob/1.11.1/libraries/ui/src/main/java/androidx/media3/ui/DefaultTimeBar.java#L826-L838) · [Manual mpv](https://mpv.io/manual/master/#keyboard-control)

| Kandidat | Hasil hitung yang menentukan pilihan |
|---|---|
| Pangkat 1,5 | Pada video 2 jam, 8 dp di lebar 360 dp sudah melompat 23,9 detik. |
| Tetap 0,25 detik/dp | Geser 8 dp memberi 2 detik. Jangkauan selebar layar bergantung pada orientasi dan sama untuk video 3 menit maupun 2 jam. |
| Kuadrat dengan skala durasi dibatasi | Pada video 24 menit, 8 dp hanya memberi 0,18 detik di 360 dp dan 0,04 detik di 800 dp. |
| Piecewise, linear sampai 24 dp lalu linear berskala durasi | Pada video 2 jam dan lebar 360 dp, 48 dp sudah memberi 48,9 detik. |
| Minimum 2 detik atau snap per 2 detik | Minimum membuat 8/16/24 dp memberi hasil yang sama pada beberapa ukuran. Snap masih menghasilkan nol pada sejumlah geseran pendek. |

Kurva terpilih menjumlahkan `14 × x/(x+24)` dan `min(durasi/4, 600) × (x/lebar)²`, dalam detik. `x` adalah jarak absolut dalam dp. Tanda mengikuti arah, ambang tetap 4 dp, dan pratinjau dijepit ke durasi. Pemeriksaan Kotlin membuktikan simetri, monotonisitas, dan batas hasil pada rentang yang diuji.

Angka di bawah dalam detik, **lama → baru**. Lebar 360 dp untuk potret dan 800 dp untuk lanskap adalah asumsi hitung.

| Durasi / lebar | 8 dp | 16 dp | 24 dp | 48 dp | 96 dp | 192 dp | Selebar layar |
|---|---:|---:|---:|---:|---:|---:|---:|
| 3 m / 360 | 0,09→3,52 | 0,36→5,69 | 0,80→7,20 | 3,20→10,13 | 12,80→14,40 | 51,20→25,24 | 180→58,13 |
| 3 m / 800 | 0,02→3,50 | 0,07→5,62 | 0,16→7,04 | 0,65→9,50 | 2,59→11,85 | 10,37→15,04 | 180→58,59 |
| 24 m / 360 | 0,71→3,68 | 2,84→6,31 | 6,40→8,60 | 25,60→15,73 | 102,40→36,80 | 409,60→114,84 | 1440→373,13 |
| 24 m / 800 | 0,14→3,54 | 0,58→5,74 | 1,30→7,32 | 5,18→10,63 | 20,74→16,38 | 82,94→33,18 | 1440→373,59 |
| 2 j / 360 | 3,56→3,80 | 14,22→6,79 | 32→9,67 | 128→20,00 | 512→53,87 | 2048→183,11 | 7200→613,13 |
| 2 j / 800 | 0,72→3,56 | 2,88→5,84 | 6,48→7,54 | 25,92→11,49 | 103,68→19,84 | 414,72→47,00 | 7200→613,59 |

### File dan verifikasi

- **Aturan dan aset** — `.gitignore`, `AGENTS.md`, `strings.xml`, `Typography.kt`, kedua TTF di `res/font/`, dan kedua teks OFL di `licenses/`.
- **Model, penyimpanan, dan player** — `ControlLayoutConfig.kt`, `ControlSlot.kt`, `SeekConfig.kt`, `SettingsRepository.kt`, `VideoRepository.kt`, `PreferenceDataSource.kt`, `GestureZoneCalculator.kt`, `Constants.kt`, `PlayerActivity.kt`, `PlayerUiState.kt`, `PlayerViewModel.kt`, `ControlButtonMap.kt`, `GestureOverlay.kt`, `PlayerControls.kt`, `PlayerScreen.kt`, `SeekBarComponent.kt`, `TitleDisplay.kt`, dan `VideoSurface.kt`.
- **Beranda dan editor** — `HomeUiState.kt`, `HomeViewModel.kt`, `HomeScreen.kt`, `FolderGridItem.kt`, `FolderGridScreen.kt`, `MiniPlayerBar.kt`, `PlaylistDetailScreen.kt`, `PlaylistScreen.kt`, `SortBar.kt`, `VideoFileDialogs.kt`, `VideoListItem.kt`, `VideoListScreen.kt`, `CustomizationViewModel.kt`, `CustomizationScreen.kt`, `ControlSwapEditor.kt`, `ThemeEditor.kt`, `TitleStyleEditor.kt`, dan `WhitelistEditor.kt`.

Gradle 9.6.1 terpasang menjalankan `assembleDebug` dan `lintDebug` secara offline. Lint sempat mengalami crash internal. Pengulangan dengan `--max-workers=1 --no-parallel` menemukan opt-in Media3 yang diperlukan di `VideoSurface`. Setelah diperbaiki, lint lulus dengan **0 error dan 25 warning**. Pemeriksaan Kotlin sementara, audit sumber, pengecekan isi APK, `git diff --check`, dan `git status --short` juga dijalankan. [Laporan lint](../../../../app/build/reports/lint-results-debug.html)

`app/release/` kini diabaikan Git. Dua skema Room dan `gradle-daemon-jvm.properties` tetap untracked. File daemon layak ditinjau untuk dilacak bila JDK 25 memang ingin dipatok bersama, karena file itu menetapkan toolchain tersebut dan tidak memuat path lokal. Redesign UI umum menunggu update berikutnya. Tidak ada commit, push, merge, tag, atau build rilis. Folder induk dan saudara, isi `local.properties`, bahan signing rilis, serta kredensial tidak saya buka.

### Checklist Redmi Note 11

1. Buka Beranda, Folder, Playlist, dialog, dan Kustomisasi. Periksa pembagian font dan teks yang mungkin terpotong.
2. Putar video. Periksa judul Inter serta kestabilan angka waktu, speed, persentase, dan indikator seek.
3. Coba FIT ↔ FILL pada video 16:9 dalam potret dan lanskap. Periksa seluruh gambar saat FIT serta crop tengah tanpa distorsi saat FILL.
4. Ganti rasio saat putar dan jeda. Periksa posisi, suara, dan status putar.
5. Rotasi dan pindah video dalam satu sesi. Keluar lalu buka player kembali dan pastikan kembali ke FIT.
6. Kunci player dengan LOCK di bawah dan di kanan atas. Periksa posisi LOCK dan bahwa tombol rasio terkunci.
7. Periksa susunan bawaan. Tukar Kecepatan dan Rotasi serta tombol lain antarsisi bawah, mulai ulang aplikasi, lalu periksa tiap tombol tetap muncul sekali.
8. Coba ketuk, double-tap, tahan, dan drag dari pita atas/bawah saat kontrol tampil dan tersembunyi. Periksa bahwa drag yang ditahan tidak berubah menjadi ketukan, serta tombol dan seekbar tetap bisa dipakai.
9. Pada episode sekitar 24 menit, coba drag kecil, menengah, dan lebar di kedua orientasi. Periksa kemudahan koreksi dan kestabilan pratinjau.
10. Coba preset dan Kustom dengan `1`, `45`, `180`, `0`, `181`, kosong, huruf, dan desimal. Simpan maju dan mundur berbeda, mulai ulang, lalu periksa label dan lompatan.
11. Buka folder dan kembali lewat header serta tombol sistem. Coba refresh, sort, seleksi, putar video, lalu pindah ke Video dan kembali ke Folder.