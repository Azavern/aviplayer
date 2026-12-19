# Prompt Codex — Redesign UI AviPlayer, planning multi-step berkala

Kamu mengerjakan redesign UI AviPlayer di root repo `aviplayer` pada laptop Veo. Dokumen ini adalah planning multi-step panjang yang dikerjakan **berkala**, bukan perintah menyelesaikan semuanya dalam satu run tanpa validasi.

Baca seluruh dokumen ini lebih dulu. Sesudah pekerjaan pertama soal splash, kamu boleh mengelompokkan update dan mengatur urutan kelompok menurut ketergantungan serta kemampuanmu, terlepas dari urutan penulisan di sini. Namun setiap satu update atau satu kelompok yang kamu nyatakan selesai wajib berhenti untuk tes live di HP Veo. Jangan lanjut ke kelompok berikutnya sebelum Veo memberi hasil tes dan menyuruh lanjut.

## 1. Titik awal dan pagar kerja

1. Pastikan kamu berada di root worktree repo `aviplayer`, bukan folder induk atau folder saudara. Ikuti `AGENTS.md` repo.
2. Titik awal yang diharapkan adalah `main` pada `4113c35`, yaitu main GitHub sesudah patch AviPlayer terakhir ter-merge dan ter-push. Verifikasi branch, HEAD, remote, dan status sebelum mengubah apa pun. Bila HEAD atau perubahan tracked tidak sesuai dan tidak dijelaskan Veo, berhenti dan laporkan; jangan reset, stash, rebase, atau membereskannya sendiri.
3. Buat branch aman baru, misalnya `feat/ui-redesign-2026-12-14`, dari titik awal itu. Bila branch tugas ini sudah ada pada run lanjutan, lanjutkan branch yang sama dan audit keadaan terakhirnya lebih dulu.
4. Untracked `app/schemas/` dan `gradle/gradle-daemon-jvm.properties` jangan disentuh, di-ignore, dihapus, diubah, atau dimasukkan perubahan tanpa bukti dan perintah Veo. Folder lokal `/docs/` dan `/dariku/` bukan sumber kebenaran umum; pengecualian hanya dua MP3 yang ditunjuk eksplisit pada bagian audio. Jangan mengubah atau menghapus isi lokal lain.
5. Jangan meminta, membuka, membaca, menyalin, atau menyentuh keystore, password, bahan signing, `local.properties`, atau rahasia apa pun. Jangan membuat APK release, menaikkan versi, membuat tag/release, atau mengubah signing.
6. Tidak ada izin commit, push, atau merge dalam prompt ini. Kerjakan di working tree branch tugas dan berhenti di checkpoint. Commit/push/merge hanya bila Veo memerintahkannya secara eksplisit sesudah melihat hasil.
7. Jangan menambah atau menaikkan dependency hanya untuk kenyamanan. Bila suatu kebutuhan benar-benar tidak masuk akal tanpa dependency baru, berhenti pada kelompok itu, jelaskan pilihan dan biayanya, lalu tunggu keputusan Veo.
8. Pertahankan fungsi, data, migrasi, preferensi lama, dan perilaku yang tidak diminta berubah. Sebelum tiap kelompok, verifikasi perilaku kode saat ini; screenshot tidak membuktikan penyimpanan, validasi, konfirmasi, keadaan nonaktif, atau logika sesudah tombol ditekan.
9. Font Manrope+Inter yang baru diterapkan tetap dipakai. Jangan mengganti pasangan font atau mengulang patch sebelumnya.
10. Semua teks UI baru dalam Bahasa Indonesia yang wajar. Ikon tanpa label wajib punya label aksesibilitas. Keadaan aktif, terpilih, nonaktif, dan destruktif tidak boleh bergantung pada warna saja.

## 2. Scope

Redesign mencakup semuanya **selain player**, dengan satu pengecualian: **popup titik tiga player ikut diredesain**.

Jangan mengubah permukaan video, seek bar, gestur, tombol kontrol, tata letak kontrol, playback, resume, LOCK, rotasi, rasio layar, double-tap, hold-speed, screenshot/capture, atau logika player lain. Integrasi minimum yang memang diperlukan agar backsound tahu user sedang di dalam player atau video benar-benar masih diputar boleh dilakukan, tetapi jangan menjadikannya alasan memoles player.

Di beranda, arahan screenshot 1 khusus bottom navbar dan hubungan mini-player/ruang bawahnya; jangan merombak header, pencarian, pengurutan, atau daftar video hanya karena terlihat. Bahasa warna/permukaan global tetap berlaku. Jangan menambah metadata, fungsi file, codec/bitrate/fps, pipet warna, palet tersimpan, riwayat warna, atau fitur lain yang tidak diminta.

## 3. Cara kerja berkala dan laporan tiap tahap

### Pekerjaan pertama wajib: evaluasi splash Canvas versus MP4

Sebelum kelompok redesign lain, evaluasi splash saat ini versus splash video MP4 bermusik. Ini evaluasi teknis, bukan izin mengarang aset.

Bandingkan sekurang-kurangnya:

- ukuran tambahan APK dan aset;
- waktu cold start sampai frame pertama dan sampai beranda siap;
- CPU/GPU, memori, dekode video/audio, dan risiko jank di Redmi Note 11;
- ketajaman pada resolusi/orientasi berbeda, sinkronisasi musik, preload data selama splash, lifecycle, dan kegagalan dekode;
- kerumitan serta risiko regresi dibanding Canvas sekarang.

Jangan mengklaim MP4 lebih ringan hanya dari teori bila buktinya belum cukup. Bedakan fakta kode, pengukuran, dan perkiraan. Jangan membuat MP4 dari Kotlin, merekam layar, atau mengarang aset pengganti.

Berhenti dan laporkan rekomendasi:

- Bila MP4 terbukti lebih ringan dan layak, Veo akan meminta splash dibuatkan ulang dengan React+Remotion untuk render. Tunggu aset dan arahannya; jangan implementasikan jalur MP4 dengan aset sementara.
- Bila Canvas lebih ringan atau buktinya tidak membenarkan MP4, pertahankan Canvas dan lanjutkan audio splash sesuai bagian 15 sesudah Veo menyetujui hasil evaluasi.

### Checkpoint sesudah itu

Untuk tiap kelompok:

1. Nyatakan scope kelompok dan file yang akan disentuh sebelum implementasi.
2. Implementasikan hanya kelompok itu, termasuk state kosong, nonaktif, gagal, mode terang/gelap/AMOLED/kustom, layar sempit, font sistem besar, dan inset sistem yang relevan.
3. Jalankan build debug, lint, dan tes yang memang tersedia di repo. Jangan mengarang infrastruktur tes. Catat perintah persis dan hasilnya; bedakan gagal baru dari warning lama.
4. Periksa diff dan pastikan untracked terlarang serta file lokal tidak ikut berubah.
5. Berhenti. Beri Veo langkah tes HP yang konkret dan singkat untuk kelompok itu. Jangan lanjut sebelum hasil tes live diterima.

Laporan tiap tahap wajib memuat: kelompok yang selesai, perilaku yang berubah, file berubah, build/lint/test, hal yang belum terbukti, risiko/regresi yang diketahui, status Git, dan checklist tes HP. Jangan menyebut selesai untuk perilaku yang baru lulus build tetapi belum dites Veo.

## 4. Warna dan bahasa visual global

Keputusan Veo:

- **Terang:** condong Lavender, disesuaikan agar nyaman dilihat. Latar, permukaan, teks, dan aksen harus membentuk hierarki terang yang jelas; jangan sekadar membalik mode gelap.
- **Gelap:** latar `#1D1C24` dengan aksen `#7FB4F5`. Permukaan dan teks diturunkan agar nyaman dan terbaca.
- **AMOLED:** hitam murni, kontras tegas, aksen biru `#7FB4F5`.
- **Sistem:** mengikuti terang/gelap sistem dengan palet default di atas.
- Material You default **mati**; warna AviPlayer yang dipakai. Jangan menimpa pilihan user lama secara diam-diam bila preferensi tersimpan memang sudah ada.
- Bahasa permukaan adalah **kartu dan permukaan halus untuk kelompok penting**, bukan datar total dan bukan kaca/blur di semua tempat.
- Warna kustom tetap sesuai selera user dan tidak boleh “diperbaiki” diam-diam. Aturan peringatan kontras ada di bagian color picker.
- Satu sumber token untuk warna, radius, margin bar melayang, permukaan, garis tepi/elevasi, dan keadaan interaktif. Jangan membuat angka navbar kedua untuk bilah aksi lain.
- Ungu pada screenshot tidak boleh dianggap pasti default; ikuti keputusan warna di dokumen ini.

## 5. Bottom navbar, mini-player, dan slide antarhalaman

Beranda mempunyai tiga tujuan: Video, Folder, Playlist.

- Navbar berupa **pill penuh melayang**, dengan margin kiri, kanan, dan bawah; menghormati gesture/navigation inset.
- Permukaannya **sedikit transparan dengan blur**, tetap terbaca di atas isi terang maupun gelap. Bila blur sungguhan tidak aman pada versi Android yang didukung, gunakan fallback permukaan tembus pandang yang tetap berkontras dan laporkan; jangan mengorbankan keterbacaan.
- Hanya tab aktif yang berlabel; tab lain ikon saja, tetapi target sentuh dan label aksesibilitas tetap lengkap.
- Focused/selected indicator dan isi halaman sama-sama bertransisi smooth. Perpindahan cepat tidak boleh meninggalkan indicator di halaman yang salah.
- Kontras ikon, latar, label, dan indicator harus cocok; keadaan aktif tidak hanya dibedakan terang-redup.
- Mini-player adalah **objek melayang terpisah dengan celah** dari navbar, bukan digabung dan bukan selebar layar.
- Saat layar di-scroll, navbar **dan mini-player turun hilang ke bawah**. Begitu scrolling berhenti, keduanya muncul lagi dengan animasi naik-turun mulus. Jangan berkedip pada scroll kecil, overscroll, perubahan isi, atau saat keyboard tampil.
- Daftar harus punya ruang bawah cukup agar item terakhir dan titik tiganya bisa terlihat serta ditekan, baik mini-player tampil maupun tidak.
- Perpindahan Video/Folder/Playlist dapat dilakukan dengan **slide horizontal mengikuti urutan navbar**, selain menekan navbar. Gestur ini tidak boleh mencuri scroll vertikal, seleksi, atau interaksi horizontal yang sudah ada tanpa aturan konflik yang jelas.
- Saat folder dibuka, bottom navbar hilang. Di dalam folder, geser horizontal tidak berpindah halaman; **geser ke kanan menutup folder** dan kembali ke daftar folder. Tombol kembali sistem dan kontrol tutup yang ada tetap bekerja.
- Semua **tombol/bar aksi bawah di luar player** memakai bahasa melayang yang sama. Permukaan informasi tidak otomatis ikut. Animasi perpindahan navbar tidak wajib ditiru bilah lain.

Tes HP minimum: tiga tab, label aktif, slide dua arah, scroll panjang/pendek, mini-player ada/tidak, item terakhir, keyboard pencarian, folder dibuka lalu geser kanan, mode terang/gelap/AMOLED.

## 6. Popup titik tiga player dan semua slider dalam scope

- Popup tetap **panel di kanan**, dipoles satu bahasa desain. Isi dan fungsi Volume, Kecerahan, serta Mode pemutaran dipertahankan.
- Pegangan slider adalah **lingkaran polos warna aktif**. Track lebih ramping daripada sekarang. Hilangkan garis vertikal kaku, celah yang membuat track terlihat patah, dan titik kecil tak jelas bila memang sisa render.
- Gaya ini berlaku untuk **semua slider dalam scope redesign**, termasuk pengaturan dan audio. Seek bar dan slider lain di player sendiri tidak disentuh selain popup titik tiga ini.
- Jangan menambah persen, ikon ujung, tombol bisu, atau kontrol baru pada popup hanya karena slider digambar ulang.
- Pegangan tidak boleh terpotong pada minimum/maksimum. Area sentuh efektif tetap nyaman. Rentang, langkah, sentuh track, dan respons nilai lama dipertahankan kecuali slider audio baru.
- Kontras dinilai terhadap panel/permukaan, termasuk warna kustom.

## 7. Playlist dan pemilih video

### Detail playlist

- Playlist kosong: tombol besar berlabel **“Tambah Video”** di tengah sebagai CTA; tombol play disembunyikan. Hilangkan petunjuk urut ulang yang tidak relevan saat kosong dan jangan biarkan bidang kosong terbaca gagal dimuat.
- Playlist tidak kosong: di samping satu sama lain hanya ikon **play** untuk putar semua dan **plus** untuk tambah video; label tombol dihapus, label aksesibilitas tetap ada.
- Nama playlist panjang, jumlah isi, urutan manual, dan fungsi lama lain dipertahankan.

### Layar pemilih khusus

- Tombol tambah membuka **layar khusus berjudul/nama playlist**, dengan peralihan Video/Folder sendiri. Navbar utama digantikan bar aksi pemilih; **mini-player disembunyikan** selama memilih.
- Mode select langsung aktif. Area bawah hanya dua aksi: **“Tambah ke playlist”** dan **“Hapus dari playlist”**, dalam bahasa bar melayang.
- Ada tombol **batal/kembali ke playlist tadi**. Jumlah terpilih, pencarian, urutan, dan pilih/lepas semua mengikuti fitur select biasa, diletakkan di luar area dua aksi bawah.
- Pilihan bertahan selama pemilih belum ditutup, termasuk pindah Video/Folder dan keluar-masuk folder.
- Folder tetap bisa dibuka untuk memilih video satu per satu. **Tekan-tahan folder memilih seluruh isinya.** Keadaan sebagian/seluruh folder terpilih harus jujur dan tidak menggandakan pilihan yang sama.
- Video yang sudah di playlist mempunyai badge termasuk **jumlah kemunculan**. Badge, keadaan terpilih, dan jumlah tidak boleh hanya dibedakan warna.
- Pilihan kosong tidak menjalankan tambah/hapus.
- **Hapus mati** bila ada satu saja video terpilih yang belum ada di playlist. Hapus hanya hidup bila semua yang terpilih sudah ada di playlist.
- **Tambah tetap hidup** walaupun pilihan memuat video yang sudah ada, karena duplikasi didukung.

### Duplikat, hapus, urutan, dan hasil

- Bila tambah memuat duplikat, tampilkan popup konfirmasi. User dapat tetap menambahkan duplikat atau menekan **“Abaikan video duplikat”**.
- “Abaikan video duplikat” hanya melepas duplikat dari pilihan; user menekan tambah lagi untuk sisanya. Bila semua pilihan duplikat, pilihan menjadi kosong dan user **tetap di pemilih**.
- Bila video yang dihapus muncul berkali-kali, tanyakan saat itu apakah menghapus **semua kemunculan** atau **satu kemunculan**. Rumuskan dialog agar jelas berlaku untuk pilihan saat ini; jangan menebak diam-diam.
- Sesudah tambah/hapus berhasil, kembali ke detail playlist.
- Video baru masuk di **akhir playlist menurut urutan mencentang**. Untuk tekan-tahan folder dan pilih semua, tetapkan urutan deterministik yang konsisten dengan urutan tampil saat aksi itu dilakukan, lalu catat di laporan.
- Kegagalan tidak boleh berpura-pura berhasil atau membuang pilihan tanpa alasan. Indikator hasil mengikuti bagian 14.

Tes HP minimum: kosong/tidak kosong, batal, pindah Video/Folder, buka folder, tekan-tahan folder, pilihan campuran, semua anggota, duplikat sebagian/semuanya, hapus satu/semua kemunculan, urutan centang, nama playlist panjang.

## 8. Daftar folder

- Tiga opsi adalah **1 kolom, 2 kolom seperti sekarang, dan 4 kolom**, semuanya daftar bergulir; bukan halaman 2x2/4x4 tetap.
- **4 kolom menjadi default untuk semua sesudah update.** Pilihan user sesudah itu permanen dan ada reset.
- Pemilih tampilan berupa ikon tampilan baru di atas tab Folder/header yang sesuai, dengan label aksesibilitas dan penanda opsi aktif.
- Opsi hanya berlaku untuk daftar folder, bukan isi folder, Video, atau Playlist.
- Mode 4 kolom berisi ikon, nama, dan jumlah video.
- Nama panjang di grid satu baris dengan elipsis. Sel, target sentuh, dan ritme baris harus tetap rapi pada font sistem besar.
- Folder bernama sama dibedakan jumlah video; path tersedia lewat tekan-lama/info. Jangan menampilkan path selalu. Pastikan tekan-lama info di daftar biasa tidak bertabrakan dengan tekan-tahan memilih folder di pemilih playlist; konteksnya berbeda dan harus jelas.
- Ganti mode sebisa mungkin mempertahankan posisi/konteks daftar. Item terakhir tidak tertutup bar bawah.
- Jangan mengarang thumbnail, ukuran, tanggal, subfolder, atau fungsi ikon header yang tidak ada.

## 9. Informasi File

- Tetap dialog tengah.
- Susunan label kiri–nilai kanan gaya tabel.
- Pembedaan memakai tipografi dan label aksen; jangan bergantung pada rona saja.
- Nama file dan lokasi panjang tampil penuh dengan wrap. Dialog mempunyai tinggi maksimum dan gulir yang benar bila perlu; tombol Tutup tetap dapat dicapai.
- Kolom yang ada dipertahankan: nama file, lokasi, ukuran, durasi, resolusi, format, ditambahkan, sejauh data memang tersedia. Jangan menambah metadata atau aksi baru.
- Rapikan hierarki, jarak, kontras, dan celah kosong. Uji font besar serta nama/path sangat panjang.

## 10. Bilah aksi mode pilih biasa

- Bilah lima aksi memakai token melayang navbar yang sama, tanpa animasi perpindahan navbar dan tanpa focused indicator.
- Aksi ditampilkan **ikon saja**: Putar, Tambah ke Playlist, Ganti Nama, Informasi File, Hapus, sejauh logika jumlah pilihan saat ini memang menampilkannya. Jangan mengarang bahwa lima aksi selalu sama untuk semua jumlah pilihan.
- Semua setara selain Hapus merah/destruktif. Label aksesibilitas lengkap, target sentuh jelas, tidak ada label terpotong seperti “Hapu”, dan indikator gestur tidak menimpa kontrol.
- Slot bawah tetap satu; jangan tumpuk bilah aksi dengan navbar. Daftar diberi ruang bawah cukup.
- Fokus poin ini bilah aksi; jangan memperluas ke redesign daftar pilihan di belakangnya selain token global dan ruang bawah.

## 11. Menu titik tiga item video

- Tetap popup menempel titik tiga, adaptif untuk baris atas/tengah/bawah dan bar bawah baru.
- Tanpa kepala thumbnail/judul; baris sasaran disorot selama menu terbuka.
- Semua aksi memakai ikon. **Putar** menjadi tombol utama, Pilih/Tambah ke Playlist/Ganti Nama/Informasi File baris biasa, dan **Hapus terpisah** sebagai aksi destruktif.
- Urutan dan fungsi enam aksi yang ada dipertahankan. Jangan menambah, menggabung, atau mengasumsikan konfirmasi Hapus; verifikasi perilaku lama.
- Permukaan, radius, elevasi/garis tepi, ikon, dan aksen mengikuti desain keseluruhan. Isi menu daftar tidak disamakan dengan popup player.

## 12. Kustomisasi Tombol

- Layar sudah pas; lakukan polesan dan layout ringan, bukan redesign struktur.
- Fungsi, urutan kelompok, daftar tombol, model tukar slot, reset, dan pilihan durasi tetap. Chip/grid boleh diseragamkan dan durasi ditata ulang agar rapi.
- Dua paragraf penjelasan panjang diganti **satu** tombol “(i)” sejajar judul **“Atas Kanan”**.
- Popup info hanya menjelaskan cara tukar slot dan area kiri atas yang terkunci. Informasi dipindahkan dan ditata rapi, bukan dihapus. Jangan masukkan seluruh tab, reset, atau durasi ke popup.
- Membuka/menutup info tidak boleh dianggap ketukan slot, menghilangkan slot terpilih, memicu reset/durasi, atau mengembalikan posisi gulir.
- Perbaiki kesejajaran Maju/Mundur, chip durasi, Kustom, tab aktif, kontras chip/reset, dan perbedaan chip tukar slot versus pilihan tunggal tanpa mengubah nilai atau perilaku.

## 13. Tema dan color picker bebas

Verifikasi cakupan tema dan penyimpanan saat ini sebelum mengubah. Keputusan akhirnya:

- User dapat memilih bebas **aksen, latar, dan permukaan**.
- Warna kustom adalah satu set yang **mengabaikan mode tema** selama aktif; bukan set terpisah Terang/Gelap/AMOLED.
- Memilih Sistem/Terang/Gelap/AMOLED **mematikan opsi kustom**. Sediakan tombol yang jelas untuk kembali ke warna kustom tersimpan.
- Picker berupa dialog dengan kotak saturasi/kecerahan dan slider hue.
- Hex tetap sekunder di dalam picker dan bisa diedit. Validasi harus jelas; input tidak valid tidak merusak warna tersimpan.
- Preset yang ada dirapikan jumlah/susunannya, dengan penanda terpilih/kustom yang tidak hanya warna. Jangan mengarang riwayat, pipet, atau palet tersimpan.
- Perubahan picker **langsung hidup dan tersimpan**. Karena itu state picker, hex, swatch, preset, dan UI harus selalu sinkron; jangan tampilkan tombol Batal yang berpura-pura dapat mengembalikan warna bila memang tidak.
- Warna solid saja, tanpa slider transparansi. Ada reset aksen/tema.
- Bila kontras berisiko, beri peringatan tetapi user tetap boleh lanjut. Jangan menolak atau menggeser warna user diam-diam.
- Memilih warna kustom otomatis mematikan Material You. Hubungan Sistem/Terang/Gelap/AMOLED, Material You, preset, dan kustom harus terbaca di UI.
- Picker berbasis seret wajib punya jalan aksesibel selain presisi seret, termasuk hex dan label pembaca layar.
- Swatch Latar/Permukaan/Aksen harus dapat dibedakan dan jelas mana yang sedang diedit.

Tes HP minimum: semua mode, Material You, preset, tiga warna kustom, hex valid/tidak valid, peringatan kontras, reset, pindah mode lalu kembali kustom, restart aplikasi.

## 14. Kustomisasi Judul dan indikator hasil

### Judul

- Fungsi dan urutan tetap; boleh kartu dan presentasi kontrol baru. Ini penyesuaian, bukan tata ulang bebas.
- Pratinjau tetap di bawah dan harus jujur meniru player. Bingkai/label/latar sekeliling boleh dirapikan, isi yang ditiru tidak boleh dipoles sampai berbeda dari player.
- Teks pratinjau memakai nama video terakhir/sungguhan. Bila belum ada nama sungguhan yang aman dipakai, gunakan contoh panjang yang jelas sebagai fallback dan laporkan.
- Bila judul panjang dan marquee aktif, teks **diam saat kontrol diatur/disentuh, lalu berjalan lagi sesudahnya**.
- Warna judul memakai color picker bebas yang sama; hex sekunder di dalam picker.
- Rapikan slider ukuran, pilihan 1/2 baris, switch tebal/marquee, lingkaran warna, kesejajaran, target sentuh, dan bahasa keadaan aktif. Rentang/langkah serta penyimpanan lama dipertahankan.
- Bar pratinjau meniru player, bukan bottom bar aplikasi; aturan melayang tidak otomatis berlaku padanya.

### Indikator berhasil/gagal

- Bentuknya toast kecil.
- Berhasil cukup **“Berhasil”**. Gagal menampilkan **“Gagal”** dengan alasan ringkas bila diketahui; jangan mengarang alasan.
- Berlaku untuk semua aksi penting yang mengubah data, bukan hanya playlist. Inventarisasikan aksi tersebut dari kode pada kelompok ini dan laporkan cakupannya sebelum implementasi agar toast tidak muncul untuk navigasi atau perubahan sepele.
- Hasil sebagian tidak boleh dilaporkan berhasil penuh. Toast tidak boleh menutupi bar aksi penting lebih lama dari perlu dan harus terbaca pembaca layar.

## 15. Splash sound dan backsound

Aset yang sudah disiapkan Veo:

- Backsound: `dariku/audio/Waiting_for_the_Kettle.mp3`
- Splash: `dariku/audio/splash.mp3`

Salin hanya dua file itu ke lokasi resource/aset yang sesuai saat kelompok audio dikerjakan. Jangan mengubah file sumber, membuka isi `dariku/` lain, atau mengarang MP4 splash.

Keputusan:

- Ada tab baru **Audio** di Kustomisasi.
- Splash dan backsound masing-masing punya toggle on/off dan slider volume terpisah.
- Keduanya default menyala, masing-masing volume awal **50%**. Slider mengatur gain pemutaran aplikasi, bukan volume sistem. Jangan menafsirkan catatan VLC soal stack sampai 300% sebagai izin boost di atas rentang aman tanpa keputusan Veo.
- Splash bunyi setiap splash muncul, sesuai hasil evaluasi Canvas/MP4. Backsound masuk dengan crossfade, bukan tumpang tindih kasar.
- Backsound loop tanpa henti dengan crossfade di ujung agar terasa tak terbatas. Periksa file dan implementasi agar tidak ada celah, klik, dua pemutar bersamaan, atau kebocoran resource.
- Backsound boleh bunyi di semua layar selain player. **Selama berada di dalam player, jangan pernah putar backsound**, baik video diputar, pause, belum mulai, maupun selesai.
- Begitu keluar player, backsound kembali kecuali video benar-benar masih diputar. Mini-player yang hanya menampilkan video berhenti tidak menghalangi backsound.
- Aplikasi background atau layar mati: backsound langsung berhenti.
- Bila ada musik aplikasi lain, telepon, atau audio penting, backsound mengalah/berhenti sementara dengan audio focus yang benar. Jangan mencuri fokus permanen atau mengubah volume sistem.
- Mengubah toggle/slider backsound langsung mengikuti. Splash mempunyai tombol tes; selain tes itu, perubahan splash terdengar pada splash berikutnya.
- Toggle, volume, lifecycle, rotasi, proses dibuat ulang, headphone/Bluetooth, dan gangguan audio harus tidak menghasilkan suara dobel atau suara yang tetap hidup di background/player.

Tes HP minimum: cold start, splash berulang, crossfade, loop panjang, dua toggle dan slider, tombol tes, masuk player saat pause/putar/selesai, keluar dengan mini-player berhenti/berputar, background/layar mati, musik aplikasi lain dan telepon bila aman dites.

## 16. Checklist keputusan yang tidak boleh hilang

Sebelum menyatakan planning selesai, cocokkan implementasi dengan daftar ini:

- Warna: terang Lavender nyaman; gelap `#1D1C24` + `#7FB4F5`; AMOLED hitam murni kontras tegas + biru; Material You default mati; kartu halus kelompok penting.
- Navbar: mini-player terpisah; hanya bar aksi bawah; pill; hanya aktif berlabel; indicator+halaman bertransisi; sedikit transparan+blur; navbar dan mini-player turun saat scroll lalu kembali saat berhenti.
- Slider: panel kanan; lingkaran polos aktif; track ramping; semua slider scope redesign.
- Playlist: CTA tengah tanpa play saat kosong; layar khusus; folder tekan-tahan seluruh isi dan tetap bisa dibuka; pilihan bertahan; abaikan duplikat hanya melepas duplikat; hapus ditanyakan satu/semua; kembali sesudah berhasil; akhir urutan centang; batal dan kontrol select biasa; badge jumlah; mini-player disembunyikan; semua duplikat diabaikan menjadi kosong dan tetap di pemilih.
- Folder: 1/2/4 kolom; slide antarhalaman; navbar hilang di folder; geser kanan menutup; 4 kolom default semua; permanen+reset; ikon tampilan di atas; ikon+nama+jumlah; nama satu baris; daftar folder saja; jumlah+path tekan-lama/info.
- Informasi File: tipografi+label aksen; tabel; dialog tengah; nama/lokasi penuh.
- Mode pilih: ikon saja; setara selain Hapus merah.
- Menu item: popup menempel; Putar utama+ikon+Hapus terpisah; tanpa kepala, baris disorot.
- Tombol: “(i)” sejajar Atas Kanan; popup hanya tukar slot+area terkunci; layout ringan.
- Tema: aksen+latar+permukaan; kustom mengabaikan mode; kotak saturasi/kecerahan+hue; dialog; hex sekunder; preset dirapikan; langsung hidup/tersimpan; peringatan kontras; kustom mematikan Material You; solid+reset; mode tema mematikan kustom dan ada tombol kembali.
- Judul: fungsi/urutan tetap+presentasi baru; pratinjau bawah; nama sungguhan/terakhir; picker sama; marquee diam saat diatur lalu jalan lagi.
- Indikator: toast; Berhasil/Gagal; alasan ringkas bila diketahui; semua aksi penting pengubah data.
- Audio: keduanya menyala; slider terpisah 50%; tab Audio; setiap splash; crossfade; semua layar selain player; tidak pernah di player; kembali sesudah keluar kecuali video masih diputar; background berhenti; mengalah pada audio lain; loop crossfade; backsound langsung mengikuti dan splash punya tombol tes.

Mulai hanya dengan verifikasi titik awal dan evaluasi splash Canvas versus MP4, lalu berhenti untuk laporan Veo.
