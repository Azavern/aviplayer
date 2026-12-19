# Durasi playlist — 2.11.0 / code19

Fase kedua batch ikon → durasi → Today. Baseline bersih `main = origin/main`: `f54e784c456ecf6e3843ec1e808334d1d06b3d5f`. **BELUM TES REDMI**; tidak memakai emulator.

## Hasil

- Playlist biasa memakai satu nullable `expiresAt` pada entitas yang sama; null berarti permanen, termasuk seluruh playlist lama. Room schema 6→7 memakai AutoMigration yang menghasilkan tepat `ALTER TABLE playlists ADD COLUMN expiresAt INTEGER DEFAULT NULL`. Schema 7 diekspor oleh KSP, bukan disunting manual. Tidak ada migrasi destruktif.
- FAB, buat baru dari Tambah ke Playlist satu video, dan pilihan massal memakai dialog nama/durasi yang sama: Permanen, 1/3/7/30 hari, custom tanggal+jam lokal (`yyyy-MM-dd HH:mm`). Playlist NN otomatis tetap null/permanen. Daftar dan detail menampilkan tanggal/jam/zona kedaluwarsa atau Permanen.
- Edit Playlist tersedia dari menu kartu serta ikon Edit di detail. Timestamp lama dipertahankan sampai pilihan diubah; preset/custom mengubah atau memperpanjang, Permanen membatalkan expiry. Preset berarti hari kalender lokal dari waktu simpan, dengan resolusi jam mengikuti zona sistem pada DST. Custom ketat, wajib masa depan, menolak tanggal/jam tidak sah dan gap DST; saat overlap DST memakai offset pertama. Repository memvalidasi kembali batas masa depan.
- Satu timer proses selama ada Activity terlihat mengikuti expiry terdekat dan invalidasi playlist. Foreground, daftar/tab/detail, serta broadcast perubahan jam/zona memeriksa ulang. Ketika aplikasi berhenti, tidak ada layanan/alarm baru; deadline diperiksa lagi saat aktif. Timestamp tetap absolut ketika zona berubah; label memakai zona saat ditampilkan.
- Penghapusan hanya baris playlist dan entri melalui foreign-key CASCADE. Tidak ada pemanggilan operasi file/media atau PlaybackSession dari monitor. Antrean, sesi, resume, dan video tetap. Ketika induk hilang, pemuatan pemilih dibatalkan dan state pemilih dikosongkan meskipun busy; hasil write terlambat diabaikan bila induk/pemilih sudah berganti. Add/edit menolak target yang sudah lewat batas meskipun timer belum mengeksekusi penghapusan.
- State busy dan revision hasil simpan berada di HomeUiState/ViewModel; dialog memakai rememberSaveable untuk nama, pilihan, custom, error dan revision awal. Input, simpan, dan dismiss terkunci selama write; kegagalan mempertahankan input dan hasil memakai pesan pustaka yang sudah ada. Revision sukses dirancang menutup dialog yang dipulihkan setelah perubahan konfigurasi. Ini hasil tinjau kode, belum bukti runtime Redmi; orientasi Home portrait baseline tidak diubah.

## Verifikasi

Gerbang sumber final **lulus**: Gradle 9.6.1 lokal, JBR Android Studio, Android SDK lokal; `:app:assembleDebug :app:lintDebug :app:assembleProfile --offline --console=plain` → **BUILD SUCCESSFUL in 11m 18s**, 101 actionable tasks (29 executed, 72 up-to-date), exit 0. Log final: `app/build/g1-final3.log`. Lint final **0 error, 32 warning, 1 hint**. Tidak ada sumber diubah selama pemeriksaan final berjalan. Sandbox pipe pernah menolak proses lokal; eksekusi memakai eskalasi yang disetujui tanpa mengubah konfigurasi.

APK final `app/build/outputs/apk/profile/app-profile.apk`: **10.736.023 byte**, delta **+20.596 byte** dari ikon code18 (**10.715.427 byte**). `aapt2 dump badging/xmltree` memverifikasi package `com.azavern.aviplayer`, versionName **2.11.0**, versionCode **19**, minSdk **29**, targetSdk **35**, `profileable shell=true`, `debuggable` tidak disetel (default false). `apksigner verify --print-certs` lulus pada APK final dan baseline ikon: digest sertifikat publik SHA-256 sama, `16590fe12780d9a0733c0166f929ed2e72490608c04d979b70dd49f94929df40`. Tidak membaca bahan signing. Peringatan native-access dari JBR/apksigner bukan kegagalan verifikasi. Bukti metadata pada `app/build/g1-verification/apk-final.log` dan hasil pemeriksaan agen utama.

Probe berada di `app/build/g1-verification/` (ignored). `verify.ps1` mengompilasi ulang probe Java terhadap kelas debug final + cache Kotlin stdlib/coroutines dan android.jar lalu menjalankan seluruh probe. **91 checks lulus**, exit 0; log `probes-final.log`.

- `python app/build/g1-verification/migration_probe.py`: **17 checks lulus**. Menggunakan schema 6 aktual, SQL AutoMigration generated dan query DAO aktual pada SQLite desktop in-memory: field baru satu-satunya perubahan schema; playlist lama tetap null; entri lama tetap; batas `<`/`=`/`>`; perpanjangan dan pembatalan; expiry idempoten; CASCADE hanya entri terkait; playback_state tetap; foreign_key_check bersih; stale edit tidak menghidupkan kembali playlist. Ini bukan uji migrasi Room di perangkat atau bukti sesi fisik.
- `PlaylistExpiryProbe.java` dikompilasi dengan `javac` dan dijalankan pada kelas Kotlin debug + Kotlin stdlib terpasang: **21 checks lulus** untuk preset 1/3/7/30, jam lokal, hari DST 23/25 jam, input tanggal/jam ketat, gap ditolak dan overlap deterministik. Percobaan pertama sebelum output kelas debug tersedia gagal classpath; pengulangan setelah kompilasi lulus.
- Build debug awal lulus. `g1-final2.log` lulus seluruh debug/lint/profile dalam 6m 2s sebelum koreksi overlay terakhir; ini bukan gerbang sumber final. Percobaan gabungan pertama setelah refactor callback gagal deklarasi ID rename ganda; akar kesalahan dikoreksi tanpa melonggarkan konfigurasi. Hanya hasil pemeriksaan terhadap sumber final yang menjadi gerbang fase.
- Delta lint terhadap baseline code18 (29 warning): **+3 warning dan +1 hint**, tanpa error. Tambahan: `PluralsCandidate` pada label `%d hari`; dua `UnusedResources` pada `playlist_rename_title` dan `playlist_menu_rename` yang digantikan Edit Playlist; hint `AutoboxingStateCreation` menyarankan mutableIntStateOf untuk pilihan dialog. Tidak menonaktifkan pemeriksaan atau mengubah konfigurasi. Perbandingan memakai ID+pesan sehingga perubahan nomor baris tidak dihitung delta; skrip `lint_delta.py` tersedia di folder probe. Laporan lint yang terbaca saat proses awal belum selesai masih menunjukkan baseline; angka yang dipakai adalah laporan sesudah task lint selesai.
- `StreamingAudioProbe` **27** dan `BundledAudioProbe` **26 checks lulus** terhadap kelas debug final: regresi streaming PCM, loop/skip/seek/resume serta mapping grid1/2/3/4 dan splash WAV tidak berubah. Tidak menambah framework/dependency tes.
- `git diff --check` **lulus** sesudah seluruh berkas final selesai. Ledger/probe/log/APK tetap ignored; answer026 terlacak melalui pengecualian yang sudah ada. Tidak ada hasil build/cache dalam daftar file yang akan diserahkan.

## Berkas dan identitas fase

Berkas tracked: `UI.md`, `app/build.gradle.kts`, `MainApplication.kt`, `data/db/AppDatabase.kt`, `data/db/dao/PlaylistDao.kt`, `data/db/entity/PlaylistEntity.kt`, `data/model/Playlist.kt`, `data/repository/PlaylistRepository.kt`, `data/repository/PlaylistExpiryMonitor.kt`, `utils/PlaylistExpiry.kt`, `ui/home/HomeUiState.kt`, `ui/home/HomeViewModel.kt`, `ui/home/components/HomeScreen.kt`, `ui/home/components/PlaylistScreen.kt`, `ui/home/components/PlaylistDetailScreen.kt`, `res/values/strings.xml`, schema `app/schemas/com.azavern.aviplayer.data.db.AppDatabase/7.json`, dan laporan ini. Semua path sumber relatif ke `app/src/main/java/com/azavern/aviplayer/` kecuali yang lengkap dan resource relatif `app/src/main/`.

Ledger lokal `docs/plan/PLANNING-road_to_3.0.0.md` diperbarui tetapi tetap ignored. Pengecualian `.gitignore` untuk answer025–027 sudah ada dari fase ikon; fase ini tidak mengubahnya. Tidak mengubah dependency, izin, signing, local.properties, audio, ikon, atau Today. Tidak commit/push/tag/release oleh subagent.

APK raw: `app/build/outputs/apk/profile/app-profile.apk`. Tujuan sesudah commit/push oleh agen utama: **`app/build/checkpoints/apk/aviplayer-2.11.0-code19-profile-durasi-playlist.apk`**. Subagent tidak melakukan rename.

Commit fase yang memuat laporan ini diperoleh lewat:

```powershell
git log --diff-filter=A -1 --format=%H -- docs/codex/answer/001/answer_026.md
```

Hash literal commit yang memuat laporan tidak dapat ditanam dalam laporan yang sama tanpa mengubah hash. Baseline penuh tercatat di atas; agen utama menyampaikan hash final sesudah commit/push.

Konflik dokumen: planning lama menyatakan posisi/preset G1 belum diputuskan, sedangkan instruksi batch terbaru menetapkan sesudah ikon sebelum Today dan Permanen/1/3/7/30/custom. Mengikuti instruksi terbaru; ledger lokal diperbarui. PRD/blueprint lama tidak menjelaskan expiry; keputusan batch ini menjadi kebutuhan aditif. Tidak ada keputusan scope lain yang diperlukan.

## Checklist Redmi — belum diuji agent

1. Pasang code19 menimpa code18 tanpa uninstall. Playlist dan entri lama tetap, semuanya Permanen; pengaturan, backsound, pilihan kolom dan resume tetap.
2. Buat playlist lewat FAB, Tambah ke Playlist satu video, serta pilihan massal; coba semua preset dan custom. Putar dari seleksi otomatis membuat Playlist NN Permanen. Restart dan periksa timestamp tersimpan.
3. Edit playlist kosong dan berisi dari kartu/detail: ubah nama saja mempertahankan deadline; perpanjang; batalkan menjadi Permanen. Coba input kosong, tanggal mustahil, tanggal lampau, serta menit/jam tidak valid. Error tidak menghapus input. Ketuk Simpan cepat berulang; tidak ada duplikat. Uji perubahan konfigurasi/font atau resize saat dialog terbuka dan simpan berlangsung bila OS mendukung. Home baseline dikunci portrait di Manifest; tidak ada perubahan orientasi Home dalam fase ini.
4. Buat dua playlist custom beberapa menit ke depan. Biarkan daftar dan detail/pemilih terbuka hingga deadline, termasuk ketika pemilih sedang menulis. Playlist hilang dan overlay menutup dengan baik; playlist lain tetap.
5. Tutup/minimalkan aplikasi melewati deadline lalu buka lagi. Ubah jam maju/mundur dan zona ketika aplikasi terlihat; verifikasi timer dijadwalkan ulang, deadline absolut tetap dan tampilan zona diperbarui saat masuk layar lagi.
6. Putar antrean dari playlist berdurasi, lalu biarkan playlist kedaluwarsa sambil player terlihat atau PiP. Video saat ini dan Next/Prev mengikuti snapshot antrean yang sama. Kembali ke Home: playlist hilang, mini-player/sesi tetap. Periksa file asli masih di folder dan dapat diputar; resume tetap.
7. Coba font sistem besar, tema terang/gelap/AMOLED, keyboard terbuka, nama panjang dan tanggal custom; uji perubahan konfigurasi/resize Home bila OS mendukung. Uji portrait/landscape player serta PiP ketika playlist kedaluwarsa. Dialog dapat digulir dan label expiry terbaca. Regresi ikon fase sebelumnya serta backsound tetap perlu verifikasi fisik.

Batas: belum ada render/gestur/rotasi/Room migrasi atau deadline nyata di Redmi, vendor lain, maupun seluruh API29–35. Probe desktop dan build tidak menggantikan pemeriksaan ini.
