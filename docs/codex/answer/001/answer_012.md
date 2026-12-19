Saya berhenti di checkpoint lokal **1.7.0 (`versionCode` 4)** setelah dua perbaikan. Pemilih playlist belum dimulai.

- **Ganti nama video.** `Video?Baru` disimpan sebagai `VideoBaru` dengan pemberitahuan bahwa simbol tidak valid dibuang. Jika nama hasil penyaringan sama dengan nama lama, aplikasi memberi info tanpa menulis ulang file. Input seperti `???` menampilkan **Gagal** dan file tetap utuh.
- **Detail playlist.** Navbar tersembunyi dan geser antar-tab terkunci. Geser kanan menampilkan daftar playlist di belakang detail, sementara tarikan pendek mengembalikan detail. Tombol kembali di header dan Back sistem sama-sama kembali ke daftar playlist.

Build type `release` kini mengaktifkan minify R8 dan resource shrinking dengan aturan Android teroptimasi. `profile` mewarisi pengaturan itu dan konfigurasi signing tetap sama. [app/build.gradle.kts](../../../../app/build.gradle.kts) · [Panduan R8 Android](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization/)

**File yang diubah kali ini** — `app/build.gradle.kts`, `HomeViewModel.kt`, `HomeScreen.kt`, `FolderExitMotion.kt`, `PlaylistScreen.kt`, `strings.xml`, dan `UI.md`. Bersama `PlaylistDao.kt`, `PlaylistEntryDao.kt`, `PlaylistRepository.kt`, dan `AppModule.kt` dari checkpoint sebelumnya, total **11 file** masih unstaged di `main`.

**Verifikasi** — Diff ditinjau dan `git diff --check` lulus. Gradle, lint, dan pembuatan APK tidak dijalankan. Belum ada commit atau push.

**Sisa pekerjaan** — Selesaikan tampilan detail kosong dan berisi, lalu pemilih khusus Video/Folder dengan pilihan yang bertahan, pilih isi folder lewat tekan-tahan, badge kemunculan, konfirmasi duplikat, hapus satu atau semua kemunculan, dan simpan menurut urutan centang. Setelah itu, jalankan audit checklist akhir brief.

### Tes singkat APK release

1. Coba rename dengan `?` di tengah nama, nama lama ditambah `?`, dan `???`. Periksa toast, nama file, dan ekstensi.
2. Buka playlist kosong dan berisi. Coba geser kiri, tarik kanan pendek, geser kanan sampai keluar, tombol kembali di header, dan Back sistem. Pastikan daftar serta navbar kembali.
3. Uji mulai dingin, buka playlist lama, urutkan satu entri, lalu putar video dan buka ulang aplikasi untuk memastikan data tersimpan pada build dengan R8.