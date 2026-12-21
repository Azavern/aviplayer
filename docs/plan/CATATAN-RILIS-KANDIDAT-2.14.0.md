# AviPlayer 2.14.0 — kandidat release

**Versi:** 2.14.0 · **versionCode:** 22. Ringkasan perubahan sejak rilis 2.0.0.

Kandidat 2.13.1 telah dinyatakan lulus menyeluruh oleh Veo di Redmi Note 11 Android 12/MIUI, termasuk font besar, semua tema, dan restart proses. Kandidat 2.14.0 mempertahankan perilaku tersebut; perubahan checkpoint ini hanya versi dan dokumentasi.

## Pemutar dan audio

- **Trek audio berlapis.** Pilihan per video, folder asal, bahasa global, lalu trek bawaan file. Auto tersedia, lapisan dapat dinonaktifkan tanpa menghapus preferensi, dan pengaturan Trek Audio menyediakan cakupan serta pengelolaan pilihan tersimpan. Pergantian trek menjaga posisi dan keadaan pemutaran.
- **Subtitle manual dan folder terotorisasi.** SRT/VTT dapat dipilih manual dan diingat per video bersama riwayat file, pilihan aktif, serta Nonaktif. Folder yang diberi izin baca persisten dapat mendeteksi kandidat dengan nama dasar sama atau suffix bahasa; hanya isi langsung folder, tanpa pemindaian seluruh penyimpanan. Kandidat ambigu tidak diaktifkan paksa, pilihan tersimpan tetap diutamakan. Latar transparan dan pengaturan outline tiga pilihan membantu keterbacaan; file hilang/rusak ditangani. ASS/SSA belum termasuk.
- **A–B repeat.** Tetapkan, ubah, atau hapus batas pengulangan dengan penanda seekbar. Rentang berlaku per item/sesi, tidak disimpan permanen; seek manual ke luar rentang mematikan loop.
- **Gambar dalam gambar (PiP).** Tombol eksplisit, play/pause, kembali ke pemutar penuh, serta toggle otomatis saat Home yang awalnya nonaktif. Jika otomatis PiP dan audio latar sama-sama aktif, Home memprioritaskan PiP.
- **Playback latar berupa audio.** Lanjutkan secara eksplisit atau gunakan toggle otomatis yang awalnya nonaktif. Permukaan dan renderer video dilepas/dinonaktifkan saat latar; notifikasi mengendalikan sesi yang sama. Stop dan menghapus aplikasi dari recent menghentikan sesi. Seek notifikasi dengan mengetuk titik waktu dipertahankan. LOCK tetap membatasi seek/prev/next, sementara play/pause, buka kembali, dan Stop tersedia.
- **Pengaturan Umum dan intervensi telepon.** Bagian Abaikan Intervensi memiliki toggle Telepon, bawaan aktif. Saat dimatikan, panggilan yang terdeteksi menjeda pemutaran dan melanjutkan setelah selesai; pause manual selama panggilan membatalkan lanjut otomatis, dan video yang sudah pause tetap pause. Perilaku musik aplikasi lain dan headset dipertahankan.
- **Popup pemutar baru.** Volume, kecerahan, empat mode putar, audio latar, PiP, trek audio, subtitle, dan A–B tersusun satu kolom di portrait atau dua kolom di landscape. Kolom kanan landscape dapat dilipat dan pilihannya diingat. Warna mengikuti tema. Stack popup, Back, ketukan luar 1/2/3 kali, serta LOCK tetap bekerja bersama.
- **Backsound dari file/folder.** Pilih Bawaan, File, atau Folder melalui akses baca Android. MP3/AAC/M4A/WAV diproses secara streaming dengan buffer terbatas, tanpa mendekode lagu panjang seluruhnya ke memori. Folder hanya isi langsung, urutan nama stabil, satu file dapat loop sendiri, dan akhir folder kembali ke awal. Posisi lanjut selama sesi aplikasi, mulai ulang setelah proses mati. Backsound tetap diam selama sesi video hidup, termasuk pause, PiP, dan audio latar. Crossfade antarlagu kustom belum termasuk.

## Pustaka, folder, dan playlist

- **Sort Waktu dan informasi tanggal.** Urutan memakai tanggal file Diubah, dengan fallback Ditambahkan bila tidak tersedia. Dialog informasi menampilkan keduanya dengan label jelas; urutan lain dipertahankan.
- **Grid folder dan ikon.** Pilihan 1/2/3/4 kolom tersimpan; ikon proporsional dengan bentuk berlapis dan gradasi warna tema. Ruang nama/metadata diselaraskan pada grid agar kartu sejajar.
- **Durasi playlist biasa.** Playlist dapat permanen, memakai preset 1/3/7/30 hari, atau tanggal/jam custom. Mengubah nama saja mempertahankan waktu kedaluwarsa yang sudah ada.
- **Today.** Playlist harian memakai DATE_ADDED valid pada hari lokal; tanggal kosong tidak dianggap baru. Tersedia pemulihan, pengeluaran otomatis video selesai, dan penyimpanan salinan playlist. Menghapus referensi playlist tidak menghapus video asli.
- **Dialog playlist dan UI Today.** Dialog buat/edit serta pemilih tanggal/jam dirapikan, termasuk font besar dan warna tema. Membuat playlist dari FAB langsung membuka selector video. Konfirmasi duplikat menyediakan Abaikan video duplikat atau Tambah duplikat. Today · Opsi berupa teks dengan chevron dan Info berupa ikon; keduanya hanya muncul di detail Today, sehingga daftar playlist kosong tetap bersih.
- **Judul panjang dan heading detail.** Header playlist menempatkan aksi pada baris terpisah agar judul mendapat ruang; judul panjang dapat bergerak sebagai marquee. Heading brand/refresh/pengaturan dapat disembunyikan khusus di detail folder/playlist melalui Umum, tanpa mengubah heading mode pilih atau selector.
- **Kolase thumbnail playlist.** Maksimal empat thumbnail: satu memenuhi bidang, dua atas–bawah, tiga satu di kiri dan dua bertumpuk di kanan, atau empat dalam grid 2×2.
- **Toleransi geser tepi pemutar.** Geser yang dimulai pada tepi atas/bawah 24dp ditahan untuk mengurangi aksi tak sengaja. Ketukan dan kontrol yang memiliki sentuhan tetap mengikuti perilaku sebelumnya.
- **Thumbnail frame bukan blank.** Pemilih mencoba 1 detik, 5 detik, 10%, lalu 25% durasi, melewati frame datar/hampir hitam. Gambar diperkecil dan di-cache bersama hasil gagal, dengan kunci mengikuti metadata file. Ekstraksi berlangsung di luar thread UI; placeholder tetap tersedia.

## Uji stabilitas sebelum 3.0.0

Kandidat 2.14.0 disiapkan untuk **uji stabilitas selama satu minggu sebelum 3.0.0**. Kelulusan 2.13.1 dan keberhasilan build tidak menyatakan minggu stabilitas telah selesai atau dimulai. Pengamatan dimulai ketika APK release yang dibuat serta ditandatangani Veo sudah terpasang dan Veo memulai pemakaian nyata.

APK profile disediakan untuk verifikasi kandidat. APK release bertanda tangan dibuat Veo sendiri; tag dan GitHub Release menunggu berkas APK release tersedia serta instruksi berikutnya. Selama minggu stabilitas, perbaikan memakai APK privat bertanda Veo dengan versionCode lebih tinggi, tanpa uninstall agar data tetap terjaga. Rilis 3.0.0 menunggu Veo menyatakan pengamatan lulus.

Tes fisik yang tersedia berasal dari Redmi Android 12/MIUI. Android lain, semua codec, dan semua variasi intervensi vendor belum dinyatakan terbukti. AviPlayer tetap untuk video lokal dan offline, tanpa izin INTERNET baru.

## Artefak dan pemeriksaan kandidat

- APK profile: `app/build/checkpoints/apk/aviplayer-2.14.0-code22-profile-kandidat-release.apk` (10.846.907 byte), metadata 2.14.0/code22 terverifikasi, profileable dan tidak debuggable; sertifikat publik sama dengan profile checkpoint sebelumnya.
- `assembleDebug`, `lintDebug`, `assembleProfile`, 355 pemeriksaan regresi bernomor, serta pemeriksaan callback/comparator/A–B/pencocokan subtitle lulus. Lint tetap 0 error/35 warning. Ini pemeriksaan lokal; APK code22 belum mendapat tes perangkat terpisah.
- Perubahan kandidat ini hanya `app/build.gradle.kts`, ledger planning, dan catatan rilis ini. Tidak ada perubahan perilaku baru setelah kelulusan kandidat 2.13.1.
