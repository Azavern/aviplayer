`main` lokal dan `origin/main` sudah sama di `2923973b2430779f919002b5f63272818be0ea57`. **Rekomendasi untuk checkpoint pertama: pertahankan splash Canvas dan gunakan `splash.wav` apa adanya setelah Veo menyetujui tahap audio.** Belum ada bukti bahwa MP4 mempercepat cold start atau mengurangi jank di Redmi Note 11.

### Tahap 1 — Git dan verifikasi

Tujuh file yang disetujui masuk satu commit, `fix: preserve the top-bar lock position`. Pemeriksaan tiga file yang sebelumnya untracked tidak menemukan rahasia, kredensial, atau path lokal absolut. `assembleDebug`, `lintDebug`, `git diff --check`, dan `git diff --cached --check` lulus. Lint mencatat **0 error dan 25 warning**.

Merge ke `main` berjalan fast-forward dan push berhasil tanpa force-push. Branch fitur lokal sudah dihapus setelah hash GitHub terverifikasi. Branch fitur tidak ada di origin. Working tree `main` bersih.

### Checkpoint 1 — Canvas versus MP4 bermusik

`ffprobe` membaca kedua aset langsung dari `dariku/audio/`.

| Aset | Format dan codec | Durasi | Sample rate | Kanal | Ukuran |
|---|---|---:|---:|---|---:|
| `splash.wav` | WAV, PCM `pcm_s16le` 16-bit | 3,000000 dtk | 48.000 Hz | 2, stereo | 576.044 byte |
| `Waiting_for_the_Kettle.mp3` | MP3, codec MP3 | 177,815458 dtk | 44.100 Hz | 2, stereo | 4.275.341 byte |

WAV sesuai format PCM 16-bit yang didukung Android, dan Media3 mendukung kontainer WAV serta MP3. Durasinya pas dengan 3 detik tampilan Canvas yang ditetapkan kode. Sinkronisasi awal suara dan perilaku saat splash dilewati masih perlu diuji setelah audio diimplementasikan. [Format Android](https://developer.android.com/media/platform/supported-formats) · [Format Media3](https://developer.android.com/media/media3/exoplayer/supported-formats)

| Aspek | Temuan |
|---|---|
| **Ukuran APK dan aset** | Gambar Canvas sekarang tidak memerlukan aset video terpisah. Menambahkan WAV dan backsound menyumbang **4.851.385 byte aset mentah**. Sebagai perkiraan, MP4 3 detik dengan video 1–4 Mb/s dan AAC 128 kb/s menyumbang **423.000–1.548.000 byte** sebelum overhead kontainer. MP4 di ujung bawah bisa lebih kecil daripada WAV, jika track tertanam menggantikan WAV. Backsound tetap 4.275.341 byte pada kedua opsi. Ukuran APK akhir dan kualitas MP4 belum diukur. |
| **Cold start dan beranda siap** | Canvas memakai penjadwalan frame Compose, dengan **3 detik sejak frame pertama pada loop animasi** sebagai durasi normal. Ketuk atau skala animasi sistem nol bisa mempercepat perpindahan. MP4 menambah persiapan sumber, decoder dan surface sebelum frame video pertama bisa tampil. Waktu frame pertama aplikasi dan waktu daftar beranda siap perlu diukur terpisah. Angka 3 detik di kode bukan hasil pengukuran startup. [Metrik startup Android](https://developer.android.com/topic/performance/issues/launch-time) |
| **CPU, GPU, memori, dan ketajaman** | Canvas menggambar ulang path, gradien, dan efek cahaya tiap frame. Itu berpotensi membebani rendering, tetapi artwork tetap tajam saat diskalakan. MP4 dapat mengurangi kerja gambar per frame jika memakai decoder hardware. Ia juga memakai buffer decoder dan komposisi surface, serta ketajamannya bergantung pada resolusi sumber dan skala. Launcher saat ini dikunci potret. Tidak ada hasil pengukuran CPU, GPU, memori, atau frame lambat pada Redmi Note 11 untuk kedua jalur. [Pengukuran jank Android](https://developer.android.com/topic/performance/issues/render) |
| **Preload, sinkronisasi, dan lifecycle** | Canvas menjalankan preload MediaStore di latar bila izin sudah ada. Jika splash dilewati sebelum pemindaian selesai, beranda dapat memuat sendiri. MP4 memberi satu timeline untuk gambar dan suara, tetapi menambah jalur penyiapan, penanganan gagal decode, dan pelepasan decoder saat selesai, dilewati, atau masuk background. Jalur MP4 juga perlu menjaga perpindahan ke beranda tetap terjadi saat pemutaran gagal. Canvas dengan WAV tetap membutuhkan pengelolaan audio, dengan jalur video splash yang sudah ada tetap sederhana. [Lifecycle Media3](https://developer.android.com/media/media3/exoplayer/hello-world#release-the-player) |

**Tes checkpoint di Redmi Note 11** — coba beberapa cold start dengan izin media sudah diberikan, lalu amati jeda sebelum animasi pertama, kelancaran efek penutup, dan apakah daftar video langsung siap atau sempat menampilkan loading. Ulangi dengan mengetuk splash lebih awal dan dengan skala animasi sistem nol. Audio belum terpasang, jadi sinkronisasi dan crossfade belum bisa diuji pada build ini.

Saya berhenti di checkpoint pertama, menunggu keputusan Veo. Evaluasi ini tidak mengubah file, menyalin atau mengonversi audio, membuat MP4, atau memulai implementasi redesign. Tidak ada branch baru, tag, rilis, atau kenaikan versi.