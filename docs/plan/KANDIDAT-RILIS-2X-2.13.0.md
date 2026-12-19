# Kandidat AviPlayer 2.13.0 / versionCode 21

Status: kandidat sudah di-commit sebagai `9fc02547171295e87ecaeaf6d23ce2cb8d732d70` atas persetujuan Veo; menunggu push dan tes Redmi. Baseline main dan origin/main lokal `118a2654f5aba0add91ec914b360bada46bd1b27`. Working tree bersih sebelum perubahan. Versi dipilih Veo sebelum APK kandidat dibuat.

## Penerimaan checkpoint sebelumnya

Veo menyatakan ikon 2.10.1/code18, durasi playlist 2.11.0/code19 dan Today 2.12.0/code20 aman semua di Redmi. Ketiganya lulus pada ledger. Pernyataan tersebut berlaku bagi baseline sebelum perubahan UI/gesture kandidat ini; kandidat code21 membutuhkan tes tersendiri.

## Lingkup kandidat dan keputusan tata letak

- Dialog buat/edit playlist dan kedua jalur Buat Baru dari Tambah ke Playlist memakai komponen yang sama. Label nama terpisah dari field, placeholder, pemilih durasi berbingkai, dropdown di bawah field dengan centang/latar pilihan, Batal serta tombol utama berwarna tema. Selamanya tetap null, preset tetap dihitung ketika menyimpan, deadline lama tidak berubah bila pilihan tidak diedit.
- Custom membuka popup tambahan berisi dropdown Tanggal/Bulan/Tahun/Jam/Menit. Popup boleh digulir dan menyesuaikan font besar. Batal tidak mengganti draft sebelumnya; Tetapkan hanya menerima waktu lokal valid di masa depan. Hari mengikuti panjang bulan/tahun kabisat, gap DST ditolak dan overlap memakai offset pertama seperti sebelumnya. Tahun memakai daftar lazy agar rentang tahun tidak dikomposisi sekaligus.
- Sesudah custom ditetapkan, baris pratinjau Berakhir [hari, tanggal, jam] (waktu lokal) memakai ruang yang telah dicadangkan. Pemilihan custom tidak menambah field ke dialog utama atau mengubah tingginya. Validasi nama kosong/Today dan busy tetap bekerja; kegagalan penyimpanan tetap mempertahankan input.
- Today memakai baris Opsi + chevron di kiri dan tombol Info berikon di kanan, menu restore/save/centang auto-remove, serta dialog Tentang Today. Penjelasan panjang berpindah ke Info. Baris video tetap thumbnail/judul/durasi/X; header Today memakai aksi Putar utama bertema. Aturan DATE_ADDED, day rollover, state seen/exclusion, queue dan salinan tidak diubah.
- Tepi atas/bawah 24dp menahan gesture geser sejak posisi down, termasuk geser setelah hold. Ketukan tidak disaring oleh tepi ini; handler single/double/triple/dan seterusnya tetap memakai jalur yang sama. Tahan diam tetap tersedia. Pita kontrol lama 72dp/124dp tetap menahan drag biasa ketika kontrol terlihat; toleransi 24dp juga aktif ketika kontrol tersembunyi. Sentuhan yang sudah dimiliki tombol/seekbar, LOCK dan host popup tetap mempunyai prioritas.

Sumber visual adalah enam PNG di `docs/codex/task/`. Konflik: gambar custom menampilkan field inline, sedangkan teks brief eksplisit meminta popup tambahan agar dialog utama tidak mengembang. Mengikuti teks brief. Warna mockup tidak disalin; warna dari ColorScheme aktif. PRD/blueprint lama tentang gesture tiga zona, orientasi, folder tetap dua kolom, dan tanpa subtitle/PiP/latar telah digantikan keputusan Veo yang lebih baru; kandidat mempertahankan perilaku baseline yang telah diterima.

## Audit kandidat

| Area | Bukti/gerbang |
|---|---|
| Offline/package/dependency | Package tetap com.azavern.aviplayer. Manifest dan katalog dependency tidak diubah; bandingkan permission APK akhir dengan code20, tanpa INTERNET. |
| Data | Tidak ada perubahan Room entity/DAO/repository, skema tetap 8. DataStore, identitas video, subtitle, trek dan sumber backsound tidak diubah. Durasi memakai helper validasi yang sama; perlu tes upgrade in-place code20 ke21. |
| Playback | Perubahan hanya klasifikasi awal drag pada gesture overlay, bukan session/decoder, timeline, queue, speed levels, PiP/FGS atau audio focus. Jalur ketukan harus identik dengan baseline dalam audit diff. |
| Build | Wajib assembleDebug, lintDebug, assembleProfile R8, probe terfokus/regresi yang tersedia dan git diff --check; hasil aktual sumber final lulus, dirinci di bawah. |
| Signing | Hanya APK debug/profile. Bahan signing release dan local.properties tidak diakses/diubah. Public certificate profile dibandingkan dengan code20 untuk interoperabilitas upgrade. |
| Perangkat | Redmi Note 11 Android12/MIUI saja yang mempunyai bukti baseline. Kandidat belum tes; emulator tidak dipakai sesuai instruksi. Android10/11/13/14/15 tetap belum terbukti di perangkat. |
| Rilis/stabilitas | Tidak ada commit/push/tag/GitHub Release. APK profile kandidat bukan release final. Minggu stabilitas belum dimulai. |

## Catatan rilis 2.x.x — draf untuk Veo

- Trek audio berlapis per video/folder/bahasa global/Auto dan pemilih popup player.
- Subtitle SRT/VTT manual per video dan deteksi dari folder berizin; outline aplikasi dan pilihan Nonaktif tetap diingat. ASS/SSA belum didukung.
- Pengulangan A–B per sesi, PiP, serta audio latar dengan aksi eksplisit dan dua toggle otomatis yang awalnya mati. Home memprioritaskan PiP bila keduanya aktif. LOCK membatasi seek/prev/next, sedangkan pause/play/buka/Stop tetap tersedia dari sistem.
- Pengaturan Umum untuk pilihan intervensi telepon, popup player portrait/landscape, backsound Bawaan/File/Folder dengan streaming dan loop, serta grid folder 1/2/3/4 kolom.
- Urutan Waktu memakai tanggal file Diubah, fallback Ditambahkan; dialog info menampilkan keduanya.
- Playlist biasa dapat permanen atau kedaluwarsa; Today memakai hari lokal dan DATE_ADDED valid saja, dengan restore, auto-remove video selesai dan salinan permanen. Menghapus playlist/entri tidak menghapus file video.
- Kandidat ini merapikan dialog playlist dan Today serta mengembalikan toleransi geser di tepi player.

## Gerbang release dan minggu stabilitas

1. Veo mengetes APK profile code21 di atas profile lama tanpa uninstall/hapus data. Kandidat belum dianggap lulus dari build saja.
2. Sesudah tes kandidat lulus, Veo memutuskan commit/push dan nomor/build release final. Setiap APK baru perlu versionCode lebih tinggi dari seluruh kode yang sudah dialokasikan; code21 sudah dialokasikan walau kandidat gagal.
3. Perpindahan dari profile bertanda debug ke release bertanda Veo memerlukan keputusan tersendiri tentang data. Izin uninstall release2.0.0 di awal tidak berlaku otomatis untuk menghapus instalasi sekarang. Tidak ada export/import atau prosedur pemindahan data yang diklaim tersedia bila belum diimplementasikan dan dites.
4. Veo membuat/menandatangani APK release; agent tidak mengakses kunci. Tes profile ke profile tidak membuktikan upgrade release ke release. Minggu stabilitas mulai setelah release final sungguhan terpasang dan Veo memulai pengamatan.
5. Selama minggu stabilitas, perbaikan dipasang sebagai APK privat buatan/bertanda Veo dengan signer yang sama dan code lebih tinggi, tanpa uninstall/tag/GitHub Release. Perubahan playback/lifecycle/focus/data mengulang pengamatan terdampak; Veo memutuskan kelulusan sebelum 3.0.0.

## Checklist Redmi kandidat

- Pasang code21 di atas code20 tanpa uninstall. Playlist biasa/Today, resume, tema, kolom, slot, trek/subtitle dan sumber audio tetap.
- Buat/edit dari FAB, detail, Tambah ke Playlist satu video dan pilihan massal. Nama kosong nonaktif, Today ditolak. Pilih Selamanya, 1/3/7/30 hari; pilihan ditandai. Ubah nama saja mempertahankan deadline lama.
- Custom: dropdown hari/bulan/tahun/jam/menit, tahun kabisat, tanggal akhir bulan, batas menit, tanggal lampau, Batal/Back di tiap popup, lalu Tetapkan. Dialog utama tidak mengembang, pratinjau lengkap dan waktu lokal benar. Simpan dan buka edit lagi. Double-tap Simpan tidak menggandakan; kegagalan tidak menghapus input.
- Today: Opsi + chevron, Info/Tutup/Back, isi info tiga paragraf, pulihkan/simpan tiga mode/toggle, video rows/X dan Putar Semua. Data, day rollover, auto-remove, restore lalu replay, queue dan file asli tetap seperti code20.
- Player portrait/landscape: mulai drag pada 24dp tepi atas/bawah saat kontrol tampil/sembunyi; jangan seek/ubah volume/kecerahan/speed-lock. Mulai di tengah lalu lewat tepi tetap berjalan. Single/double/triple/multi-tap di ruang tepi yang bukan tombol tetap seperti sebelumnya; saat menyentuh tombol/seekbar kontrol itu yang bekerja. Tahan diam, hold-step di tengah, LOCK dan popup stack 1/2/3 ketukan tetap.
- Font besar, tema Senja/terang/AMOLED/aksen kustom, keyboard dan resize bila tersedia; dropdown tidak terpotong dan bisa digulir. Home tetap portrait baseline; rotasi player tetap tersedia.
- Regresi singkat PiP/audio latar/Stop/recent, panggilan toggle ON/OFF, headset, A–B, subtitle/trek, backsound serta expired playlist saat antrean berjalan. Seek notifikasi ketuk-titik tetap diterima; tidak diubah.

## Hasil aktual dan artefak

- `:app:assembleDebug :app:lintDebug :app:assembleProfile --offline --console=plain` lulus pada sumber final: 3 menit 32 detik, 101 task (25 dijalankan, 76 up-to-date). Log lokal: `app/build/candidate-2.13-final2.log`.
- Lint: **0 error, 32 warning**, tanpa warning baru dibanding code20; hint AutoboxingStateCreation lama hilang karena state pilihan memakai state integer. Empat saran pada iterasi komponen baru sudah diperbaiki sebelum build final, tanpa menonaktifkan lint. Laporan: `app/build/reports/lint-results-debug.html`.
- Probe final lulus: **318 pemeriksaan bernomor** (113 gesture/tanggal aktual; Today cycle48, rules24, SQL26, regresi G1 91, Stop16), ditambah callback Room Kotlin aktual, comparator sort, A–B, pencocokan B2 dan audit sumber. Batas: beberapa pemeriksaan SQL memakai SQLite desktop/simulasi, bukan Android/MIUI. Log: `app/build/candidate-2.13-verification/probes-final2.log`.
- Audit sumber membuktikan cabang ketukan player identik dengan baseline; tidak ada perubahan Room/DataStore/session/decoder/izin/dependency. `git diff --check`, whitespace file Kotlin baru, dan tinjauan diff terhadap rahasia/kredensial/path absolut/riwayat chat lulus. Commit kandidat: `9fc02547171295e87ecaeaf6d23ce2cb8d732d70`.
- APK diarsipkan sebagai `app/build/checkpoints/apk/aviplayer-2.13.0-code21-profile-kandidat-rilis.apk`, **10.813.091 byte**, delta **+20.872 byte** dari profile code20. Metadata package `com.azavern.aviplayer`, versionName2.13.0/code21, minSdk29/target35, profileable shell=true, debuggable=false. Permission sama dengan code20, tanpa INTERNET. Verifikasi signature APK lulus dan sertifikat publik profile sama dengan code20; bahan signing tidak diakses.
- Fixture baseline lama tersedia pada `app/build/outputs/apk/fixtures/aviplayer-2.0.0-code5-041af78-profile-baseline.apk`. Keberadaan fixture bukan bukti uji upgrade langsung2.0.0→2.13.0; jangan downgrade/uninstall instalasi Redmi untuk mengujinya tanpa keputusan Veo.
- Ledger lokal menandai ikon/durasi/Today lulus berdasarkan laporan Veo, sedangkan **kandidat code21 belum dites Redmi**. Tidak ada emulator, release build, tag atau GitHub Release. Upgrade, render portrait/landscape/font besar, interaksi multi-popup dan gesture fisik tetap perlu checklist Redmi. API selain Android12 belum terbukti. Minggu stabilitas belum dimulai.

### Berkas Git yang berubah (12)

1. `UI.md`
2. `app/build.gradle.kts`
3. `app/src/main/java/com/azavern/aviplayer/player/gesture/GestureZoneCalculator.kt`
4. `app/src/main/java/com/azavern/aviplayer/ui/home/components/HomeScreen.kt`
5. `app/src/main/java/com/azavern/aviplayer/ui/home/components/PlaylistDetailScreen.kt`
6. `app/src/main/java/com/azavern/aviplayer/ui/home/components/PlaylistScreen.kt`
7. `app/src/main/java/com/azavern/aviplayer/ui/home/components/PlaylistNameDialog.kt` (baru)
8. `app/src/main/java/com/azavern/aviplayer/ui/home/components/TodayControls.kt`
9. `app/src/main/java/com/azavern/aviplayer/ui/player/components/GestureOverlay.kt`
10. `app/src/main/java/com/azavern/aviplayer/utils/Constants.kt`
11. `app/src/main/java/com/azavern/aviplayer/utils/PlaylistExpiry.kt`
12. `app/src/main/res/values/strings.xml`

Atas izin Veo, laporan, planning dan arsip docs ikut dilacak Git setelah sanitasi path lokal. Seluruh `docs/log/` dan `docs/codex/log/` dikecualikan, tetap tersimpan lokal. Log, probe dan APK berada di `app/build/` yang diabaikan Git. Tidak ada perubahan pada `local.properties`, signing, skema database atau dependency.


## Persetujuan publikasi

Veo mengizinkan commit/push kandidat dan arsip docs dalam commit terpisah. Path lokal disanitasi, log pribadi dikecualikan; audit ulang docs lulus. Izin push tidak menyatakan kandidat lulus tes Redmi. Minggu stabilitas belum dimulai.
