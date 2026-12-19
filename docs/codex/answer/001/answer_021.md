B2, C, dan D sudah **commit + push ke `main`**. HEAD dan `origin/main` cocok, working tree bersih.

| Fase | Commit | Pemeriksaan |
|---|---|---|
| B2 · 2.5.0 / 11 | `2b9b91d14c529a711a1ff974e1a51b7d3a8cd1ea` | Debug, lint, profile lulus · 28 warning |
| C · 2.6.0 / 12 | `dabfcce44f9730d71e958d14802e01b57ff84e5d` | Debug, lint, profile, uji JVM A–B lulus · 28 warning |
| D · 2.7.0 / 13 | `1f07e8ed861723b474dabe893fbbecd13bea18e2` | Debug, lint, profile, regresi JVM lulus · 29 warning |

`git diff --check` lulus setiap fase. Lint D sempat crash internal, lalu lulus setelah seluruh pemeriksaan diulang dari sumber final.

Ketiga APK sudah diverifikasi versi dan sertifikatnya. Pasang berurutan atau langsung D yang mencakup semua fase.

- [aviplayer-2.5.0-code11-profile-b2.apk](../../../../app/build/checkpoints/apk/aviplayer-2.5.0-code11-profile-b2.apk)
- [aviplayer-2.6.0-code12-profile-c-ab-repeat.apk](../../../../app/build/checkpoints/apk/aviplayer-2.6.0-code12-profile-c-ab-repeat.apk)
- [aviplayer-2.7.0-code13-profile-d-pip.apk](../../../../app/build/checkpoints/apk/aviplayer-2.7.0-code13-profile-d-pip.apk)

APK B2/C dibangun ulang dari commit masing-masing setelah build berikutnya menghapus salinan awal. Direktori checkpoint sekarang menyimpan ketiganya.

D memakai kontrol PiP native dan sesi ViewModel retained. Delta APK C→D **+18.928 byte**, tanpa tambahan dependency atau izin. Warning tambahan D berupa saran PiP tentang auto-enter dan `sourceRectHint`; kedua API sudah dipanggil dengan kondisi runtime.

Checklist Redmi:

1. **Upgrade** tanpa uninstall. Cek playlist, resume, preferensi audio, dan subtitle.
2. **B2** coba satu kandidat persis, banyak kandidat, suffix saja, manual/Nonaktif tersimpan, serta hapus izin folder. Cek riwayat tidak tersedia dan tidak ada duplikasi.
3. **C** coba A saja, B ≤ A, ubah/hapus titik, empat mode putar, B dekat akhir, pause, 2×, dan hold-speed. Seek keluar harus mematikan loop; Next/Prev membuang rentang item lama.
4. **D** coba tombol PiP saat play/pause. Toggle otomatis bawaan mati; saat aktif, Home hanya otomatis masuk PiP ketika bermain.
5. **Gabungan** uji PiP dengan subtitle, trek nonbawaan, A–B, mute, speed, LOCK, rotasi, dan FIT/FILL. Cek popup tertutup dan satu sesi tetap berjalan.
6. Coba kembali penuh, resize, izin PiP ditolak, X, layar mati, panggilan, headset, dan membuka video lain dari Beranda. Cek backsound serta resume.

[Ledger lokal](../../../plan/PLANNING-road_to_3.0.0.md) menandai **ketiga fase menunggu tes Redmi**. Tanpa emulator, tag, atau release.