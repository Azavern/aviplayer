**Kelompok Audio siap diuji di Redmi Note 11.** Perubahannya ada di working tree `main`, di atas baseline `2923973b2430779f919002b5f63272818be0ea57`. [APK debug](../../../../app/build/outputs/apk/debug/app-debug.apk)

Splash Canvas memakai `splash.wav` asli. Tab **Audio** di Kustomisasi menyediakan sakelar dan slider volume aplikasi untuk suara splash dan musik latar. Keduanya bawaan aktif pada 50%, tersimpan terpisah, dan suara splash bisa dites dari tab tersebut.

Crossfade splash dan loop musik memakai satu keluaran audio. Analisis aset menemukan hening di awal dan akhir MP3, jadi loop memakai rentang putar **0,50–174,25 detik** dengan overlap **0,75 detik**. WAV diselaraskan ke laju keluaran saat diputar. Kedua aset di APK identik byte demi byte dengan sumbernya. Musik latar berhenti saat masuk player, saat aplikasi masuk background, saat layar mati, atau saat fokus audio diambil. Dari player, musik baru boleh kembali setelah video dilepas.

### Verifikasi

- `gradle --offline --console=plain assembleDebug` lulus.
- `gradle --offline --console=plain --max-workers=1 --no-parallel lintDebug` lulus dengan **0 error dan 25 warning**, sama dengan baseline. `git diff --check` juga lulus.
- Pemeriksaan Kotlin sementara lulus untuk resampling WAV asli, delapan sambungan loop sintetis, default 50%, sakelar, dan batas gain. Pemeriksaan ini belum membuktikan sinkronisasi, kualitas sambungan loop, atau perilaku fokus audio di HP.

### File yang berubah

- Pemutaran dan lifecycle — `AppAudioManager.kt`, `AppAudioLifecycle.kt`, `LoopingPcm.kt`, `PcmPlayback.kt`, `MainApplication.kt`, `SplashActivity.kt`, dan `SplashScreen.kt`.
- Pengaturan dan UI — `AudioConfig.kt`, `PreferenceDataSource.kt`, `SettingsRepository.kt`, `Constants.kt`, `CustomizationUiState.kt`, `CustomizationViewModel.kt`, `CustomizationScreen.kt`, `AudioEditor.kt`, dan `strings.xml`.
- Dokumentasi dan aset — `UI.md`, `res/raw/splash.wav`, dan `res/raw/waiting_for_the_kettle.mp3`.

### Checklist Redmi Note 11

1. Buka aplikasi dari kondisi tertutup. Dengarkan sinkronisasi splash dan peralihan ke musik latar. Ulangi dengan mengetuk splash lebih awal dan dengan skala animasi sistem nol.
2. Di tab **Audio**, coba kedua sakelar, volume 0% dan 100%, serta **Tes suara splash**. Mulai ulang aplikasi dan periksa kedua nilai tersimpan secara terpisah. Coba tab dengan font sistem besar dan tema yang biasa dipakai.
3. Biarkan musik latar berjalan sekitar **6 menit** agar melewati dua sambungan loop. Dengarkan apakah ada jeda, klik, atau suara dobel.
4. Masuk player dan coba saat video baru dibuka, diputar, dijeda, diputar sambil rotasi, dan selesai. Musik latar harus tetap diam. Keluar dan periksa musik kembali meski mini-player masih terlihat.
5. Tekan Home, matikan layar, lalu kembali. Coba juga saat musik aplikasi lain sudah berjalan, saat ada telepon bila aman, serta saat headset atau Bluetooth dilepas.

Saya berhenti di checkpoint ini menunggu hasil tes Veo. Tidak ada commit, push, branch baru, MP4, proyek Remotion, tag, rilis, atau kenaikan versi.