Sudah diterapkan: **ikon folder opsi B**, tanpa mengubah layout, jarak, atau pilihan kolom.

Popup playlist/Today mendapat permukaan bertingkat dan bayangan halus. Tahun custom kini tampil utuh. **APK final sudah dipasang di Redmi lewat ADB tanpa uninstall**, tetap 2.13.0/code 21.

[APK profile terbaru](../../../../app/build/checkpoints/apk/aviplayer-2.13.0-code21-profile-folder-b-popup.apk)

Verifikasi lulus: debug, lint, profile R8, probe regresi, dan diff-check. Lint **0 error, 32 warning**, tanpa tambahan. Render folder/custom sudah diperiksa lewat ADB.

Enam file berubah: `FolderGridItem.kt`, `PlaylistNameDialog.kt`, `TodayControls.kt`, `PopupAppearance.kt`, `UI.md`, dan ledger planning.

Tes Veo berikutnya:

- Nilai ikon B saat scroll dan membuka folder.
- Coba buat/edit playlist, dropdown, custom, dan Batal.
- Periksa Opsi/Info Today.
- Bandingkan Senja, AMOLED, Terang, serta font besar.

Popup player/pengaturan belum termasuk kelompok ini. **Belum commit/push**; menunggu tesmu.