# Prompt Codex — Planning AviPlayer menuju 3.0.0

Kamu menyusun planning update AviPlayer di root repo `aviplayer` pada laptop Veo.

Tugas run ini **planning saja**. Jangan implementasikan fitur, jangan mengubah kode aplikasi, jangan menaikkan versi, dan jangan commit, push, merge, membuat tag, atau membuat release. Hasilnya satu dokumen planning yang cukup rinci untuk dikerjakan bertahap lintas sesi dan lintas limit, lalu berhenti menunggu keputusan Veo.

## 1. Titik awal dan pagar kerja

1. Pastikan kamu berada di root worktree repo `aviplayer`, bukan folder induk atau folder saudara. Baca dan ikuti `AGENTS.md`, lalu baca PRD, blueprint, `UI.md`, dan dokumen repo lain yang relevan. Sumber kebenaran: perintah terbaru Veo, lalu PRD, blueprint, `AGENTS.md`; `UI.md` mengatur visual.
2. Titik awal yang diharapkan adalah `main` pada `041af78ed0d7a989067d46fbaed18e9f1ced858c`, yaitu AviPlayer 2.0.0 yang sudah dirilis. Verifikasi branch, HEAD, `origin/main`, dan status working tree sebelum menulis apa pun. Bila HEAD berbeda atau ada perubahan yang tidak dijelaskan Veo, berhenti dan laporkan persis keadaannya. Jangan reset, stash, rebase, checkout, atau membereskannya sendiri.
3. Audit kode saat ini sebelum menyusun rencana. Jangan merencanakan dari ingatan atau dari dokumen lama saja. Periksa sekurang-kurangnya arsitektur player dan `VideoPlayerManager`, lifecycle Activity, antrean dan mode putar, resume, mini-player, panel titik tiga, slot kontrol, LOCK, gestur, audio splash/backsound, penyimpanan preferensi dan Room, izin serta akses file, manifest, dependency Media3 yang sudah ada, dan build profile/release.
4. Jangan meminta, membuka, membaca, menyalin, atau menyentuh keystore, password, bahan signing, `local.properties`, atau rahasia apa pun. APK release bertanda tangan selalu dibuat Veo sendiri.
5. Folder lokal yang di-ignore bukan sumber kebenaran umum dan jangan diubah. Jangan menghapus atau menata ulang file lama dalam tugas planning ini.
6. Buat dokumen planning di lokasi dokumen yang ditentukan `AGENTS.md`. Bila `AGENTS.md` tidak menentukannya, buat `PLANNING-3.0.0.md` di root repo. Hanya file planning itu yang boleh dibuat atau diubah dalam run ini.
7. Jangan menambah dependency dalam run ini. Bila rencana membutuhkan dependency atau izin Android baru, catat nama, alasan, alternatif tanpa dependency/izin itu, biaya ukuran dan risiko, serta tandai sebagai keputusan Veo.
8. AviPlayer tetap pemutar video lokal pribadi, offline, tanpa streaming dan tanpa izin internet. Paket tetap `com.azavern.aviplayer`. Video yang dirender tetap hanya `.mp4`, `.mkv`, dan `.mov`, kecuali Veo mengubah aturan itu secara eksplisit.
9. Target perangkat utama Redmi Note 11, Android 12, MIUI. Dukungan aplikasi Android 10 sampai 15 tetap harus diperhitungkan, termasuk perbedaan izin, foreground service, notifikasi, PiP, dan akses file antarversi.

## 2. Tujuan dan aturan rilis

Veo ingin semua fitur pada bagian 3 dibangun sebagai update bertahap menuju **3.0.0**.

Aturan versinya:

- Fitur dibangun bertahap sebagai update atau checkpoint **2.x.x internal**. Tiap tahap tetap berhenti untuk tes HP Veo, tetapi **tiap update bukan release baru**: jangan membuat GitHub Release, tag rilis, atau APK release bertanda tangan untuk tiap fitur.
- Dalam seluruh rangkaian ini hanya ada **dua release**:
  1. satu release **2.x.x** di akhir, sesudah semua update 2.x.x yang disetujui selesai dan lulus tes;
  2. release **3.0.0** sebagai versi stabil.
- Sesudah release 2.x.x tunggal itu, Veo memakainya untuk uji stabilitas pemakaian nyata selama **satu minggu**, sekalian melihat apakah ada bug yang perlu diperbaiki atau hal yang mau ditambahkan.
- Perbaikan dan tambahan selama minggu itu tidak menjadi release ketiga. Semuanya dikerjakan dan dites sebagai calon 3.0.0. Dalam planning, usulkan kapan perubahan kecil cukup diamati lanjutan dan kapan perubahan yang menyentuh playback atau menambah fitur sebaiknya memperpanjang atau mengulang pengamatan, tetapi tandai keputusan akhirnya milik Veo.
- **3.0.0 hanya dirilis sesudah Veo menyatakan uji satu minggu itu lulus.** Jangan menaikkan ke 3.0.0 hanya karena semua fitur selesai, build lulus, atau checklist singkat aman.
- `versionCode` harus selalu naik dan tidak pernah dipakai ulang. Jangan mengunci nomor minor semua fitur terlalu kaku, karena urutan dapat berubah dan Veo mungkin menambah planning lanjutan.
- Bila limit cukup, Veo akan menambahkan planning lanjutan supaya 3.0.0 benar-benar menjadi update yang bagus. Karena itu dokumen harus modular dan punya tempat jelas untuk fitur atau pemolesan tambahan, baik sebelum release 2.x.x tunggal maupun yang muncul selama minggu stabilitas, tanpa menulis ulang seluruh rencana. Jangan mengarang isi tambahan itu sekarang.
- Commit dan push tiap tahap hanya atas perintah eksplisit Veo sesudah tes HP. Release hanya pada dua titik di atas dan juga hanya atas perintah eksplisit Veo. Jangan memakai `git add .` atau `git add -A`; stage hanya file yang diniatkan dan periksa diff dari rahasia, kredensial, dan path lokal absolut.

## 3. Lingkup fitur

Susun rencana untuk enam kelompok berikut. Kamu boleh mengusulkan urutan menurut ketergantungan dan risiko, terlepas dari urutan penulisan ini, tetapi jelaskan alasan urutannya dan pekerjaan fondasi yang harus mendahului fitur tertentu.

### 3.1 Subtitle eksternal

Rencanakan subtitle dari file eksternal untuk video lokal.

Periksa dan rencanakan sekurang-kurangnya:

- format yang realistis didukung Media3 dan perangkat, misalnya SRT dan WebVTT, serta keadaan ASS/SSA tanpa menjanjikan dukungan yang belum terbukti;
- deteksi otomatis file subtitle yang berkaitan dengan video dan pemilihan manual;
- batas akses file Android modern: MediaStore, Storage Access Framework, izin yang bertahan, file yang dipindah atau hilang, dan folder yang tidak bisa dibaca langsung;
- pilihan subtitle aktif, mematikan subtitle, bahasa atau beberapa file untuk satu video;
- encoding, subtitle rusak, file kosong, timing tidak valid, dan pesan gagal yang jelas;
- tampilan teks di atas video, keterbacaan, area aman terhadap kontrol dan seekbar, orientasi, rasio fit/fill, LOCK, PiP, dan ukuran font sistem;
- apakah pilihan diingat per video, per sesi, atau tidak diingat;
- apakah pengaturan gaya dan geser timing termasuk lingkup awal atau tambahan.

Jangan memutuskan sendiri format final, aturan deteksi, gaya, persistensi, atau timing offset. Beri rekomendasi dan masukkan ke pertanyaan keputusan.

### 3.2 Ganti trek audio

Rencanakan pemilihan trek audio yang tertanam di video, terutama MKV dengan beberapa audio.

Periksa dan rencanakan sekurang-kurangnya:

- daftar trek, bahasa, label, codec, kanal, dan trek yang tidak didukung perangkat;
- keadaan video tanpa audio, satu trek, banyak trek, serta metadata kosong atau menyesatkan;
- tempat memilih trek di UI player tanpa merusak panel titik tiga dan slot kontrol yang ada;
- pergantian tanpa mengulang video dari awal dan tanpa merusak resume, antrean, mode putar, kecepatan, mute, atau posisi;
- perilaku saat pindah video dan apakah pilihan diingat per video, berdasarkan bahasa, per sesi, atau tidak diingat;
- kegagalan dekode dan jalan kembali ke trek yang bisa diputar.

### 3.3 Picture-in-Picture

Rencanakan PiP sungguhan Android, bukan mini-player di dalam aplikasi yang sudah ada.

Periksa dan rencanakan sekurang-kurangnya:

- dukungan manifest dan perangkat, rasio jendela, video portrait dan landscape, fit/fill, serta perubahan ukuran;
- cara masuk PiP: tombol, Home, atau otomatis, sebagai keputusan Veo;
- kontrol PiP yang tersedia, play/pause, sebelumnya/berikutnya bila layak, dan kembali ke player penuh;
- lifecycle Activity dan kepemilikan ExoPlayer. Perhatikan aturan lama bahwa player dilepas di `onStop`; jelaskan perubahan arsitektur minimum yang aman dan jangan sekadar menghapus pelepasan itu tanpa desain kepemilikan yang jelas;
- LOCK, gestur, kontrol yang sedang tampil atau sembunyi, subtitle, A-B repeat, antrean, mode putar, resume, capture, rotasi, dan backsound;
- perilaku MIUI Redmi Note 11, izin atau pengaturan PiP yang dimatikan user, layar mati, panggilan masuk, dan aplikasi ditutup dari recent apps.

### 3.4 Background playback

Rencanakan video tetap terdengar atau tetap diputar saat aplikasi tidak di depan, sesuai keputusan produk Veo.

Periksa dan rencanakan sekurang-kurangnya:

- apakah ini mode audio latar, playback video penuh di latar, atau keduanya;
- foreground service, MediaSession, notifikasi kontrol, izin Android 13/14/15, dan dependency Media3 yang sudah ada atau yang mungkin perlu ditambah;
- satu pemilik player yang jelas agar player penuh, mini-player, PiP, dan background tidak membuat beberapa ExoPlayer yang saling berebut;
- audio focus, headset dicabut, panggilan, aplikasi audio lain, layar mati, hemat baterai MIUI, dan proses dimatikan sistem;
- antrean, playlist, mode putar, resume, kecepatan, trek audio, subtitle, A-B repeat, dan video selesai di latar;
- cara berhenti total yang jelas dari notifikasi dan dari aplikasi;
- aturan backsound: backsound tidak boleh bertabrakan dengan video yang masih diputar di latar atau PiP.

Fondasi lifecycle dan service yang dipakai bersama PiP serta background harus direncanakan sekali, bukan dibangun dua kali dengan dua arsitektur.

### 3.5 A-B repeat

Rencanakan pengulangan potongan video dari titik A ke titik B.

Periksa dan rencanakan sekurang-kurangnya:

- cara menetapkan, mengubah, dan menghapus A dan B;
- penanda pada seekbar dan keadaan hanya A terisi, A-B aktif, serta B sebelum A;
- ketepatan lompat kembali, keyframe, buffering lokal, kecepatan putar, dan hold-speed;
- konflik dengan seek manual, double-tap, drag-seek, mode putar, video selesai, pindah video, resume, PiP, dan background;
- apakah A-B hanya sesi player, diingat per video, atau punya beberapa potongan;
- tempat kontrolnya: panel titik tiga, slot yang bisa dikustomisasi, atau permukaan lain.

Jangan mengunci persistensi, jumlah potongan, dan tempat kontrol tanpa keputusan Veo.

### 3.6 Custom backsound dan folder backsound

Backsound sekarang satu lagu bawaan. Veo ingin backsound bisa dikustomisasi dan bukan hanya satu lagu: user dapat memilih **satu folder lagu yang diputar dan di-loop terus-menerus**.

Rencanakan sekurang-kurangnya:

- pilihan sumber: bawaan AviPlayer, satu file pilihan user, dan satu folder pilihan user;
- pemilih file dan folder yang benar di Android modern, izin URI yang bertahan sesudah aplikasi ditutup atau HP restart, serta keadaan izin dicabut;
- format audio yang didukung, file bukan audio, file rusak, folder kosong, folder sangat besar, dan file yang berubah sesudah dipilih;
- apakah subfolder ikut dibaca atau hanya isi langsung folder;
- urutan lagu: nama, urutan folder, acak, atau pilihan user; apa yang terjadi sesudah lagu terakhir agar folder benar-benar loop terus;
- apakah posisi lagu dan lagu terakhir diingat, dimulai ulang, atau dilanjutkan;
- transisi antarlagu, jeda, crossfade bila layak, dan hubungan dengan crossfade splash yang sudah ada;
- toggle dan slider volume backsound yang sudah ada tetap berlaku;
- nama folder atau lagu yang ditampilkan di Kustomisasi Audio, cara mengganti dan kembali ke bawaan, serta pesan bila sumber hilang;
- aturan mutlak lama: **selama berada di dalam player, backsound jangan pernah diputar, baik video berhenti maupun terputar.** Aturan ini juga harus aman terhadap PiP dan background playback: selama video masih aktif di PiP atau latar, backsound tidak boleh ikut berbunyi;
- audio focus, aplikasi di latar, layar mati, dan kapan backsound berhenti atau boleh kembali.

Jangan menyalin seluruh folder lagu ke penyimpanan aplikasi tanpa alasan kuat dan keputusan Veo. Bandingkan akses URI langsung dengan penyalinan, termasuk ruang, privasi, file berubah, dan keandalan izin.

## 4. Matriks interaksi wajib

Planning tidak boleh memperlakukan enam fitur sebagai pulau terpisah. Buat matriks interaksi dan keputusan arsitektur untuk:

- player penuh, mini-player, PiP, dan background playback;
- backsound, splash, audio focus, dan suara video;
- resume, antrean, playlist, dan empat mode putar;
- LOCK, gestur, kontrol otomatis sembunyi, slot kustom, dan panel titik tiga;
- subtitle, trek audio, A-B repeat, kecepatan, mute, rasio layar, rotasi, dan capture;
- data lama, migrasi Room, preferensi lama, dan update menimpa 2.0.0 tanpa menghilangkan playlist, resume, atau pengaturan;
- Android 10 sampai 15, MIUI, izin ditolak, file hilang, codec tidak didukung, dan proses dimatikan sistem.

Tandai konflik yang benar-benar membutuhkan keputusan Veo. Jangan menyelesaikan konflik produk diam-diam lewat pilihan implementasi.

## 5. Bentuk dokumen planning

Dokumen planning wajib memuat:

1. **Ringkasan tujuan dan aturan 2.x.x menuju 3.0.0.**
2. **Hasil audit kode saat ini**, dengan file atau komponen nyata yang menjadi titik sentuh. Bedakan fakta kode, kesimpulan, dan hal yang belum terbukti.
3. **Arsitektur sasaran minimum**, terutama kepemilikan ExoPlayer, lifecycle, service atau session bila diperlukan, akses file, dan penyimpanan. Jelaskan mengapa fondasi itu perlu dan apa yang sengaja tidak dirombak.
4. **Urutan tahap yang direkomendasikan.** Setiap fitur harus menjadi tahap update 2.x.x internal tersendiri, bukan release tersendiri. Pekerjaan fondasi yang belum memberi fitur user harus jelas apakah menempel pada fitur pertama yang membutuhkannya atau menjadi tahap teknis tersendiri, beserta alasannya.
5. Untuk tiap tahap:
   - tujuan dan lingkup persis;
   - yang sengaja tidak termasuk;
   - ketergantungan tahap sebelumnya;
   - file atau area kode yang diperkirakan disentuh;
   - perubahan data, migrasi, izin, manifest, dan dependency bila ada;
   - risiko utama dan cara membuktikannya lebih awal;
   - build, lint, dan tes otomatis yang memang tersedia atau layak ditambah;
   - checklist tes Redmi Note 11 yang konkret: apa yang diketuk, file contoh yang dibutuhkan, dan hasil yang harus terlihat atau terdengar;
   - syarat selesai tahap;
   - titik berhenti aman bila limit habis di tengah tahap;
   - catatan perubahan tahap yang nanti digabung ke release 2.x.x tunggal.
6. **Rencana file contoh tes.** Sebutkan video atau audio contoh yang perlu disiapkan Veo, misalnya MKV multi-audio, subtitle terpisah, video portrait, dan folder lagu. Jangan mengarang bahwa file itu sudah ada di HP Veo.
7. **Rencana minggu stabilitas.** Minggu ini dimulai sesudah release 2.x.x tunggal. Isi pemakaian nyata yang perlu dicatat, cara melaporkan bug agar bisa ditiru, cara menampung perbaikan dan tambahan sebagai calon 3.0.0 tanpa release ketiga, dan gerbang eksplisit sebelum 3.0.0.
8. **Ruang planning lanjutan.** Bagian kosong yang terstruktur untuk tambahan Veo nanti, termasuk cara menyisipkannya sebelum release 2.x.x tunggal atau selama minggu stabilitas tanpa merusak tahap yang sudah selesai.
9. **Ledger status.** Tabel tahap, versi internal yang akhirnya dipakai, commit, hasil tes HP, apakah sudah masuk release 2.x.x tunggal atau calon 3.0.0, dan sisa masalah. Pada awalnya semua belum dikerjakan; jangan mengisi hasil yang belum terjadi.
10. **Pertanyaan keputusan Veo** sesuai bagian 6.

Jangan memberi estimasi waktu yang mengarang. Ukuran tahap boleh dinyatakan kecil, sedang, atau besar berdasarkan lingkup dan risiko, dengan alasan.

## 6. Pertanyaan keputusan

Keputusan fungsional yang belum spesifik wajib ditanyakan, bukan ditebak.

- Kelompokkan pertanyaan per fitur dengan nomor stabil, misalnya `1.1`, `1.2`, `2.1`, dan seterusnya.
- Tiap pertanyaan harus konkret, memberi pilihan yang benar-benar berbeda bila memungkinkan, dampak tiap pilihan, dan rekomendasi Codex.
- Jangan menanyakan hal teknis murni yang bisa diputuskan aman dari kode dan dokumentasi Android. Putuskan itu dalam rencana dan jelaskan alasannya.
- Jangan mengulang keputusan yang sudah dikunci Veo dalam prompt ini.
- Bila suatu pilihan bisa ditunda sampai tahapnya tiba tanpa menimbulkan pengerjaan ulang, tandai kapan keputusan itu paling lambat dibutuhkan.
- Planning tetap harus berguna sebelum semua jawaban masuk: tandai bagian yang bergantung pada keputusan, jangan berhenti hanya dengan daftar pertanyaan.

## 7. Cara kerja implementasi nanti

Tuliskan aturan ini ke dalam planning agar sesi Codex berikutnya tidak perlu menebaknya:

1. Satu fitur atau satu tahap yang disetujui dalam satu waktu. Jangan mencampur fitur berikutnya hanya karena file yang disentuh berdekatan.
2. Sebelum tahap dimulai, verifikasi branch, HEAD, status, keputusan Veo untuk tahap itu, dan ledger planning.
3. Kerjakan langsung sesuai keputusan branch yang Veo berikan saat implementasi dimulai. Prompt planning ini tidak memberi izin membuat branch, commit, atau push.
4. Gunakan APK profile R8 untuk penilaian animasi dan pemakaian di HP, bukan debug saja, kecuali tahap itu memang membutuhkan debug untuk diagnosis.
5. Sesudah build, lint, dan tes yang relevan, berhenti dengan checklist HP. Jangan menyatakan fitur selesai sebelum Veo mengujinya.
6. Bila tes gagal, perbaiki tahap yang sama. Jangan lanjut ke fitur berikutnya dengan bug yang diketahui kecuali Veo secara eksplisit menundanya dan ledger mencatatnya.
7. Sesudah Veo menyetujui tahap, barulah versi 2.x.x internal tahap itu dikunci dan commit serta push dilakukan atas perintahnya. Jangan membuat tag, APK release bertanda tangan, atau GitHub Release pada tahap fitur.
8. Sesudah semua update 2.x.x selesai dan lulus tes, barulah Veo dapat memerintahkan satu release 2.x.x final dan membuat APK release bertanda tangannya sendiri. Sesudah itu masuk minggu stabilitas; perbaikan dan tambahan selama minggu itu menjadi calon 3.0.0, bukan release lain.
9. Perbarui ledger dan dokumen repo yang memang harus sinkron pada tahap yang sama. Jangan memasukkan riwayat chat, rahasia, path lokal absolut, atau bahan signing ke repo.
10. Bila limit menipis, berhenti pada titik aman yang sudah direncanakan dan laporkan persis file yang berubah, yang sudah terbukti, yang belum, dan langkah berikutnya. Jangan memaksakan fitur setengah jadi masuk release 2.x.x final atau 3.0.0.

## 8. Laporan akhir run planning

Sesudah dokumen planning selesai, berhenti dan laporkan:

- titik awal Git yang terverifikasi;
- lokasi dokumen planning;
- urutan tahap yang direkomendasikan dan alasan singkatnya;
- fondasi arsitektur terbesar yang dibutuhkan;
- dependency atau izin baru yang mungkin diperlukan;
- jumlah pertanyaan keputusan dan keputusan paling penting yang harus dijawab sebelum tahap pertama;
- file contoh tes yang perlu disiapkan Veo;
- konfirmasi tidak ada kode aplikasi, versi, commit, push, tag, atau release yang diubah.

Jangan mulai implementasi tahap pertama dalam run ini, walaupun rencananya terlihat jelas.
