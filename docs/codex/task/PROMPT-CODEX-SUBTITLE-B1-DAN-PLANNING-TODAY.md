Dua pekerjaan berurutan: perbarui planning Today/durasi playlist, lalu implementasikan subtitle B1. Berhenti menunggu tes Redmi; jangan commit/push.

## 1. Planning saja: Today dan durasi playlist

Tambahkan ke planning road to 3.0.0 dan usulkan posisi tahapnya.

- **Today**: playlist khusus bernama tetap, dikenali lewat penanda internal; nama tidak boleh dipakai/diganti playlist lain termasuk beda huruf besar-kecil, dan tangani migrasi nama lama. Dibuat otomatis saat video pertama yang ditambahkan ke HP pada hari lokal berjalan terdeteksi; batas 00.00 zona waktu pengguna. Isi bertambah urut dari paling lama, tanpa duplikat, dan hilang saat hari berganti. Pemeriksaan saat aplikasi dibuka/refresh, tanpa layanan latar.
- Today tidak muncul sebagai tujuan “Tambah ke Playlist” dan tidak bisa diisi video kemarin. Bila dihapus manual, video hari ini yang sudah ada tidak membuatnya muncul lagi; dibuat ulang hanya bila video lain masuk sesudah penghapusan. Bila dibuat manual, isinya langsung semua video hari ini.
- Toggle auto-remove bawaan aktif: video selesai sampai akhir atau sisa ≤3 detik keluar dari Today, tanpa mencabut item yang sedang diputar dari antrean. Penghapusan manual satu video diingat sebagai pengecualian hari itu.
- Bila sebagian/semua video sudah keluar, tombol **Pulihkan playlist** mengembalikan seluruh video hari ini ke Today dan menghapus pengecualian hari itu, tanpa menyimpan permanen.
- **Simpan Playlist** membuat salinan permanen bernama format `Senin 14 Desember 2026`, akhiran `(2)` dan seterusnya bila perlu. Tawarkan isi **tersisa saja**, **semua video hari ini**, atau **custom dari video hari ini**. Salinan boleh duplikat seperti playlist biasa.
- **Durasi playlist biasa** opsional; kosong berarti permanen. Simpan waktu kedaluwarsa pada playlist yang sama, bukan entitas temporary terpisah. UI pilihan cepat + tanggal/jam custom, bisa diubah/diperpanjang/dibatalkan, dan menampilkan sisa waktu/tanggal kedaluwarsa. Periksa saat aplikasi dibuka, kembali ke depan, daftar playlist ditampilkan, atau playlist dibuka; tanpa polling/layanan latar. Bila aplikasi terbuka melewati batas, satu timer sekali jalan cukup. Kedaluwarsa menghapus playlist saja, bukan file; sesi yang sedang diputar tidak dihentikan.

## 2. Implementasi subtitle B1: manual dan ingatan per video

Checkpoint internal **2.4.0 (`versionCode` 9)**.

- Format B1: **SRT dan VTT UTF-8**, termasuk BOM. ASS/SSA dan encoding lama belum dijanjikan.
- Tambahkan **Subtitle** di panel titik tiga memakai host popup A3. Isinya pilihan **Nonaktif**, subtitle aktif, dan **Pilih file** lewat pemilih Android. LOCK tetap mencegah popup dibuka.
- Pilihan file dan Nonaktif diingat per video, termasuk sesudah aplikasi ditutup. Migrasi data aditif; playlist, resume, dan preferensi trek audio lama tetap utuh.
- Mengganti atau mematikan subtitle menjaga posisi, play/pause, antrean, mode, mute, speed, dan trek audio.
- File kosong/rusak/tidak didukung, izin dicabut, atau file dipindah/dihapus harus gagal dengan pesan jelas tanpa menghentikan video atau merusak pilihan lama yang masih sah.
- Teks subtitle terbaca, tidak tertutup kontrol/seekbar, dan aman di portrait/landscape, FIT/FILL, serta font sistem besar. Editor gaya dan offset timing belum termasuk.
- Deteksi otomatis folder berizin adalah B2 berikutnya, jangan dikerjakan sekarang.

Sediakan APK profile 2.4.0 code 9 untuk dipasang menimpa A3 dan checklist Redmi ringkas, termasuk file SRT/VTT contoh bila perlu. Laporkan posisi planning Today/durasi yang kamu usulkan dan keputusan terbuka yang benar-benar tersisa.
