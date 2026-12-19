Lanjutkan checkpoint A3 AviPlayer saja: host switching popup player. A1+A2 sudah saya pakai dan aman di Redmi, lalu ter-commit dan ter-push ke `main` sebagai `b0e17ee7e65b042ec47ebe49cf3710c091f31c4e`. Mulai dari commit itu, verifikasi branch, HEAD, `origin/main`, dan working tree sebelum mengubah apa pun. Bila titik awalnya tidak cocok atau ada perubahan lokal yang tidak jelas, berhenti dan laporkan.

Baca `docs/plan/PLANNING-road_to_3.0.0.md`, terutama bagian “Pengendali stack popup player” dan baris A3. Perbarui ledger lokalnya: A1/A2 sudah dites aman oleh saya dan ter-push sebagai commit di atas, A3 sedang dikerjakan. Dokumen planning tetap lokal dan tidak ikut commit.

Alokasikan versi internal berikutnya sebelum APK dibuat: **2.3.0 (`versionCode` 8)**. Catat di ledger.

## Lingkup A3

Bangun satu host popup modal milik player yang bisa dipakai ulang nanti oleh subtitle dan A–B. Buktikan kontraknya lewat alur yang sudah ada: **panel titik tiga → Trek Audio**.

- Host menyimpan riwayat/stack popup, tetapi hanya popup teratas yang terlihat. Membuka Trek Audio menggantikan permukaan panel titik tiga, bukan menumpuk dua popup secara visual.
- Perilaku pemilih trek A2 jangan diubah: cakupan File ini/Folder ini/Global, Auto, batas trek tanpa kode bahasa, preferensi berlapis, dan hasil pemilihan trek tetap sama. A3 hanya mengubah wadah dan navigasi popupnya.
- Kontrol di dalam popup tetap bisa dipakai. Fokus aksesibilitas kembali ke pemicu yang sesuai saat mundur atau menutup.
- Selama popup terlihat atau sedang bertransisi, lapisan modal menelan ketukan dan gestur di luar popup. Sentuhan latar tidak boleh bocor menjadi seek, double-tap, pause, tampil/sembunyi kontrol, atau gestur player lain.
- Drag dan multi-touch di luar popup tidak dihitung sebagai ketukan dan tetap tidak diteruskan ke player.
- Tunda auto-hide kontrol selama popup tampil.

## Ketukan luar dan Back

Hitung ketukan luar yang sah dalam jendela antarketukan yang konsisten, mendekati timeout double-tap sistem.

- Jangan menjalankan hasil satu atau dua ketukan sebelum jendela habis, karena ketukan berikutnya mungkin masih datang.
- Ketukan ketiga yang sah langsung mengunci hasil. Ketukan keempat dan seterusnya dalam rangkaian yang sama dikonsumsi dan tidak memicu aksi player.
- Batalkan hitungan dan aksi tertunda bila Back dipakai, tujuan popup berubah, item video berganti, atau lifecycle meninggalkan player.

Hasilnya:

1. **Satu ketukan luar:** mundur satu tingkat. Dari Trek Audio kembali ke panel titik tiga. Bila hanya popup awal yang terbuka, tutup popup itu.
2. **Dua ketukan luar:** tutup seluruh stack. Visibilitas kontrol dan status play/pause jangan berubah.
3. **Tiga ketukan luar:** jalankan berurutan, bukan bersamaan:
   - tutup seluruh stack;
   - tunggu transisi penutupan benar-benar selesai;
   - sembunyikan kontrol/UI;
   - tunggu transisi penyembunyian benar-benar selesai;
   - lanjutkan video hanya bila saat itu masih pause dan item/sesinya masih sama.

   Gunakan penyelesaian animasi aktual, termasuk bila durasinya nol. Jangan memakai deret delay tetap. Bila video sudah berjalan, biarkan tetap berjalan tanpa pause-play ulang.

Back menuruni stack satu tingkat. Pada popup awal, Back menutupnya. Bila tidak ada popup, Back mempertahankan perilaku lama keluar dari player.

LOCK mencegah popup dibuka. PiP belum dibangun di A3; jangan mengimplementasikannya. Cukup pastikan kontrak host punya jalur bersih untuk menutup stack dan membatalkan aksi tertunda sebelum lifecycle meninggalkan player, lalu catat pengujian PiP sebagai regresi wajib tahap D. Stack tidak dipulihkan sesudah lifecycle meninggalkan player.

## Verifikasi dan berhenti

Jalankan `assembleDebug`, `lintDebug`, `assembleProfile` dengan R8, tes terfokus yang tersedia, dan `git diff --check`. Perbarui `UI.md` hanya untuk perilaku popup yang benar-benar berubah.

Sediakan APK profile 2.3.0 code 8 yang bisa dipasang menimpa A2 2.2.0 tanpa uninstall, lalu beri checklist Redmi yang konkret untuk:

- titik tiga → Trek Audio, lalu satu ketukan luar kembali ke panel;
- satu ketukan luar pada panel awal menutup panel;
- dua ketukan luar dari Trek Audio menutup semuanya tanpa mengubah play/pause atau visibilitas kontrol;
- tiga ketukan luar saat pause: popup tutup, UI hilang, baru video jalan;
- tiga ketukan luar saat video berjalan: tidak ada pause-play ulang;
- Back dari Trek Audio, Back dari panel, dan Back tanpa popup;
- ketukan lambat yang tidak boleh terbaca sebagai rangkaian;
- drag dan multi-touch di luar popup yang tidak boleh menggerakkan player;
- sentuhan tepat selama transisi;
- LOCK tidak bisa membuka popup;
- pemilihan trek dan cakupan A2 masih bekerja seperti sebelumnya.

Laporkan file yang berubah, hasil verifikasi, lokasi APK, dan hal yang belum terbukti. Berhenti menunggu tes Redmi saya. Jangan commit, push, tag, atau release, dan jangan mulai subtitle.
