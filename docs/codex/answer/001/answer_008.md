**[APK profile gabungan terbaru](../../../../app/build/outputs/apk/profile/app-profile.apk)** siap untuk tes Redmi Note 11. APK ini memuat checkpoint panel player dan slider serta kelompok baru menu titik tiga video. [APK debug](../../../../app/build/outputs/apk/debug/app-debug.apk)

Menu video menyorot baris yang sedang dibuka dan memilih posisi di atas atau di bawah tombol sesuai ruang yang tersedia. Semua enam aksi memakai ikon. **Putar** tampil sebagai aksi utama, sedangkan **Hapus** dipisahkan dan tetap membuka konfirmasi file. Menu bisa digulir saat ruang terbatas. [Referensi Popup Compose](https://developer.android.com/reference/kotlin/androidx/compose/ui/window/PopupPositionProvider)

### Batas perubahan

- **Panel player dan slider saja** — `TitleDisplay.kt`, `PlayerSettingsMenu.kt`, `SettingsSlider.kt`, `AudioEditor.kt`, `TitleStyleEditor.kt`.
- **Menu video saja** — `VideoListItem.kt`, `VideoListScreen.kt`, `VideoItemMenu.kt` (baru).
- **Disentuh keduanya** — `UI.md` dan `strings.xml`, di bagian terpisah. Saya verifikasi bahwa setelah dua suntingan menu dikeluarkan dari perbandingan, ketujuh file panel dan slider identik dengan checkpoint sebelumnya.

Kedua kelompok masih lokal di `main`. Index Git kosong, `HEAD` masih `685f34a`, dan minify `release` tetap `false`.

### Verifikasi

`assembleDebug`, `assembleProfile`, `lintDebug`, dan `git diff --check` lulus. Lint mencatat **0 error dan 25 peringatan lama**. Tujuh kasus uji JVM untuk posisi menu lulus. Pemeriksaan sumber juga mengonfirmasi urutan enam aksi, jalur konfirmasi Hapus, dan rentang slider. APK profile terverifikasi `debuggable=false`, dengan profiling shell aktif serta application ID dan sertifikat yang cocok dengan debug.

### Checklist gabungan Redmi Note 11

1. **Panel player** — buka titik tiga di portrait dan landscape. Ketuk dan seret Volume serta Kecerahan sampai kedua ujung. Coba keempat mode, lalu tutup panel lewat ketukan di luar dan tombol Kembali.
2. **Slider pengaturan** — cek ukuran judul 10–22 sp dengan langkah 0,5 sp. Uji kedua kanal Audio pada 0 dan 100, lalu matikan satu kanal dan pastikan slidernya nonaktif.
3. **Posisi menu video** — buka menu pada baris atas, tengah, dan terakhir di tab Video serta di dalam folder. Ulangi dengan mini-player tampil. Pastikan semua aksi terjangkau dan sorotan hilang saat menu ditutup.
4. **Aksi dan aksesibilitas** — coba keenam aksi. Untuk Hapus, cocokkan nama file pada konfirmasi, lalu pilih **Batal**. Ulangi dengan font besar dan tema gelap atau aksen kustom. Jika memakai TalkBack, cek nama tombol menu, aksi, dan slider.

Saya berhenti di sini dan menunggu hasil tes kedua checkpoint.