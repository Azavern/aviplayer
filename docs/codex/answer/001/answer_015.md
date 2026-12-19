**A2 siap untuk tes gabungan A1+A2 di Redmi Note 11.** Saya mengikuti lingkup brief terbaru. A2 menambahkan preferensi trek **video → folder asal → global → bawaan file**, cakupan simpan di pemilih, serta halaman **Kustomisasi → Trek Audio**. Auto melewati lapisan yang lebih umum, dan toggle mati mempertahankan preferensi tersimpan. A1 tetap tercatat **belum diuji di Redmi**. A3 belum dimulai. Semua perubahan masih lokal.

### APK dan fixture

- [Profile baseline 2.0.0 · code 5](../../../../app/build/outputs/apk/fixtures/aviplayer-2.0.0-code5-041af78-profile-baseline.apk)
- [Profile A1 2.1.0 · code 6](../../../../app/build/outputs/apk/fixtures/aviplayer-2.1.0-code6-profile-a1.apk)
- [Profile A2 2.2.0 · code 7](../../../../app/build/outputs/apk/profile/app-profile.apk)

Ketiga APK memakai package dan sertifikat yang sama. [Folder fixture lokal](<TEMP>/AviPlayer-A1-A2-media-fixtures) berada di luar repo. FFprobe mengonfirmasi `multi-1.mkv` dan `multi-2.mkv` masing-masing berisi Jepang **440 Hz** dan Inggris **880 Hz**. `satu-trek.mkv` hanya berisi Inggris **880 Hz**, dan `tanpa-audio.mkv` tidak memiliki trek audio.

### Verifikasi dan cakupan

`assembleDebug`, `assembleProfile` dengan R8, `lintDebug`, dan `git diff --check` lulus. Lint mencatat **25 peringatan, 0 error**. Dua belas skenario resolver lulus pada kelas Kotlin hasil build. SQL migrasi Room **2→3** hasil generator juga lulus di SQLite in-memory: tabel baru ditambahkan dan data contoh playlist serta resume tetap terbaca.

A2 menambahkan model, DAO, entitas, repository, dan resolver Trek Audio, halaman pengaturan, serta [skema Room 3](../../../../app/schemas/com.azavern.aviplayer.data.db.AppDatabase/3.json). Perubahan yang berbagi file dengan A1 ada di manager, state dan pemilih player, string, versi build, serta `UI.md`. [Ledger planning](../../../plan/PLANNING-road_to_3.0.0.md) mencatat hasil verifikasi dan penundaan tes A1.

### Checklist Redmi

1. Pasang baseline **2.0.0**, buat playlist, simpan posisi di tengah video, dan ubah satu pengaturan. Timpa langsung dengan **2.2.0 tanpa uninstall**. Pastikan ketiganya tetap ada.
2. Buka **⋮ → Trek Audio** pada `multi-1.mkv`. Ganti nada saat play dan pause, lalu ulangi dengan mute dan speed 1,5×. Periksa posisi dan status putar tetap. Coba LOCK, video satu trek, dan video tanpa audio.
3. Simpan Inggris dengan cakupan **Folder ini**. Buka `multi-2.mkv` dari playlist dan pastikan terdengar Inggris. Simpan Jepang dengan cakupan **File ini** pada video kedua. Buka ulang keduanya dan pastikan hanya video kedua yang memakai Jepang.
4. Atur bahasa global dari **Kustomisasi → Trek Audio**. Uji **Auto** pada File dan Folder, matikan lalu nyalakan kembali toggle, lalu hapus preferensi folder dan reset preferensi video. Pastikan Auto memakai bawaan file, sedangkan hapus atau reset membuka kembali lapisan berikutnya.

Upgrade dan perilaku pemutaran masih menunggu tes Redmi. Fixture yang dibuat berisi AAC, jadi pembuktian pemulihan decoder satu kali masih memerlukan sampel dengan trek yang bisa dipilih tetapi gagal saat diputar. Saya berhenti di A2 dan menunggu hasil tes.