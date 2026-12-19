Checkpoint **2.8.0 / code15** sudah di-commit dan push:
`7161743b9ccb6bb30a7d04ee77ce54f40fe748bb`

`HEAD = origin/main`; working tree bersih. Perubahan mencakup 24 file untuk sesi/layanan audio, lifecycle player, mini-player, preferensi, UI, dan versi.

Verifikasi lulus: `assembleDebug`, `lintDebug` (**0 error, 28 warning**), `assembleProfile` dengan R8, uji terfokus Stop/sort/A–B/subtitle, serta diff-check dan audit rahasia.

APK: [aviplayer-2.8.0-code15-profile-e-audio-latar.apk](../../../../app/build/checkpoints/apk/aviplayer-2.8.0-code15-profile-e-audio-latar.apk)

Ukuran **10.636.483 byte**, bertambah **19.852 byte** dari 2.7.1. Sertifikat cocok. Menggunakan MediaSession Android dan FGS tanpa dependency baru.

Checklist gabungan Redmi:

1. Pasang tanpa uninstall; periksa playlist, resume, dan pengaturan.
2. Cek Waktu naik/turun di Beranda, File Anime, AMV, dan Story WA; cocokkan dengan tanggal **Diubah** pada info file.
3. Coba **Lanjutkan sebagai audio** saat play dan pause, matikan layar beberapa menit, lalu kembali lewat notifikasi/mini-player. Periksa gambar, posisi, antrean, speed, mute, trek, dan subtitle.
4. Uji empat kombinasi toggle otomatis. Saat keduanya aktif, Home harus mengutamakan PiP. Coba PiP dilarang serta ditutup saat play/pause.
5. Uji kontrol notifikasi. Saat LOCK, play/pause, buka kembali, dan Stop boleh; prev/next/seek terkunci.
6. Uji empat mode putar, A–B, Next/Prev, serta video selesai.
7. Uji headset/Bluetooth, panggilan, musik aplikasi lain, dan hemat baterai. Backsound aplikasi harus tetap diam selama sesi video.
8. Stop dan swipe recent harus menghentikan audio serta menghapus notifikasi.

Ledger lokal diperbarui: **sort 2.7.1 dan E tetap menunggu tes Redmi**, termasuk pembuktian pengambilalihan audio setelah PiP ditutup di MIUI.