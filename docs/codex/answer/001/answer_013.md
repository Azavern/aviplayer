**Titik aman 1.7.0** sudah dipush tanpa force-push di [`9377a1b`](https://github.com/Azavern/aviplayer/commit/9377a1b11be9540743a46343d4cfb61fbf1c65f4). Working tree bersih sesudah push. Commit itu masih menjadi HEAD dan `origin/main`.

**Versi lokal 2.0.0 (`versionCode` 5).** Detail playlist kosong dan berisi serta pemilih Video/Folder sudah diimplementasikan. Pilihan bertahan lintas tab dan folder, badge menunjukkan jumlah kemunculan, dan penambahan mengikuti urutan centang. Abaikan duplikat hanya melepas duplikat dari pilihan. Hapus satu atau semua kemunculan berlaku pada entri playlist. Pemilih menutup setelah transaksi berhasil.

Audit kode dan diff terhadap checklist brief selesai. Navbar memakai permukaan tembus pandang sebagai fallback blur. `git diff --check` dan satu kali `assembleProfile` dengan R8 lulus. Build dan tes APK release masih menunggu.

**12 file lokal, belum di-stage** — `UI.md`, `app/build.gradle.kts`, `strings.xml`, `PlaylistEntryDao.kt`, `PlaylistRepository.kt`, `HomeUiState.kt`, `HomeViewModel.kt`, `HomeScreen.kt`, `PlaylistDetailScreen.kt`, `SearchBar.kt`, serta dua file baru `PlaylistVideoPickerState.kt` dan `PlaylistVideoPickerScreen.kt`.

### Checklist APK release

1. Buka playlist kosong dan berisi, termasuk nama panjang. Cek tombol Tambah Video, Putar Semua, Back, dan batal.
2. Cari dan urutkan video, pindah Video/Folder, tekan lama folder, lalu pilih/lepas semua. Pastikan pilihan bertahan dan mini-player tersembunyi.
3. Coba duplikat sebagian dan seluruhnya. Pastikan **Abaikan** mempertahankan pilihan lain dan **Tambah** menyimpan urutan centang.
4. Campur video anggota dan nonanggota untuk memastikan Hapus nonaktif. Uji hapus satu dan semua kemunculan, cek badge, lalu buka ulang playlist dan pastikan file asli masih bisa diputar.