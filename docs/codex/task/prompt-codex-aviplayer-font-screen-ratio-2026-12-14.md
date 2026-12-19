Kamu bekerja dari root worktree Git `aviplayer`, yaitu clone `Azavern/aviplayer` sekaligus root proyek Android-nya. Tugasnya berurutan: (0) revisi `AGENTS.md` repo lebih dulu, lalu implementasikan hanya (1) font bundel Manrope + Inter, (2) `SCREEN_RATIO` fit ↔ fill beserta pertukaran slot yang benar-benar bebas, (3) perbaikan area gesture atas/bawah, (4) planning berbasis referensi lalu perbaikan kurva drag-seek, (5) durasi double-tap preset + kustom, dan (6) detail folder tetap di tab Folder. Ini tugas kode, bukan audit saja. Update/redesign UI umum adalah update berikutnya dan DILARANG ikut patch ini.

PETA WORKSPACE DAN BATAS KERAS

- Workspace tugas ini hanya root repo `aviplayer` dan isinya. Semua dokumen yang diperlukan sudah ada di root repo. Jangan membaca, mendaftar, memindai, atau mengubah folder induk dan folder saudara mana pun; jangan keluar workspace kecuali direktori temp sistem untuk unduhan font dan alat build yang sudah terpasang.
- Bahan signing berada di luar tugas ini dan dilarang disentuh dalam bentuk apa pun. Jangan sentuh, minta, cari, atau tampilkan password, token, isi `local.properties`, atau rahasia apa pun. Jangan menulis path absolut laptop atau nama pengguna Windows ke file yang dilacak Git.
- Folder lokal `/docs/` dan `/dariku/` boleh ada di root dan harus diabaikan Git. Keduanya bukan modul Gradle dan bukan sumber kebenaran, kecuali Veo menunjuk file tertentu di sesi ini. Jangan menghapus atau mengubah isi yang sudah ada, dan jangan menulis ke sana kecuali Veo memintanya.
- Ini run fresh. Verifikasi `git rev-parse --show-toplevel`, remote, status, branch, dan HEAD sebelum mengubah apa pun. Titik awal: `main` commit `0a54484bf0d6d132295ac9cdfbdc23b3b54f773f` (v1.2.0).
- Keadaan lokal yang sudah diketahui dan bukan alasan berhenti: `/docs/` dan `/dariku/`; diff `.gitignore` dari Veo untuk keduanya; `app/release/` belum terlacak; `app/schemas/` belum terlacak; `gradle/gradle-daemon-jvm.properties` belum terlacak. Tambahkan `/app/release/` ke `.gitignore` tanpa membuka, menghapus, atau mengubah isinya. `app/schemas/` jangan di-ignore, dihapus, atau diubah; itu skema Room untuk riwayat migrasi, biarkan untracked untuk direview dan sebutkan di laporan akhir. File daemon JVM jangan di-ignore, dihapus, atau diubah dalam patch ini; boleh dibaca, biarkan untracked, lalu laporkan apakah layak dilacak.
- Bila tepat di titik awal dan tidak ada perubahan lain, buat branch `feat/aviplayer-update-2026-12-14`. Bila branch/HEAD atau perubahan lain tidak sesuai, BERHENTI dan laporkan. Jangan fetch/pull, stash, reset, checkout paksa, rebase, atau menimpa perubahan pengguna.
- Baca `AGENTS.md`, `PRD.md` terutama FR-PLY-02, `UI.md` terutama §2.7/PT-27/§7.4/§7.6, `DESIGN.md`, `SETUP.md`, lalu kode terkait sebelum mengubah. Dokumen repo adalah salinan yang dipakai tugas ini; jangan membandingkannya dengan salinan di luar workspace.
- Keputusan terbaru pengguna dan perilaku v1.2.0 yang sudah terverifikasi mengalahkan bagian dokumen lama yang basi. Khususnya, jangan mengembalikan layout lama UI.md §7.3: kiri atas tetap terkunci untuk kembali + judul; kanan atas tetap slot yang bisa ditukar, lalu titik tiga tetap, lalu kotak baterai + jam tetap; bawah tetap 2+2 dengan klaster tengah; seekbar tetap putih; LOCK tetap diam di slotnya; ketuk tunggal saja yang membangunkan kontrol. RP1/RP3/RP4/RP5 tidak boleh regresi; RP2 dan pita atas/bawah memang dikoreksi khusus pada tahap 3–4.
- Jangan kerjakan backlog lain: subtitle eksternal, ganti audio track, PiP, background playback, A-B repeat, persistensi mode putar, atau riwayat shuffle.
- Jangan update/tambah dependency, jangan ubah package/applicationId, SDK, versi aplikasi, signing, manifest permission, atau setup build. Repo hanya punya `gradle/wrapper/gradle-wrapper.properties`, tanpa `gradlew`, `gradlew.bat`, dan `gradle-wrapper.jar`; jangan menambah wrapper dalam tugas ini.
- Jangan commit, push, merge, membuat tag/release, atau membangun APK release. Tinggalkan perubahan di working tree branch tersebut untuk direview Veo/Ryn.
- Jaringan hanya boleh dipakai untuk mengambil font resmi, memeriksa dokumentasi resmi library, dan riset referensi drag-seek pada tahap 4. Unduhan sementara taruh di direktori temp sistem. Aplikasi hasil akhir tetap offline-only: tanpa izin internet, downloadable font provider, atau unduhan runtime.
- Selain font yang memang diminta, input kustom minimum, dan pemindahan detail folder ke tab yang benar, jangan mengubah warna, jarak, bentuk, ikon, animasi, hierarki layar, atau gaya komponen. Pakai komponen dan tampilan yang sudah ada; redesign UI menunggu update berikutnya.
- Pertahankan line ending dan format file yang ada. Checkout Windows ini dapat memakai CRLF; jangan format massal atau mengubah CRLF/LF seluruh repo. Jangan memasukkan `.gradle/`, `.idea/`, `.kotlin/`, `build/`, file `.iml`, output build, atau konfigurasi lokal ke perubahan.

0. REVISI AGENTS.MD DULU

Selesaikan tahap ini dan tinjau diff-nya sebelum menyentuh kode fitur.

- Revisi hanya `AGENTS.md` di root repo ini. Jangan mencari atau menyinkronkan salinan dokumen di luar workspace. Catat bahwa `/docs/` dan `/dariku/` adalah folder lokal yang diabaikan Git, bukan modul Gradle atau sumber kebenaran kecuali Veo menunjuk file tertentu.
- `AGENTS.md` menjadi aturan proyek yang aman masuk repo. Pertahankan aturan generik yang masih benar, tetapi tambahkan konteks AviPlayer dan betulkan pertentangan nyata; jangan menjadikannya changelog, status harian, atau salinan PRD/UI.
- Konteks proyek minimum: aplikasi Android pribadi, offline, file lokal `.mp4`/`.mkv`/`.mov`; package `com.azavern.aviplayer` tidak boleh berubah; angka SDK/versi/dependency tetap dibaca dari file build dan version catalog, bukan diduplikasi sebagai kebenaran kedua; tidak ada streaming, akun, analitik, atau izin internet tanpa keputusan eksplisit Veo.
- Urutan sumber harus jelas: perintah terbaru Veo dan batas tugas yang sedang dikerjakan; PRD untuk perilaku; UI/DESIGN untuk visual; blueprint/workflow untuk rancangan; lalu konvensi kode. Perilaku rilis yang sudah diputuskan dan terverifikasi tidak boleh dikembalikan ke dokumen lama yang basi; konflik harus dilaporkan, bukan diputuskan diam-diam.
- Betulkan aturan orientasi lama: player memakai mode runtime AUTO → LANDSCAPE → PORTRAIT, keluarga `SENSOR_*` yang sengaja tidak mengikuti kunci rotasi HP, dan mode orientasi serta mode putar saat ini hanya hidup selama sesi, bukan preferensi tersimpan.
- Catat pagar player yang mudah regresi tanpa menyalin seluruh implementasi: kiri atas dan elemen tetap kanan atas tidak bisa ditukar, tetapi semua slot yang memang bisa ditukar harus benar-benar bebas berpindah antarsemua area tanpa sanitasi mengembalikannya; default bawah terbaru ada di tahap 2; seekbar putih; LOCK tetap di slot dengan spacer polos, bukan lapisan alpha; pause/skip/seek gesture tidak membangunkan kontrol; area atas/bawah hanya menahan drag biasa saat kontrol tampil, bukan mematikan sentuhan; resume tolerance dan `Constants.SPEED_LEVELS` adalah sumber yang ada; ExoPlayer hanya dikendalikan lewat `VideoPlayerManager`, sedangkan `VideoSurface` hanya memasang player dan resize mode ke `PlayerView`; player dilepas pada titik lifecycle yang sudah ditetapkan. Detail folder tetap milik tab Folder, bukan memindahkan pengguna ke tab Video.
- Betulkan aturan build/tes lama: tidak ada Gradle wrapper yang bisa dijalankan dan belum ada source set/dependency tes. Gunakan Android Studio atau Gradle cocok yang sudah tersedia bila ada, jangan mengarang `./gradlew`, jangan menambah wrapper/framework tes diam-diam, dan selalu pisahkan compile/lint dari bukti perangkat.
- Lunakkan larangan absolut hardcode tampilan menjadi aturan yang sesuai codebase: nilai bersama/baru dipusatkan di tema, resource, model, atau `Constants`; string UI tetap di resource; jangan refactor massal dimensi dan warna lokal lama hanya demi aturan ini.
- Milestone awal sudah selesai. Aturan satu milestone diganti disiplin satu scope update yang disetujui, tanpa menyelundupkan backlog lain.
- Aturan Git/rilis: periksa status lebih dulu; jangan commit/push/merge/tag/release atau bump versi tanpa perintah eksplisit; stage hanya file yang dimaksud bila commit memang diminta; signing dan APK release dilakukan Veo sendiri, agent tidak pernah mengakses bahan signing; debug dan release bisa bentrok tanda tangan.
- Masukkan aturan font, rasio, gesture, durasi double-tap, dan folder sebagai aturan tahan lama, bukan klaim status: Manrope/Inter sesuai peran, angka Inter `tnum`, `SCREEN_RATIO` hanya fit/fill tanpa distorsi, preset double-tap 5/10/15/30 detik plus kustom bilangan bulat 1–180 detik per arah. Pada akhir tugas, pastikan AGENTS tidak menyatakan sesuatu sudah terverifikasi di perangkat padahal belum.
- `README.md` dan `SETUP.md` mungkin basi, tetapi jangan ikut menulis ulangnya dalam tugas ini. Catat ketidakcocokan yang kamu temukan di laporan akhir.

FAKTA KODE SAAT INI

- `ui/theme/Typography.kt` masih `Typography()` font sistem dan belum ada `res/font`.
- `ControlSlot.SCREEN_RATIO`, ikon editor `Icons.Rounded.AspectRatio`, dan string `slot_screen_ratio` sudah ada.
- `ControlLayoutConfig.sanitized()` masih membuang `SCREEN_RATIO`; `ControlButtonMap.kt` masih me-render-nya sebagai `Unit` dan spacer mode terkunci juga tidak memberi jejak.
- `VideoSurface.kt` selalu `RESIZE_MODE_FIT` saat factory dibuat.
- `GestureOverlay.kt` langsung `return@awaitEachGesture` untuk down di 72 dp atas atau 124 dp bawah, tanpa mengetahui kontrol sedang tampil atau sembunyi. Itulah sebab area itu mati total.
- Drag-seek sekarang `sign(fraksi) * abs(fraksi)^2 * durasi`, dengan ambang horizontal 4 dp. Keluhan Veo sesudah lama memakai: gesekan kecil sering menghasilkan undo/skip di bawah atau sekitar 1 detik sehingga nyaris tidak terasa dan harus diulang.
- Editor sebenarnya bisa menukar dua posisi, tetapi `ControlLayoutConfig.sanitized()` mencampur kiri+kanan bawah menjadi satu antrean lalu selalu memprioritaskan `SPEED` dan `ORIENTATION` ke kanan bawah setiap layout dibaca. Itulah sebab pertukaran bawah tertentu tampak tidak pernah bertahan. Keputusan lama itu dicabut Veo pada 2026-12-14.
- `SeekConfig.OPTIONS` masih 5/10/15/30/45 dan sanitasinya membuang nilai lain ke 10.
- `HomeViewModel.onFolderClicked()` secara eksplisit mengeset `activeTab = HomeTab.VIDEO`; `onCloseFolder()` hanya mengosongkan folder dan memuat semua video. Itulah sebab menutup folder mendarat di daftar Video.
- Belum ada source set tes atau dependency tes. Jangan menambah framework tes hanya untuk tugas ini.

1. FONT BUNDEL MANROPE + INTER

Sumber dan aset:

- Ambil Manrope dan Inter sebagai font variabel TTF berlisensi OFL dari upstream resmi atau repositori Google Fonts resmi. Jangan ambil dari situs font acak, CDN tak jelas, atau paket aplikasi lain.
- Bila akses ke sumber resmi tidak tersedia, BERHENTI pada bagian font dan laporkan file resmi apa yang dibutuhkan. Jangan mengganti dengan font sistem, Montserrat, font statis diam-diam, atau downloadable font.
- Simpan TTF di `app/src/main/res/font/` dengan nama resource Android yang valid. Sertakan teks lisensi OFL kedua font di lokasi repo yang jelas, misalnya `licenses/`, dan laporkan sumber persis, versi/rilis bila tersedia, nama file asal, ukuran, serta SHA-256 tiap TTF.
- Periksa file sungguhan: ini font variabel, axes dan rentang weight-nya mencakup weight yang dipakai, dan Inter benar-benar menyediakan fitur OpenType `tnum`. Jangan menganggap nama file sebagai bukti.
- Verifikasi API font variabel Compose terhadap Compose BOM yang sudah dipin repo dan minSdk 29. Gunakan API resmi yang benar-benar tersedia; jangan menaikkan BOM atau minSdk untuk memaksakannya. Bila font variabel tidak bisa dipakai dengan benar pada stack/minSdk ini, berhenti dan laporkan buktinya, jangan diam-diam beralih ke banyak file statis.

Peran font:

- Manrope: judul layar, judul bagian, nama playlist/folder, judul keadaan kosong, label navigasi, tombol, chip, dan label kontrol yang memang berfungsi sebagai judul/aksi.
- Inter: isi, metadata, nama video/file di daftar dan detail, judul di dalam player, teks dialog/penjelasan, serta semua bacaan angka.
- Judul player tetap mengikuti `TitleConfig` untuk ukuran 10–22 sp, jumlah baris, warna, tebal, dan marquee; hanya keluarganya menjadi Inter.
- Semua bacaan angka memakai Inter + `fontFeatureSettings = "tnum"`, termasuk minimal: posisi/total seekbar, durasi pada thumbnail dan metadata, label speed tombol, speed hold-speed, persentase volume/kecerahan, posisi dan selisih seek, label lompatan double-tap, jam di bar player, nomor urut seleksi, jumlah video/ukuran/tanggal atau angka pengaturan yang tampil sebagai bacaan. Audit semua `Text` dan `TextStyle`; daftar ini bukan alasan melewatkan angka lain yang ditemukan.
- Aturan angka mengalahkan peran elemennya. Contohnya label speed tetap Inter tabular walaupun ia tombol, dan nilainya tetap apa adanya seperti `0.75×`/`1.25×`, jangan kembali membulatkan.
- Teks campuran yang sebagian besar label tetapi memuat angka harus dinilai dari fungsinya; jangan membuat potongan annotated string rumit hanya demi formalitas bila satu style Inter tabular lebih benar dan terbaca.

Cara menerapkan:

- Pusatkan definisi `FontFamily`, tipografi, dan helper/style angka di lapisan tema, bukan menyebar `FontFamily` dan `"tnum"` mentah ke seluruh Composable.
- PT-35 menyatakan pemetaan elemen ke skala §2.7 masih usulan. Karena itu tugas ini BUKAN redesign ukuran: pertahankan ukuran, line height, letter spacing, dan weight efektif Material/kode saat ini kecuali perubahan kecil benar-benar diperlukan agar peran font atau keterbacaan tidak rusak. Bila ada pengecualian, sebutkan satu per satu dan alasannya.
- Jangan hanya memetakan nama style secara membabi buta. Nama video yang sekarang memakai `titleMedium` tetap nama file, jadi Inter; judul layar/folder/playlist tetap Manrope. Periksa juga teks tanpa style eksplisit, menu, dialog, text field, tab, chip, FAB, editor kustomisasi, dan preview.
- Splash adalah artwork Canvas yang sudah disetujui dan masih bertuliskan AviPlay. Jangan menggambar ulang atau mengganti artwork/logo hanya karena font aplikasi berubah.
- Perbarui KDoc/komentar yang menjadi salah, terutama catatan font sistem di `Typography.kt`. Jangan menulis ulang PRD/UI/blueprint hanya untuk mencocokkan implementasi.

2. SCREEN_RATIO FIT ↔ FILL

Perilaku:

- Hanya dua mode: `FIT` dan `FILL`. Bukan siklus fit → fill → zoom → stretch.
- `FIT` adalah perilaku sekarang: seluruh video terlihat, rasio asli dipertahankan, boleh ada letterbox/pillarbox.
- `FILL` memenuhi permukaan player dengan rasio asli tetap dipertahankan dan bagian yang berlebih terpotong di tengah. Video TIDAK boleh diregangkan/distorsi.
- Verifikasi arti konstanta Media3 1.11.1 dari source/dokumentasi resmi yang terpasang. Jangan memilih `RESIZE_MODE_FILL` hanya karena namanya mirip; bila mode crop-tanpa-distorsi Media3 adalah `RESIZE_MODE_ZOOM`, pakai itu untuk mode produk `FILL` dan jelaskan di KDoc/laporan.
- Default setiap sesi PlayerActivity adalah `FIT`. Mode hidup di state player selama sesi itu, tetap saat rotasi dan pindah video dalam antrean, tetapi tidak disimpan ke DataStore/Room pada batch ini.
- Mengetuk tombol hanya mengganti resize mode permukaan video. Jangan membuat ulang ExoPlayer, prepare ulang, seek, pause/play, mengubah posisi/resume, antrean, orientasi, speed, volume, kecerahan, atau mode putar.
- Tombol memakai `Icons.Rounded.AspectRatio`, datar dan putih seperti tombol player lain, target sentuh normal 48 dp. Tidak perlu toast, label melayang, menu, atau animasi baru.
- Tambahkan string resource Indonesia untuk content description yang membedakan aksi/mode, misalnya aksi berikutnya “Penuhi layar” saat sedang fit dan “Sesuaikan layar” saat sedang fill. Jangan hardcode teks UI di Composable.
- Seperti tombol kontrol biasa, ketukan tombol ini boleh memperbarui timer sembunyi kontrol. Ia tidak boleh mengubah aturan gesture RP1.

State dan wiring:

- Buat model/enum kecil yang jelas untuk dua mode, simpan di `PlayerUiState`, dan sediakan satu aksi toggle di `PlayerViewModel`.
- Teruskan mode ke `VideoSurface`; terapkan pada factory dan setiap update `AndroidView`, bersama penetapan player yang sudah ada. Jangan mengakses ExoPlayer dari layer baru atau melanggar batas `VideoPlayerManager`.
- Tambahkan aksi ke `PlayerControlActions`, `PlayerScreen`, dan `PlayerActivity`. Grep semua caller dan preview sesudah mengubah tanda tangan; khususnya preview di `TitleStyleEditor.kt` yang sekarang membuat `PlayerControlActions` secara posisional.
- `ControlSlotButton` harus me-render tombol sungguhan. `ControlSlotSpacer` harus memberi jejak 48×48 dp yang sama saat LOCK aktif, supaya LOCK tidak bergeser di area mana pun. Spacer tetap kotak polos, bukan lapisan alpha.
- Saat player terkunci, `SCREEN_RATIO` tidak bisa diketuk dan tidak ada gesture baru untuk menggantinya.

Layout, pertukaran bebas, dan editor:

- `SCREEN_RATIO` menjadi tombol fungsional yang bisa ditukar dari editor dan muncul tepat satu kali.
- Default segar dan hasil Reset terbaru:
  - kanan atas yang bisa ditukar: `SCREEN_RATIO, MUTE`, lalu titik tiga dan kotak baterai + jam tetap sesudahnya;
  - kiri bawah: `LOCK, SPEED`;
  - tengah: `PREVIOUS, PLAY_PAUSE, NEXT`;
  - kanan bawah: `CAPTURE, ORIENTATION`.
  Jadi baris bawahnya persis: Kunci | Kecepatan | area tengah | Screenshot | Rotasi.
- Keputusan lama yang memaksa Kecepatan di samping Rotasi dan Rotasi selalu pojok kanan DICABUT. Semua slot yang bisa ditukar harus bisa saling bertukar antarkiri bawah, kanan bawah, kanan atas, dan tengah sejauh kapasitas area yang sudah ada, lalu bertahan sesudah disimpan, dibaca ulang, dan aplikasi direstart. `sanitized()` tidak boleh lagi mencampur area bawah menjadi antrean, memprioritaskan tombol tertentu, atau menyusun ulang pilihan sah pengguna.
- Kiri atas tetap terkunci; titik tiga serta baterai + jam tetap bukan slot. Bawah tetap tepat 2+2. Selain pagar itu, sanitasi hanya memperbaiki data yang benar-benar rusak: duplikat, tombol hilang, kiri atas lama terisi, area bawah kelebihan/kekurangan slot, dan `SCREEN_RATIO` yang belum ada.
- Pertahankan area, urutan, dan posisi `EMPTY` yang sah semaksimal mungkin. Kemunculan pertama tombol duplikat menang. Tombol yang hilang ditaruh tanpa menggeser pilihan sah lain; `SCREEN_RATIO` yang belum ada masuk kanan atas sebelum `MUTE` bila `MUTE` ada di sana, selain itu di ujung kanan atas yang masuk akal. Kelebihan yang tidak muat di bawah jangan dibuang.
- Jangan menimpa layout kustom dengan default baru. Satu pengecualian migrasi: layout tersimpan yang persis default v1.2.0 lama boleh dinaikkan menjadi default terbaru, supaya Veo tidak wajib menekan Reset hanya untuk menerima default yang ia minta. Bila tidak persis, anggap kustom dan pertahankan.
- Periksa kasus secara eksplisit: default segar; default v1.2.0 tersimpan; kustom `LOCK/SPEED` ditukar dengan `CAPTURE/ORIENTATION` satu per satu dan silang; `SPEED` di kiri bawah; `ORIENTATION` bukan pojok; `LOCK` di kanan atas; tombol samping di tengah; `EMPTY` di bawah; layout lama dengan `SCREEN_RATIO`; duplikat; kiri atas lama terisi; layout kekurangan beberapa tombol; bawah kelebihan slot. Untuk pertukaran, buktikan hasil sesudah `sanitized()` dan sesudah siklus encode/decode JSON, bukan hanya sesudah fungsi swap. Hasil selalu memuat tiap tombol fungsional tepat satu kali, bawah 2+2, dan tidak ada tombol hilang.
- Editor harus menampilkan chip Rasio Layar yang sudah ada. Jangan menambah area editor, pengaturan persistensi, atau redesign editor.
- Perbarui KDoc `ControlSlot`, `ControlLayoutConfig`, `ControlButtonMap`, dan `VideoSurface` yang sekarang menyatakan fitur belum ada atau Kecepatan/Rotasi wajib di kanan.

3. AREA ATAS/BAWAH TIDAK MATI LAGI

Konsep yang dikoreksi Veo: pita atas 72 dp dan bawah 124 dp hanya tidak boleh memulai drag biasa ketika tombol/kontrol sedang tampil. Pita itu bukan zona mati permanen.

- Teruskan status kontrol tampil/sembunyi yang sebenarnya ke `GestureOverlay`, dan ambil snapshot-nya pada pointer down. Perubahan timer di tengah satu sentuhan tidak boleh mengubah aturan sentuhan yang sedang berjalan.
- Kontrol SEMBUNYI: tidak ada dead zone buatan aplikasi. Ketuk tunggal, double-tap, tekan-tahan, drag-seek, volume, dan kecerahan bekerja juga bila mulai di atas/bawah. Sentuhan yang memang dikonsumsi sistem atau komponen lain tetap dihormati; jangan mempertahankan pita mati tersembunyi dengan alasan bar notifikasi.
- Kontrol TAMPIL: tombol, seekbar, slider, dan panel yang mengonsumsi sentuhan tetap menang. Di ruang kosong pita atas/bawah, ketuk tunggal dan double-tap tetap bekerja. Drag biasa yang MULAI di pita itu tidak boleh menjadi seek/volume/kecerahan selama seluruh sentuhan, walaupun jari kemudian masuk ke tengah.
- Drag yang ditahan itu juga tidak boleh jatuh menjadi ketuk tunggal/double-tap saat dilepas. Catat bahwa jari sudah bergerak/drag ditolak, jangan hanya mengabaikan event-nya.
- Tekan-tahan yang disengaja tetap boleh mengaktifkan hold-speed di ruang kosong, termasuk langkah/kunci speed-nya; tetapi bila jari sudah bergerak sebagai drag biasa sebelum long-press, sentuhan itu tetap drag yang ditolak dan tidak boleh berubah menjadi hold.
- Drag yang mulai di area tengah tetap berlanjut normal walaupun jari masuk ke pita atas/bawah.
- Pertahankan ambang, peta double-tap tiga area, aturan RP1 bahwa gesture tidak membangunkan kontrol, dan perilaku LOCK. Saat terkunci, overlay kunci yang ada tetap berkuasa; tahap ini tidak membuka gesture player.
- Ganti nama/KDoc “zona mati” bila nama itu kini menyesatkan, tetapi jangan mengubah ukuran 72/124 dp tanpa bukti dari layout yang ada.

4. PLANNING BERBASIS REFERENSI, LALU KURVA DRAG-SEEK

Ini hanya drag horizontal untuk pratinjau seek, bukan durasi double-tap tahap 5 dan bukan seekbar.

Sebelum mengubah rumus:

- Cari referensi internet yang bisa diperiksa. Prioritaskan dokumentasi/source resmi pemutar dan platform, misalnya VLC Android, mpv/Kodi, Media3/Android, YouTube atau pemutar mapan lain, serta panduan UX sentuh yang relevan. Blog acak, jawaban AI, dan klaim tanpa sumber tidak cukup. Catat URL, perilaku/rumus yang benar-benar ditunjukkan sumber, dan pisahkan fakta sumber dari kesimpulanmu. Jangan menyalin kode yang lisensinya tidak cocok.
- Buat planning singkat lebih dulu di output kerjamu dan bawa ringkasannya ke laporan akhir. Hitung rumus sekarang dan kandidat pada video sekitar 3 menit, 24 menit, dan 2 jam; portrait dan landscape; jarak yang masuk akal seperti 8, 16, 24, 48, 96, 192 dp dan selebar layar. Sebutkan lebar dp yang diasumsikan, jangan mengarang ukuran Redmi Note 11 bila tidak diverifikasi.
- Bandingkan minimal model yang relevan: pangkat lebih rendah, detik tetap per dp, skala durasi yang dibatasi, piecewise, minimum delta sesudah ambang, dan pembulatan/snap. Kecepatan jari atau akselerasi tersembunyi hanya boleh dipilih bila referensi dan hitungan benar-benar membenarkannya; utamakan pemetaan yang bisa diprediksi dari jarak.
- Masalah yang harus diselesaikan bukan “buat lebih sensitif” secara membabi buta. Gesekan kecil yang disengaja harus menghasilkan lompatan yang terasa sehingga Veo tidak perlu mengulang undo di bawah/sekitar 1 detik, tetapi koreksi kecil beberapa detik tetap bisa dikontrol, gesekan menengah tidak melonjak liar, dan gesekan lebar tetap berguna untuk episode maupun video panjang.
- Pilih satu model paling sederhana yang memenuhi hitungan, jelaskan mengapa kandidat lain kalah, lalu implementasikan dalam run yang sama. Jangan berhenti hanya di planning kecuali referensi/hitungan benar-benar bertentangan dan pilihan rasa itu tidak bisa diturunkan dari keluhan Veo; bila begitu, selesaikan tahap lain dan ajukan pilihan konkret dengan tabelnya.

Batas implementasi:

- Pemetaan monoton, simetris maju/mundur, stabil selama jari bergerak, dan pratinjau tetap dijepit ke durasi. Tidak ada lompatan balik arah, osilasi, atau delta yang mengecil saat jarak membesar.
- Pertahankan ambang mulai 4 dp dan aturan bahwa drag-seek tidak membangunkan kontrol, kecuali planning membuktikan ambang itu sendiri bagian masalah dan perubahan kecilnya dijelaskan.
- Jangan mengubah seekbar, resume tolerance, double-tap, hold-speed, atau kecepatan putar untuk menutupi kurva.
- Pusatkan konstanta dan dokumentasikan rumus dengan contoh yang benar. Laporkan tabel sebelum/sesudah; jangan mengklaim “terasa pas” sebelum tes perangkat Veo.

5. DURASI DOUBLE-TAP PRESET + KUSTOM

- Maju dan mundur tetap terpisah. Preset masing-masing sekarang hanya 5, 10, 15, dan 30 detik. Hapus chip 45 detik.
- Tambahkan satu pilihan Kustom per arah memakai chip/dialog Material yang sudah sejalan dengan editor sekarang, bukan redesign. Bila nilai aktif bukan preset, chip Kustom terpilih dan menunjukkan nilainya, misalnya “Kustom 45 dtk”.
- Input hanya bilangan bulat detik dari 1 sampai 180 inklusif. Keyboard angka; hanya digit ASCII yang boleh masuk, termasuk dari paste. Tolak huruf, spasi, tanda plus/minus, titik/koma desimal, dan karakter lain. Kosong boleh selama mengedit tetapi tidak bisa disimpan. Maksimal tiga digit; nol di depan dinormalisasi saat disimpan.
- 0, 181 ke atas, atau kosong menampilkan kesalahan Indonesia yang jelas dan tidak mengubah nilai lama. Jangan menjepit diam-diam ke 1/180 dan jangan mengembalikan ke 10. Batal juga tidak mengubah apa pun.
- Nilai kustom yang sama dengan preset boleh disimpan; sesudah itu preset tersebut yang tampak terpilih.
- Sanitasi penyimpanan menerima semua bilangan bulat 1–180. Nilai lama 45 harus bertahan sebagai kustom, bukan hilang. Hanya nilai rusak di luar 1–180 yang jatuh ke 10.
- Label ripple double-tap dan aksi seek memakai nilai sebenarnya per arah, tetap dijepit ke awal/akhir video. String UI baru masuk resource Indonesia.

6. DETAIL FOLDER TETAP DI TAB FOLDER

- Mengetuk folder tidak boleh mengubah `activeTab` ke Video. Tab bawah tetap menunjukkan Folder, dan isi folder tampil sebagai detail di dalam tab Folder.
- Tombol tutup/kembali pada header dan tombol kembali sistem dari detail harus kembali ke daftar/grid folder, bukan daftar semua video. Mode seleksi tetap ditutup lebih dulu oleh tombol kembali sebelum detail folder ditutup.
- Pakai ulang daftar video, header folder, urutan global, menu file, seleksi, dan pull-to-refresh yang sudah ada. Ini perbaikan navigasi, bukan layar baru atau redesign. Pencarian global tetap milik tab Video; jangan mengarang semantik pencarian dalam folder pada patch ini.
- Pisahkan atau kelola state daftar Video dan isi folder supaya tidak saling menimpa. Berpindah ke Video harus menunjukkan daftar/pencarian Video yang benar; kembali ke Folder harus menunjukkan detail folder yang masih terbuka atau grid yang benar, bukan isi tab lain. Antrean player, seleksi, pilih semua, info/hapus batch, refresh, dan hitungan total harus selalu memakai daftar yang sedang tampil.
- Refresh pada grid memuat ulang folder; refresh pada detail memuat ulang isi folder itu. Urutan global tetap berlaku pada isi folder seperti sekarang.
- Pertahankan posisi scroll grid folder saat membuka lalu menutup detail bila dapat dilakukan dengan hoist state sederhana. Jangan menambah library navigasi atau Activity baru.
- Periksa loading/empty state, folder yang isinya berubah, rotasi/rekomposisi biasa, dan kembali dari player. Jangan mengubah whitelist, sorting folder A–Z, playlist, atau cache RP3 di luar yang diperlukan untuk state yang benar.

VERIFIKASI

- Gunakan Gradle/Android Studio yang sudah tersedia di laptop tanpa menambah wrapper atau mengubah versi. Bila CLI Gradle yang cocok tersedia, jalankan minimal `assembleDebug` dan `lintDebug`; bila tidak, katakan persis bahwa build CLI tidak dijalankan dan berikan langkah build Studio, jangan mengklaim lulus.
- Jalankan `git diff --check` dan periksa `git status --short`. Pastikan tidak ada `local.properties`, output build, bahan signing, APK, path absolut laptop, atau file sementara ikut berubah.
- Grep sesudah edit hanya di repo ini: tidak ada lagi jalur produksi yang membuang/me-render kosong `SCREEN_RATIO`, memaksa `SPEED`/`ORIENTATION` ke kanan, mengembalikan down atas/bawah tanpa melihat status kontrol, menawarkan preset 45, atau mengeset tab Video saat folder dibuka; semua caller tanda tangan baru lengkap; tidak ada downloadable font/runtime network; angka yang diaudit memakai style tabular terpusat.
- Karena tidak ada infrastruktur tes, jangan mengarang hasil tes. Laporkan tabel kasus layout/JSON, matriks gesture tampil-sembunyi, tabel hitungan kurva seek, kasus validasi 1/180/0/181/kosong/non-digit/45 lama, dan alur state folder yang kamu periksa beserta caranya. Pisahkan dengan jelas: terverifikasi dari kode/hitungan, terverifikasi compile/lint, dan belum terverifikasi di perangkat.
- Tinjau diff untuk memastikan tidak ada redesign UI umum yang menyelundup.
- Jangan menyatakan font terlihat bagus, fill terpotong benar, kurva seek terasa pas, atau tidak ada regresi perangkat sebelum Veo mencobanya di Redmi Note 11.

TES PERANGKAT UNTUK VEO

Sertakan checklist singkat ini di laporan akhir:

1. Buka Beranda, Folder, Playlist, dialog, dan Kustomisasi: judul/tombol Manrope, isi/nama file Inter, tidak ada teks terpotong baru.
2. Putar video: judul player Inter; waktu, speed, persentase, dan indikator seek tidak bergoyang saat angka berubah.
3. Video 16:9 di landscape dan portrait: fit menampilkan seluruh gambar; fill memenuhi layar dengan crop tengah tanpa distorsi; ketuk lagi kembali fit.
4. Ganti rasio saat berjalan dan saat jeda: posisi, suara, dan status putar tidak berubah.
5. Rotasi dan pindah video dalam sesi yang sama: mode tetap; keluar lalu buka player lagi: kembali fit.
6. Kunci player ketika LOCK di bawah dan ketika LOCK dipindah ke kanan atas: LOCK tidak bergeser dan rasio tidak bisa diketuk.
7. Default bawah Kunci | Kecepatan | tengah | Screenshot | Rotasi. Tukar tombol kiri bawah dan kanan bawah satu per satu, termasuk Kecepatan/Rotasi, restart aplikasi, lalu pastikan semuanya bertahan tepat satu kali.
8. Kontrol sembunyi: ketuk, double-tap, tahan, dan drag dari pita atas serta bawah. Kontrol tampil: ketuk/double-tap ruang kosong tetap bekerja, drag biasa dari pita itu tidak menjadi gesture dan tidak berubah jadi ketukan saat dilepas; tombol dan seekbar tetap normal.
9. Pada episode sekitar 24 menit, coba gesekan seek kecil, menengah, dan lebar di portrait/landscape: koreksi kecil terasa sekali jalan, tidak melonjak liar, dan pratinjau stabil.
10. Durasi double-tap hanya 5/10/15/30 + Kustom. Coba 1, 45, 180, 0, 181, kosong, huruf/desimal, dan nilai maju berbeda dari mundur; restart lalu periksa label serta lompatannya.
11. Buka folder dari tab Folder: tab tetap Folder. Tutup lewat header dan tombol kembali sistem; keduanya kembali ke grid folder. Coba refresh, urutan, seleksi, putar video, lalu pindah tab Video dan kembali.

LAPORAN AKHIR

Laporkan ringkas tetapi lengkap:

- Branch dan commit awal.
- Isi revisi `AGENTS.md` repo, serta konflik atau kebasian `README.md`/`SETUP.md` yang hanya dicatat.
- File yang diubah/ditambah.
- Sumber resmi, versi, ukuran, SHA-256, axes/weight, dan lisensi kedua font.
- Pemetaan peran font dan pengecualian metrik bila ada.
- Konstanta Media3 yang dipakai untuk FILL dan bukti bahwa itu crop tanpa distorsi.
- Hasil kasus layout/JSON dan bukti pertukaran bawah tidak dikembalikan sanitasi.
- Matriks area atas/bawah saat kontrol tampil dan sembunyi.
- Planning drag-seek: URL referensi, fakta tiap sumber, tabel kandidat sebelum/sesudah, rumus terpilih, dan alasan pemilihannya.
- Validasi durasi kustom serta nasib nilai lama 45.
- Alur state tab Folder, tombol kembali, refresh, seleksi, dan antrean player.
- Tegaskan redesign UI umum tidak dikerjakan dan menunggu update berikutnya.
- Perintah verifikasi yang benar-benar dijalankan beserta hasilnya; yang tidak dijalankan disebut tidak dijalankan.
- Hal yang masih menunggu tes Redmi Note 11.
- Tegaskan tidak ada commit/push/merge/release, folder di luar repo dan bahan signing tidak dibuka atau disentuh, dan tidak ada password/rahasia yang diakses.
