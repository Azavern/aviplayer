**A1 siap dites di Redmi.** Versi internal **2.1.0 (`versionCode` 6)** sudah dicatat di ledger. Pemilih **⋮ → Trek Audio** mengganti trek item aktif selama sesi. Preferensi tersimpan dan switching popup tetap dijadwalkan untuk A2/A3. Pekerjaan masih lokal, tanpa commit atau push.

| APK | Lokasi |
|---|---|
| Baseline **2.0.0 (`versionCode` 5)** dari `041af78` | [APK profile baseline](../../../../app/build/outputs/apk/fixtures/aviplayer-2.0.0-code5-041af78-profile-baseline.apk) |
| A1 **2.1.0 (`versionCode` 6)** | [APK profile A1](../../../../app/build/outputs/apk/profile/app-profile.apk) |

Package dan sertifikat kedua APK profile cocok. Fixture baseline juga terverifikasi tetap identik dengan salinan awal.

**Verifikasi** — `assembleDebug`, `lintDebug`, `assembleProfile` dengan R8, dan `git diff --check` lulus. Lint mencatat 26 peringatan tanpa error, termasuk satu saran KTX pada perubahan ini. Tidak ada suite tes otomatis di repo untuk dijalankan.

**File berubah** — `VideoPlayerManager.kt`, `PlayerEventListener.kt`, `AudioTrackOption.kt`, `PlayerActivity.kt`, `PlayerUiState.kt`, `PlayerViewModel.kt`, `PlayerScreen.kt`, `PlayerSettingsMenu.kt`, `TitleDisplay.kt`, `AudioTrackPicker.kt`, `strings.xml`, `app/build.gradle.kts`, `UI.md`, dan [dokumen planning](../../../plan/PLANNING-road_to_3.0.0.md).

### Checklist Redmi

1. Pasang baseline profile, buat playlist, tinggalkan satu video di tengah, dan ubah satu pengaturan. Timpa dengan A1 **tanpa uninstall**. Periksa ketiga data masih ada.
2. Putar **MKV dengan dua trek audio yang mudah dibedakan**. Buka **⋮ → Trek Audio**, periksa metadata dan penanda trek aktif, lalu pilih trek lain. Ulangi saat dijeda, dibisukan, dan pada 1,5×. Posisi, status putar, mute, dan speed harus tetap.
3. Pindah ke video berikutnya lalu kembali. Pastikan item tujuan memakai trek bawaannya. Ulangi dengan perpindahan cepat, lalu aktifkan LOCK dan pastikan pemilih tidak bisa dibuka.
4. Coba video satu trek dan tanpa audio. Jika ada sampel dengan trek tidak didukung, pastikan trek itu nonaktif dan alasannya terlihat.

**Fixture dan bukti yang masih dibutuhkan** — MKV multi-audio, video satu trek dan tanpa audio, serta sampel yang treknya bisa dipilih tetapi gagal saat dekode. Sampel terakhir diperlukan untuk membuktikan fallback satu kali di Redmi. Upgrade in-place, pergantian trek, dan fallback masih menunggu tes perangkat.