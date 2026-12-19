**Checkpoint Tema sudah dipush ke `origin/main`** lewat commit [`20e4cdab8d55ed3728c15d2852abe0154774da60`](https://github.com/Azavern/aviplayer/commit/20e4cdab8d55ed3728c15d2852abe0154774da60). Audit 14 file bersih dari temuan rahasia, kredensial, dan path lokal absolut. `HEAD` cocok dengan remote, dan working tree bersih sesudah push.

### Checkpoint Kustomisasi Judul

Pratinjau tetap terlihat di bawah saat kontrol digulir. Pratinjau memakai bar judul player, susunan slot kanan atas saat ini, dan nama video terakhir. Jika riwayat belum menyediakan nama yang aman ditampilkan, editor menandai judulnya sebagai contoh.

Marquee diam selama kontrol disentuh atau picker terbuka, lalu mulai berjalan lagi dari awal setelah pengaturan selesai. Warna judul memakai picker yang sama dengan tab Tema. Kelima kunci preferensi judul tetap dipakai dan sekarang ditulis dalam satu transaksi. [Dokumentasi marquee Compose](https://developer.android.com/reference/kotlin/androidx/compose/foundation/basicMarquee.modifier)

**[APK profile terbaru untuk Redmi Note 11](../../../../app/build/outputs/apk/profile/app-profile.apk)** · [APK debug](../../../../app/build/outputs/apk/debug/app-debug.apk)

`assembleDebug`, `assembleProfile`, `lintDebug`, dan `git diff --check` lulus. Lint mencatat **0 error dan 25 peringatan lama**. Uji JVM lulus untuk rentang dan langkah ukuran, nama video terakhir, serta fallback. ID aplikasi, versi, dan sertifikat APK profile cocok dengan debug. Minify `release` terverifikasi `false`.

**Sepuluh file lokal di `main`** — `TitleStyleEditor.kt`, `CustomizationScreen.kt`, `CustomizationUiState.kt`, `CustomizationViewModel.kt`, `TitleDisplay.kt`, `TitleConfig.kt`, `SettingsRepository.kt`, `PreferenceDataSource.kt`, `strings.xml`, dan `UI.md`. Index Git kosong.

### Checklist Redmi Note 11

1. Putar video bernama panjang beberapa detik, lalu buka **Kustomisasi → Judul**. Cocokkan nama pratinjau dengan judul di player.
2. Aktifkan **1 baris** dan **Teks berjalan**. Tahan lalu geser slider ukuran. Pastikan pratinjau masih terlihat, teks diam selama disentuh, dan mulai bergerak lagi setelah dilepas.
3. Coba 10 dan 22 sp, langkah 0,5 sp, **2 baris**, serta **Teks tebal**. Pilih warna preset lalu coba kotak warna, slider rona, dan HEX valid serta tidak valid.
4. Buka ulang aplikasi dan player untuk memastikan seluruh pilihan tersimpan. Dengan font sistem besar, periksa bahwa kontrol tetap bisa digulir dan pratinjau tetap terlihat.

Saya berhenti di checkpoint ini dan menunggu hasil tes Redmi Note 11.