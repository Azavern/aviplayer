**B2 2.5.0 (`versionCode` 11) siap dites di Redmi.** [APK profile B2](../../../../app/build/outputs/apk/profile/app-profile.apk) memakai package dan sertifikat profile yang sama. Pasang di atas B1 tanpa uninstall.

`assembleDebug`, `lintDebug`, `assembleProfile` dengan R8, uji pencocokan nama di JVM, simulasi migrasi Room 5→6, dan `git diff --check` lulus. Lint mencatat **0 error, 28 peringatan**. Satu peringatan baru menyarankan `String.toUri()`.

Perubahan mencakup 17 file repo berikut, ditambah ledger lokal.

- Data — `AppDatabase.kt`, `SubtitlePreferenceDao.kt`, `SubtitleDocumentEntity.kt`, `SubtitleFolderEntity.kt`, `SubtitleSelection.kt`, `SubtitleRepository.kt`, `SubtitleDocumentSource.kt`, dan skema `6.json`.
- Pencocokan — `SubtitleCandidateMatcher.kt`.
- Player — `PlayerActivity.kt`, `PlayerUiState.kt`, `PlayerViewModel.kt`, `PlayerScreen.kt`, dan `SubtitlePicker.kt`.
- Versi, teks, dan dokumentasi — `app/build.gradle.kts`, `strings.xml`, dan `UI.md`.

Checklist Redmi:

1. Tambahkan folder berisi hanya `episode01.srt`, lalu buka `episode01.mkv` yang belum punya pilihan. Subtitle harus aktif otomatis dan teringat setelah aplikasi dibuka ulang.
2. Coba beberapa kandidat, misalnya `episode02.srt` dan `episode02.id.vtt`. Tidak boleh memilih sendiri atau membuka popup otomatis. Nama persis harus di atas. Kandidat suffix saja juga menunggu pilihan.
3. Simpan **Nonaktif**, lalu buka ulang video dengan kandidat persis. Subtitle harus tetap nonaktif, sementara kandidat tersedia di daftar.
4. Pilih kandidat dari folder, lalu **Hapus izin folder**. Kandidat lain dari folder itu harus hilang, sedangkan pilihan dan riwayatnya bertanda **Tidak tersedia**. Video tetap berjalan.
5. Coba beberapa folder, file rusak, file dipindah, serta file yang sama lewat jalur manual dan deteksi. Cek juga posisi, pause/play, mute, speed, antrean, dan outline setelah pergantian.

[Planning lokal](../../../plan/PLANNING-road_to_3.0.0.md) sudah menempatkan Today paling akhir setelah backsound kustom. Posisi durasi playlist tetap menunggu keputusan terpisah.

Perilaku perangkat menunggu tes Veo. Pekerjaan masih lokal di `main`, tanpa emulator, commit, push, tag, atau release.