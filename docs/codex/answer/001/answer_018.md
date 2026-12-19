**B1 2.4.0 (`versionCode` 9) siap dites di Redmi.** Pasang [APK profile B1](../../../../app/build/outputs/apk/profile/app-profile.apk) langsung di atas A3 tanpa uninstall. Package dan sertifikatnya cocok dengan [APK profile A3](../../../../app/build/outputs/apk/fixtures/aviplayer-2.3.0-code8-profile-a3.apk).

Menu **⋮ → Subtitle** menerima SRT dan VTT UTF-8, termasuk BOM. File aktif atau pilihan **Nonaktif** diingat per video. File yang gagal dibuka tidak mengganti pilihan sebelumnya. Perubahan mencakup popup player, pemilih dokumen Android, parser dan tampilan subtitle, migrasi aditif Room 3→4 beserta [skema Room 4](../../../../app/schemas/com.azavern.aviplayer.data.db.AppDatabase/4.json), string, versi, dan [UI.md](../../../../UI.md). B1 mengikuti brief terbaru yang menggantikan penundaan subtitle di PRD dan blueprint lama.

**Verifikasi.** `assembleDebug`, `lintDebug`, `assembleProfile` dengan R8, dan `git diff --check` lulus. Uji validator, SQL migrasi dengan data contoh, dan regresi hitungan ketukan popup juga lulus. Lint mencatat 0 error dan 28 peringatan. Satu peringatan baru menyarankan `String.toUri()` sebagai pengganti `Uri.parse()`. Emulator sudah berhenti. Upgrade aktual serta perilaku pemutar masih menunggu tes Redmi.

**Checklist Redmi Note 11**

1. Pasang B1 di atas A3. Pastikan playlist, posisi resume, dan preferensi trek audio masih ada.
2. Buka video minimal 15 detik. Pilih [contoh SRT ber-BOM](../../../../app/build/outputs/test-fixtures/subtitle-b1/contoh-b1.srt), lalu [contoh VTT ber-BOM](../../../../app/build/outputs/test-fixtures/subtitle-b1/contoh-b1.vtt). Ganti saat video berjalan dan saat dijeda. Cek posisi, play/pause, antrean, mode putar, mute, speed, dan trek audio.
3. Tutup dan buka ulang aplikasi. Pastikan file teringat hanya di video itu. Ulangi setelah memilih **Nonaktif**.
4. Saat subtitle valid aktif, pilih [contoh SRT rusak](../../../../app/build/outputs/test-fixtures/subtitle-b1/rusak-b1.srt). Pastikan pesan muncul dan pilihan lama tetap aktif. Pindahkan atau hapus file yang sedang dipilih, lalu buka ulang video. Pesan harus jelas dan video tetap bisa diputar.
5. Cek subtitle saat seekbar tampil, di portrait dan landscape, FIT dan FILL, serta dengan font sistem besar. Pastikan LOCK mencegah popup dibuka.

[Planning lokal](../../../plan/PLANNING-road_to_3.0.0.md) mengusulkan **G1 durasi playlist biasa**, lalu **G2 Today**, setelah backsound kustom dan sebelum kandidat 2.x.x final. Keputusan terbuka tinggal posisi kedua checkpoint dan pilihan cepat durasi. Deteksi subtitle di folder berizin tetap di B2.

Perubahan B1 masih lokal di `main`, tanpa commit atau push. Saya menunggu hasil tes Redmi.