Kandidat **2.13.0 (`versionCode` 21)** selesai lokal.

- Dialog buat/edit playlist diperbarui, termasuk popup tanggal/jam terpisah.
- Toleransi geser tepi player **24dp** ditambahkan; jalur ketukan tetap.
- Today mendapat menu Opsi dan dialog Info.
- Ledger ikon, durasi, dan Today ditandai lulus berdasarkan tes Veo.

**Verifikasi:** assembleDebug, lintDebug, assembleProfile, 318 pemeriksaan terfokus/regresi, dan `git diff --check` lulus. Lint **0 error, 32 warning**, tanpa warning baru.

[Unduh APK profile kandidat](../../../../app/build/checkpoints/apk/aviplayer-2.13.0-code21-profile-kandidat-rilis.apk)

Tes Redmi berikutnya:

1. Pasang menimpa tanpa uninstall; pastikan data tetap.
2. Coba buat/edit playlist, semua durasi, custom, Batal, dan pratinjau waktunya.
3. Coba Today → Opsi/Info serta hapus/pulihkan/simpan.
4. Bandingkan geser dan ketukan di tepi player, portrait/landscape, kontrol tampil/tersembunyi.
5. Periksa tema lain dan font besar.

[Audit lengkap dan daftar 12 file berubah](../../../plan/KANDIDAT-RILIS-2X-2.13.0.md).

Belum commit/push. Tanpa emulator, tag, atau release. Kandidat menunggu tes Redmi; minggu stabilitas belum dimulai.