Komit patch AviPlayer yang sudah selesai dan sudah dites Veo di Redmi Note 11 dengan hasil "semua aman". Ini tugas commit lokal saja. Jangan mengubah kode, jangan redesign UI, jangan push, merge, rebase, membuat tag/release, menaikkan versi, atau membangun APK release.

Kamu bekerja dari root repo `aviplayer`. Branch yang diharapkan `feat/aviplayer-update-2026-12-14`, dengan HEAD sebelum commit `0a54484bf0d6d132295ac9cdfbdc23b3b54f773f` (v1.2.0). Verifikasi root Git, branch, HEAD, dan `git status --short` lebih dulu. Bila branch atau HEAD berbeda, berhenti dan laporkan. Jangan fetch/pull untuk memperbaikinya.

Patch yang boleh masuk commit hanya update yang baru dites:

- revisi `AGENTS.md` dan `.gitignore`;
- font bundel Manrope + Inter, kedua TTF di `app/src/main/res/font/`, dan kedua teks OFL di `licenses/`;
- `SCREEN_RATIO` fit ↔ fill dan pertukaran slot bebas;
- perbaikan pita gesture atas/bawah dan kurva drag-seek;
- durasi double-tap 5/10/15/30 + kustom 1–180 detik per arah;
- detail folder tetap di tab Folder;
- file kode dan resource yang memang berubah untuk pekerjaan di atas.

Jangan masukkan, ubah, hapus, atau ignore dua hal yang masih menunggu review terpisah:

- `app/schemas/`
- `gradle/gradle-daemon-jvm.properties`

Folder lokal ter-ignore `/docs/` dan `/dariku/`, output build, `app/release/`, `.idea/`, `local.properties`, bahan signing, kredensial, dan folder di luar repo juga tidak boleh disentuh atau masuk commit. Jangan membuka isi `local.properties` atau bahan signing.

Sebelum staging, cocokkan seluruh status dan diff dengan scope di atas. Bila ada perubahan tracked atau untracked lain yang tidak bisa dipastikan bagian patch ini, berhenti dan laporkan path-nya; jangan membuang, men-stash, atau ikut mengomitkannya. Perubahan yang hanya muncul karena Android Studio juga jangan diselundupkan ke commit.

Jangan pakai `git add .` atau `git add -A`. Stage hanya path patch yang diniatkan secara eksplisit. Sesudah staging:

1. Periksa `git diff --cached --name-status` dan pastikan `app/schemas/`, `gradle/gradle-daemon-jvm.properties`, output build, file lokal, dan rahasia tidak ada.
2. Jalankan `git diff --cached --check`.
3. Pindai nama file dan diff teks ter-stage untuk password, token, private key, path absolut laptop, dan nama pengguna Windows. Kedua TTF font memang biner yang diniatkan; biner lain tidak boleh ikut.
4. Pastikan kedua TTF dan kedua lisensi OFL benar-benar ter-stage.

`assembleDebug` dan `lintDebug` sudah lulus sebelum tes HP, jadi tidak perlu mengulang build bila diff masih patch yang sama.

Buat satu commit lokal dengan pesan:

```text
feat: add bundled fonts, screen ratio, and gesture fixes

Revise repository guidance, bundle Manrope and Inter, enable fit/fill
with freely swappable controls, fix edge gestures and drag seeking,
add custom double-tap durations, and keep folder details in the Folder tab.
```

Sesudah commit, verifikasi hash dan pesan commit, `git show --stat --oneline HEAD`, serta `git status --short`. Status akhir yang diharapkan hanya menyisakan `app/schemas/` dan `gradle/gradle-daemon-jvm.properties` sebagai untracked, selain file yang memang diabaikan Git.

Laporan akhir cukup sebutkan branch, hash commit penuh, jumlah file yang dikomit, hasil pemeriksaan staging, dan sisa status. Tegaskan tidak ada push, merge, tag, release, atau perubahan kode dalam tugas commit ini.
