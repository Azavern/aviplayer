**Beranda sudah dipush ke `origin/main`** pada commit [`256e72e16b8ce4c6907f94e2937327f9eae6053e`](https://github.com/Azavern/aviplayer/commit/256e72e16b8ce4c6907f94e2937327f9eae6053e). Pemeriksaan diff bersih dari rahasia, kredensial, dan path lokal absolut. Working tree terverifikasi bersih sesudah push.

Tombol `^` sekarang ikut turun ke margin bawah saat navbar dan mini-player turun, lalu naik kembali bersama bilah. Geser kanan di detail folder mengikuti jari: daftar video bergeser dan memudar, sementara grid di belakangnya muncul. Tarikan pendek atau batal mengembalikan detail dengan animasi. Grid memakai lapisan warna yang menipis sebagai fallback blur untuk menghindari biaya render blur layar penuh selama gestur. [Dokumentasi lapisan grafis Compose](https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/GraphicsLayerScope)

### Checkpoint Folder

Daftar Folder kini punya pilihan **1, 2, atau 4 kolom**. Pilihan disimpan dan bisa direset ke **4 kolom**, sesuai brief terbaru yang menggantikan bawaan 2 kolom di PRD. Tekan lama kartu untuk melihat nama lengkap, jumlah video, dan lokasi folder. Perubahan Folder dan build profile masih lokal di `main`, dengan index Git kosong.

**APK dan verifikasi.** `assembleDebug`, `assembleProfile`, `lintDebug`, dan `git diff --check` lulus. Lint mencatat 0 error dan 25 warning lama. Ketujuh kasus uji JVM untuk pilihan kolom dan nilai fallback juga lulus.

- [APK profile, 10,3 MB](../../../../app/build/outputs/apk/profile/app-profile.apk) — `debuggable=false`, `profileable=true`, R8 dan penyusutan resource aktif. Application ID, versi, dan sertifikat cocok dengan debug. Gradle mengemas dua pustaka native apa adanya setelah tahap strip memberi peringatan.
- [APK debug, 82,0 MB](../../../../app/build/outputs/apk/debug/app-debug.apk)

**File lokal yang berubah.** `HomeScreen.kt`, `HomeUiState.kt`, `HomeViewModel.kt`, `FolderGridScreen.kt`, `FolderGridItem.kt`, `ShimmerItem.kt`, `FolderGridLayout.kt` (baru), `SettingsRepository.kt`, `PreferenceDataSource.kt`, `Constants.kt`, `strings.xml`, `app/build.gradle.kts`, `UI.md`, dan `SETUP.md`.

### Checklist Redmi Note 11

1. Pasang APK profile di atas debug. Buka aplikasi, pastikan data lama masih ada, lalu putar satu video dan kembali ke Beranda.
2. Gulir daftar panjang sampai `^` muncul. Pastikan tombol ikut turun dan naik bersama bilah, dengan dan tanpa mini-player. Buka keyboard dan masuk mode pilih untuk memeriksa bahwa tombol menyingkir.
3. Buka folder dan tarik perlahan ke kanan. Tahan di tengah, balikkan arah, lalu lepas. Ulangi dengan tarikan pendek dan tarikan panjang. Coba juga tombol Tutup dan Kembali sistem. Bandingkan kelancaran APK profile dan debug pada folder yang sama.
4. Coba 1, 2, dan 4 kolom dari tengah daftar. Tutup paksa dan buka ulang untuk memeriksa pilihan tersimpan, lalu reset ke 4 kolom. Pastikan item terakhir bisa ditekan.
5. Dengan font besar, tekan lama folder bernama panjang atau dua folder bernama sama. Cocokkan nama, jumlah, dan lokasinya. Ketuk biasa untuk memastikan folder yang benar terbuka.

Saya berhenti di checkpoint ini dan menunggu hasil tes Redmi Note 11.