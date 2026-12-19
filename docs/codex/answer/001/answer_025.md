# Ikon folder — 2.10.1 / code18

Fase pertama batch ikon → durasi → Today. Baseline bersih `main`, sama dengan `origin/main`: `485d167c3feaf1bc8b8107bc5821d96f5a3e12ce` (F 2.10.0/code17).

## Hasil dan ukuran

- Ikon 2/3/4 kolom sekarang memakai seluruh lebar konten sel. Inset tiap sisi mengikuti 4% lebar sel, minimum 4dp dan maksimum 12dp. Batas ikon 56dp pada mode 3 dihapus; ini membesarkan gambar folder itu sendiri.
- Mode 1 tetap baris agar nama/jumlah mudah dipindai. Ikon mengikuti 20% lebar sel, minimum 48dp dan maksimum 96dp. Pada 2/3/4 kolom teks terpusat dan nama maksimum dua baris dengan elipsis. Jumlah video boleh membungkus mengikuti font sistem; tinggi kartu tidak dikunci.
- Pilihan tersimpan dan default 4 tidak diubah. Callback buka/tekan-tahan, interaktivitas, key path, LazyGridState dan guliran tetap. Area kartu minimum tinggi 48dp tetap; ikon dekoratif tidak menambah kontrol aksesibilitas terpisah.
- Ledger lokal F 2.10.0 ditandai lulus berdasarkan tes Redmi Veo, dengan catatan ikon kecil. **Perbaikan 2.10.1 masih menunggu tes Redmi.**

Ukuran sebelum/sesudah berikut memakai **asumsi viewport konten 360dp**, bukan hasil pengukuran Redmi. Padding grid kiri/kanan 8dp dan jarak antarsel 8dp. Lebar sel `C=(W−16−8×(n−1))/n`. Kotak ikon berbentuk persegi. Definisi `Icons.Filled.Folder` dari source JAR dependency terpasang memiliki viewport 24×24, gambar x=2…22 dan y=4…20; gambar nyata selebar 20/24 dan setinggi 16/24 kotak (sebelum pembulatan raster).

| Kolom | Lebar sel | Sisi kotak lama → baru | Gambar nyata lama (L×T) → baru (L×T), dp |
|---|---:|---:|---:|
| 1 | 344,00 | 32,00 → 68,80 | 26,67×21,33 → 57,33×45,87 |
| 2 | 168,00 | 40,00 → 154,56 | 33,33×26,67 → 128,80×103,04 |
| 3 | 109,33 | 43,73 → 100,59 | 36,44×29,16 → 83,82×67,06 |
| 4 | 80,00 | 24,00 → 72,00 | 20,00×16,00 → 60,00×48,00 |

Rumus lama: 1=32dp, 2=40dp, 3=clamp(0,40C;32;56)dp, 4=24dp. Rumus baru: 1=clamp(0,20C;48;96)dp; 2/3/4=C−2×clamp(0,04C;4;12)dp. Pada 3 kolom contoh di atas, gambar nyata naik sekitar 2,30× per dimensi, dari 33,33% menjadi 76,67% lebar sel. Kesesuaian visual terhadap Mi Video tetap dinilai Veo di Redmi; tidak ada klaim kesamaan piksel dari pemeriksaan geometri.

## Verifikasi

- Perintah build: Gradle 9.6.1 lokal dengan JBR Android Studio dan Android SDK lokal, `:app:assembleDebug :app:lintDebug :app:assembleProfile --offline --console=plain`: **BUILD SUCCESSFUL in 5m 29s**, exit 0, 101 actionable tasks (40 executed, 61 up-to-date). APK debug dan profile R8 berhasil.
- `lintDebug`: **0 errors, 29 warnings**, sama dengan baseline F (delta 0). Tidak ada warning baru akibat perubahan ikon. Log lokal: `app/build/icon-folder-build.log`; hasil lint: `app/build/reports/lint-results-debug.txt`.
- Metadata APK profile dibaca dengan `aapt dump badging` dan `aapt dump xmltree`: package `com.azavern.aviplayer`, versionName `2.10.1`, versionCode `18`, minSdk 29, targetSdk 35; `profileable shell=true`, atribut `debuggable` tidak disetel (default false). `apksigner verify --print-certs` berhasil pada APK baru dan baseline F dengan digest sertifikat publik SHA-256 sama: `16590fe12780d9a0733c0166f929ed2e72490608c04d979b70dd49f94929df40`. Tidak ada bahan signing dibaca. Ukuran APK baru **10.715.427 byte**, sama dengan baseline F (delta 0 byte).
- Probe JVM yang sudah tersedia, dikompilasi ulang lewat `javac` terhadap kelas debug final: `StreamingAudioProbe` **27 checks lulus**, termasuk mapping tersimpan 1/2/3/4 dan default 4; `BundledAudioProbe` **26 checks lulus**, termasuk WAV splash aktual dan loop/seek/EOF. Total **53** pemeriksaan regresi F.
- `app/build/icon-folder-verification/geometry.ps1`: **60 assertion lulus** pada viewport 320/360/393/600/840dp. Memeriksa pembesaran, tidak meluber, lebar gambar grid minimum 73% sel, ruang label baris minimum 180dp, dan lebar target sentuh minimum 48dp. Ini pemeriksaan matematika, bukan render/font/gesture.
- Sandbox awal menolak pipe proses lokal; build dan probe dijalankan melalui eskalasi yang disetujui. Tidak mengubah konfigurasi lint, dependency, wrapper, SDK, maupun sumber signing.
- `git diff --check` lulus. Pemeriksaan ignore memastikan hanya `answer_025.md`–`answer_027.md` menjadi pengecualian: planning, task, answer lama dan dokumen privat lain tetap ignored.

## Berkas dan identitas fase

Perubahan dilacak: `.gitignore`, `UI.md` §5.1, `app/build.gradle.kts`, `app/src/main/java/com/azavern/aviplayer/ui/home/components/FolderGridItem.kt`, dan laporan ini. Ledger lokal `docs/plan/PLANNING-road_to_3.0.0.md` diperbarui tetapi tetap ignored sesuai instruksi. Artefak probe/log/APK tetap di `app/build/` yang ignored.

Nama APK checkpoint: **`aviplayer-2.10.1-code18-profile-icon-folder.apk`**, tujuan `app/build/checkpoints/apk/`. APK dihasilkan sebagai `app/build/outputs/apk/profile/app-profile.apk`; agen utama memindahkan/menamai sesudah commit dan push fase ini, sesuai urutan batch.

Identitas commit fase yang memuat laporan ini diperoleh dengan:

```powershell
git log --diff-filter=A -1 --format=%H -- docs/codex/answer/001/answer_025.md
```

Hash literal commit yang memuat laporan tidak dapat ditanam di file laporan yang sama tanpa mengubah hash commit tersebut. Baseline penuh dicatat di atas; agen utama menyampaikan hash final sesudah commit/push. Subagent fase ini tidak melakukan commit, push, tag, release, atau rename APK.

Konflik dokumen lama: PRD FR-HOME-03 dan blueprint menyebut grid tetap 2 kolom; instruksi terbaru Veo serta UI.md §5.1 menetapkan pilihan 1/2/3/4 dengan default 4. Mengikuti instruksi terbaru dan perilaku tersimpan yang sudah diterima. Tidak ada keputusan produk baru atau perubahan fase durasi/Today dalam implementasi ini.

## Checklist Redmi — belum diuji agent

1. Pasang code18 menimpa code17 tanpa uninstall. Pilihan kolom Veo, playlist, posisi putar dan pengaturan tetap.
2. Pilih 3 kolom: gambar folder harus jelas lebih besar, mendekati skala Mi Video; periksa nama pendek/panjang, elipsis dua baris, dan jumlah video.
3. Coba 1/2/4 kolom, lalu restart. Pilihan terakhir tetap; hanya aksi Reset mengembalikan 4.
4. Ketuk buka, Back/geser keluar folder, tekan-tahan dialog informasi, dan gulir cepat/lambat hingga item terakhir. Periksa mini-player dan navbar tidak menutup target.
5. Uji portrait/landscape, font sistem besar, serta tema terang/gelap/AMOLED. Teks/count tetap terbaca dan tidak tertutup ikon; kartu boleh bertambah tinggi.
6. Regresi singkat backsound bawaan/file/folder dan pemutaran video; fase F sebelumnya dinyatakan lulus Veo.

Tanpa emulator atau perangkat pada fase agent. Perilaku gesture, render font besar, rasio visual terhadap screenshot Mi Video dan performa guliran Redmi belum terbukti oleh build/probe desktop.
