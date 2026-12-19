Ketiga fase selesai dan sudah **commit + push terpisah**. `main` sama dengan `origin/main`; working tree bersih.

| Fase | Commit | APK profile |
|---|---|---|
| Ikon 2.10.1/code18 | `f54e784c456ecf6e3843ec1e808334d1d06b3d5f` | [aviplayer-2.10.1-code18-profile-icon-folder.apk](../../../../app/build/checkpoints/apk/aviplayer-2.10.1-code18-profile-icon-folder.apk) |
| Durasi 2.11.0/code19 | `c60808dd9ed1cc423660742aaccf5858caf504f6` | [aviplayer-2.11.0-code19-profile-durasi-playlist.apk](../../../../app/build/checkpoints/apk/aviplayer-2.11.0-code19-profile-durasi-playlist.apk) |
| Today 2.12.0/code20 | `118a2654f5aba0add91ec914b360bada46bd1b27` | [aviplayer-2.12.0-code20-profile-today.apk](../../../../app/build/checkpoints/apk/aviplayer-2.12.0-code20-profile-today.apk) |

Semua fase lulus `assembleDebug`, `lintDebug`, `assembleProfile`, probe terfokus, dan `git diff --check`. Lint terakhir: **0 error, 32 warning, 1 hint**.

Contoh ukuran kotak ikon pada viewport 360dp, kolom 1/2/3/4: **32→68,8; 40→154,56; 43,73→100,59; 24→72dp**.

Checklist gabungan Redmi:

1. Pasang code20 tanpa uninstall; periksa playlist, resume, pengaturan, dan pilihan kolom tetap.
2. Uji ikon 1/2/3/4 kolom, nama panjang, tekan-tahan, guliran, dan font besar.
3. Uji durasi permanen/preset/custom, perpanjang/batalkan, serta kedaluwarsa saat antrean berjalan. File asli harus tetap.
4. Uji Today dengan video baru bertanggal **Ditambahkan** valid, refresh tanpa duplikat, hapus/buat ulang, tengah malam, dan perubahan zona. Tanggal kosong memang dikecualikan.
5. Uji auto-remove ON/OFF, selesai/Next/replay, PiP/audio latar, Pulihkan, dan ketiga pilihan Simpan Playlist.

Ledger diperbarui; **ketiga checkpoint baru masih menunggu tes Redmi**. Rincian file dan pemeriksaan tersedia di [025](answer_025.md), [026](answer_026.md), dan [027](answer_027.md).