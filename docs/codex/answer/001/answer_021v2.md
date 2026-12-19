Sudah dicek juga di **Beranda, AMV, Story WA, dan seluruh pustaka**. Perbaikan **2.7.1 (`versionCode` 14)** sudah ter-push sebagai `15e2908387f74c4c3d5cb081b525fbf393dfe79f`. HEAD dan `origin/main` cocok, working tree bersih.

Bukti ADB menunjukkan:

| Cakupan | Video | Ditambahkan kosong |
|---|---:|---:|
| Seluruh pustaka | 1.109 | 1.101 |
| AMV Anime | 124 | 124 |
| Story WhatsApp | 136 | 136 |
| File Anime | 62 | 58 |

Semua video tersebut memiliki tanggal **Diubah**. Comparator lama mereproduksi tujuh posisi teratas screenshot AviPlayer persis. Penyebab yang terbukti adalah tanggal Ditambahkan kosong lalu seri diurutkan menurut nama. Dugaan tanggal baru akibat reindeks belum terbukti.

Sorting Waktu sekarang memakai `dateModified`, fallback `dateAdded`, lalu nama dan lokasi sebagai pemutus seri. Dialog info menampilkan **Ditambahkan** dan **Diubah**, termasuk detik.

Tujuh file berubah — `VideoItem.kt`, `FileScannerDataSource.kt`, `VideoRepository.kt`, `VideoFileDialogs.kt`, `strings.xml`, `app/build.gradle.kts`, dan `UI.md`.

Build debug, lint **0 error/29 warning**, profile R8, uji comparator termasuk regresi nama/ukuran/durasi, dan `git diff --check` lulus.

[aviplayer-2.7.1-code14-profile-sort-date.apk](../../../../app/build/checkpoints/apk/aviplayer-2.7.1-code14-profile-sort-date.apk)

Untuk tes Redmi:

1. Pasang di atas 2.7.0, refresh Beranda, lalu pilih **Waktu menurun**.
2. Cek File Anime, AMV Anime, dan Story WhatsApp. Buka info file lama untuk melihat kedua tanggal.
3. Coba Waktu menaik serta sort nama/ukuran/durasi.

Ledger sudah diperbarui. Tes tampilan dan urutan APK baru menunggu Veo.