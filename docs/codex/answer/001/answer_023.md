**2.9.0 / code16 sudah di-commit dan push ke `main`:**
`b4f8c54b6a6d2c59209df85ffe861c0e13e81b54`

`HEAD = origin/main`; working tree bersih.

Lulus: `assembleDebug`, `lintDebug` (**0 error, 28 warning**), `assembleProfile` R8, 32 pemeriksaan kebijakan panggilan, regresi sort/A–B/subtitle/audio latar, dan `git diff --check`.

APK: [aviplayer-2.9.0-code16-profile-umum-popup.apk](../../../../app/build/checkpoints/apk/aviplayer-2.9.0-code16-profile-umum-popup.apk)

Ledger **sort 2.7.1 dan E 2.8.0 ditandai lulus** dengan catatan Veo. Seek notifikasi tetap memakai ketuk titik.

Checklist Redmi—pasang menimpa 2.8.0 tanpa uninstall:

1. **Telepon ON, bawaan:** uji telepon biasa dan WhatsApp; perilaku harus seperti E.
2. **Telepon OFF:** berikan izin status telepon, lalu uji dering, jawab, tolak, dan selesai. Video yang bermain harus jeda lalu lanjut.
3. Video yang sebelumnya pause, atau dijeda manual selama panggilan, harus tetap pause setelah panggilan. Coba juga saat video masih memuat.
4. Ulangi pada player penuh, PiP, dan audio latar; coba penolakan/pencabutan izin serta Stop.
5. **Portrait:** periksa urutan, ikon, persen slider, empat mode, audio/PiP, dan ketiga submenu.
6. **Landscape:** dua kolom; collapse/expand lewat chevron, kiri melebar. Pilihan harus bertahan setelah popup dibuka ulang dan aplikasi dimulai ulang; portrait tetap lengkap.
7. Periksa tema lain, font besar, stack/Back, ketukan luar 1/2/3, LOCK, musik aplikasi lain, dan headset.

**Panggilan nyata—terutama dering WhatsApp melalui Telecom/mode Android—serta tampilan popup masih menunggu pembuktian Redmi.**