**A3 siap diuji di Redmi Note 11.** AviPlayer sekarang memakai satu host popup untuk panel titik tiga dan Trek Audio. Back dan ketukan di luar popup mengikuti riwayat popup. Pada tiga ketukan, video yang sedang pause baru dilanjutkan setelah popup dan kontrol selesai menghilang. Pilihan trek dan cakupan A2 tetap tersedia.

- [APK profile A3 2.3.0, versionCode 8](../../../../app/build/outputs/apk/profile/app-profile.apk)
- [APK profile A2 2.2.0 untuk fixture upgrade](../../../../app/build/outputs/apk/fixtures/aviplayer-2.2.0-code7-profile-a2.apk)

Package dan sertifikat kedua APK cocok. Pasang A3 langsung di atas A2 tanpa uninstall.

**Verifikasi.** `assembleDebug`, `assembleProfile` dengan R8, dan `git diff --check` lulus. `lintDebug` lulus dengan 27 peringatan dan 0 error. Uji terfokus lulus untuk penundaan aksi satu dan dua ketukan, aksi langsung pada ketukan ketiga, ketukan lambat yang terbaca terpisah, dan pembatalan hitungan.

**File berubah**

- Host dan state baru — `PlayerPopupHost.kt`, `PlayerPopupState.kt`, `PopupTapSequence.kt`.
- Integrasi UI — `PlayerScreen.kt`, `PlayerSettingsMenu.kt`, `AudioTrackPicker.kt`, `TitleDisplay.kt`, `TitleStyleEditor.kt`.
- Integrasi pemutaran — `PlayerActivity.kt`, `PlayerViewModel.kt`, `VideoPlayerManager.kt`.
- Versi dan dokumentasi — `app/build.gradle.kts`, `UI.md`, dan [ledger planning lokal](../../../plan/PLANNING-road_to_3.0.0.md).

**Checklist Redmi Note 11**

1. Buka **⋮ → Trek Audio**. Pastikan hanya pemilih trek yang terlihat dan kontrol player tidak menghilang otomatis. Ketuk luar sekali untuk kembali ke panel, lalu sekali lagi untuk menutupnya. Ulangi dengan Back. Back saat popup tertutup harus keluar dari player seperti biasa. Jika memakai TalkBack, cek fokus kembali ke baris Trek Audio lalu tombol ⋮.
2. Dari Trek Audio, ketuk luar dua kali. Coba saat video pause dan saat berjalan. Semua popup harus tertutup, kontrol tetap terlihat, dan status putar tetap sama.
3. Saat pause, ketuk luar tiga kali. Cek urutannya: popup tutup, kontrol hilang, baru video jalan. Saat video sudah berjalan, ulangi dan pastikan tidak ada jeda. Coba juga dengan durasi animasi sistem disetel ke nol.
4. Coba ketukan lambat, rangkaian empat ketukan atau lebih, drag, dan dua jari di luar popup, termasuk saat transisi. Pastikan sentuhan tidak memicu seek, pause, atau gestur player. Tekan Back atau Home saat satu ketukan masih menunggu dan pastikan aksinya batal.
5. Aktifkan LOCK dan pastikan popup tidak bisa dibuka. Setelah membuka LOCK, uji ganti trek, Auto, cakupan File ini/Folder ini/Global, dan trek tanpa kode bahasa. Pastikan preferensi A2 masih terbaca setelah upgrade.

Urutan animasi, fokus aksesibilitas, dan pemasangan di atas A2 masih menunggu tes Redmi. Regresi penutupan stack saat masuk PiP dicatat untuk tahap D. Perubahan A3 masih lokal di `main`, tanpa commit, push, tag, atau release.