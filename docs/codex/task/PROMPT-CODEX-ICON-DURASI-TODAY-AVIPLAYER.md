Jalankan batch ini sampai ujung checkpoint fitur (Today) dengan flow batch Veo, memakai subagent untuk tiap fase:

1. Push dulu hasil terakhir kalau belum ter-push → tulis docs fase itu → rename APK profile-nya supaya dikenali fasenya. Untuk batch ini hasil terakhir F 2.10.0 sudah ter-push, docs-nya sudah ditulis, dan APK-nya sudah ter-rename, jadi ketiganya dilewati.
2. Mulai coding tahap berikutnya, diawali perbaikan/tambahan dari masukan langsung pengujian sebelumnya bila ada — di batch ini masukan itu adalah ikon folder kekecilan, jadi itu fase pertamanya.
3. Tiap fase dikerjakan subagent-nya sendiri secara berurutan (bukan paralel, karena fasenya bertumpuk di kode dan versi yang sama). Subagent fase itu menulis laporan fasenya sendiri ke `docs/codex/answer/001/answer_xxx.md` di repo, melanjutkan penomoran yang ada: ikon `answer_025.md`, durasi `answer_026.md`, Today `answer_027.md`. Isi tiap answer: yang dikerjakan, commit hash, hasil pemeriksaan, nama APK hasil rename, dan checklist tes Redmi fase itu. Bila folder itu ter-ignore Git, tambahkan pengecualian seperlunya supaya answer ikut ter-push bersama fasenya, dan sebutkan itu di laporan.
4. Agen utama memverifikasi hasil subagent tiap fase, lalu **langsung commit dan push fase itu sebagai commit tersendiri** — satu fase satu commit, jangan menggabungkan beberapa fase dalam satu commit dan jangan menunda push sampai batch selesai — lalu rename APK fase itu, baru subagent fase berikutnya mulai. Ulangi sampai fase terakhir, lalu berhenti dan laporkan ringkasan batch-nya.

Veo mengetes per fase atau langsung versi terakhir. Tanpa emulator. Di ledger planning, fase yang belum dites jangan ditandai lulus hanya karena sudah ter-push.

**1. Ikon folder 2.10.1 (`versionCode` 18)**

Tes Redmi Veo: tahap F 2.10.0 selesai semua kecuali ikon folder tetap kekecilan. Tandai F lulus dengan catatan ikon ini. Perbesar ikon folder di grid Tampilan folder secara nyata mendekati skala Mi Video pada screenshot perbandingan terlampir: di 3 kolom ikon besar mengisi kolomnya, di 1/2/4 kolom ikut skala kolom masing-masing. Nama folder dan jumlah video tetap terbaca, nama panjang terpotong rapi, pilihan kolom tersimpan Veo jangan diubah, dan buka/tekan-tahan/guliran/font besar jangan regresi. Selesai → commit + push → rename APK menjadi `aviplayer-2.10.1-code18-profile-icon-folder.apk`, laporkan ukuran ikon sebelum/sesudah per pilihan kolom.

**2. Durasi playlist 2.11.0 (`versionCode` 19)**

Playlist biasa mendapat durasi opsional: satu field kedaluwarsa yang boleh kosong, kosong berarti permanen, bukan entitas temporary terpisah. Saat membuat atau menyunting playlist, Veo bisa memilih permanen, 1 hari, 3 hari, 7 hari, 30 hari, atau tanggal kedaluwarsa custom. Kedaluwarsa dicek saat aplikasi aktif; playlist yang lewat tanggalnya dihapus otomatis dari daftar playlist, file videonya sendiri tidak disentuh. Playlist yang punya durasi menampilkan sisa waktu atau tanggal kedaluwarsanya dengan jelas. Playlist lama yang sudah ada tetap permanen. Selesai → commit + push → rename APK menjadi `aviplayer-2.11.0-code19-profile-durasi-playlist.apk`.

**3. Playlist Today 2.12.0 (`versionCode` 20)** — paling ujung, sesuai keputusan Veo karena fitur baru.

- Playlist **Today** dibuat otomatis saat video pertama masuk pada hari lokal itu (sejak 00:00 zona pengguna, berdasarkan tanggal video ditambahkan ke HP), bertambah sepanjang hari, dan hilang pada hari berikutnya. Namanya terkunci dan tidak boleh dipakai playlist lain, isinya hanya video hari ini, dan Today tidak muncul sebagai tujuan Tambah ke Playlist.
- Isi Today tanpa duplikat. Toggle auto-remove: video yang selesai ditonton sampai akhir (bukan pernah dibuka) keluar dari Today bila toggle aktif; video yang sedang diputar tidak dicabut di tengah jalan, dikeluarkan sesudah selesai atau pindah video.
- Today yang terhapus bisa dibuat manual, dan hanya dibuat ulang otomatis bila video baru masuk sesudah penghapusan itu.
- **Simpan Playlist** membuat salinan permanen bernama format contoh "Senin 14 Desember 2026", menawarkan isi tersisa saja, semua video hari ini, atau custom dari hari ini.
- Tombol **Pulihkan playlist** mengembalikan video hari ini ke Today untuk dilihat, tanpa menyimpannya secara permanen.
- Durasi playlist dari fase 2 tidak berlaku untuk Today; Today diatur aturan harinya sendiri.

Selesai → commit + push → rename APK menjadi `aviplayer-2.12.0-code20-profile-today.apk`, lalu berhenti. Ini checkpoint fitur terakhir sebelum kandidat rilis 2.x.x final; jangan membuat tag atau release. Pemeriksaan tahap yang biasa jalan di tiap fase sebelum push-nya. Laporan akhir ringkas per fase: commit hash, hasil pemeriksaan, nama APK, dan checklist tes gabungan ikon + durasi + Today untuk Redmi.
