**2.10.0 / code17 sudah di-commit dan push ke `main`:**
`485d167c3feaf1bc8b8107bc5821d96f5a3e12ce`

`HEAD = origin/main`; working tree bersih. Ledger **2.9.0 ditandai lulus**, F menunggu tes Redmi.

Lulus: `assembleDebug`, `lintDebug` (**0 error, 29 warning**), `assembleProfile` R8, 53 pemeriksaan PCM/backsound/grid, regresi fitur sebelumnya, dan diff-check. Tambahan satu warning hanya saran `UseKtx`.

APK: [aviplayer-2.10.0-code17-profile-f-backsound-grid3.apk](../../../../app/build/checkpoints/apk/aviplayer-2.10.0-code17-profile-f-backsound-grid3.apk)

Backsound memakai buffer terbatas. Pilihan kolom tersimpan tetap dipertahankan; **3 kolom dipilih sendiri oleh Veo**.

Checklist Redmi—pasang menimpa 2.9.0 tanpa uninstall:

1. **Bawaan:** periksa volume, toggle, splash WAV, dan transisinya.
2. **File:** coba MP3, AAC/M4A, WAV mono/stereo; lagu pendek harus loop sendiri. Coba lagu panjang untuk kelancaran dan penggunaan memori.
3. **Folder:** campurkan lagu, file rusak, dan subfolder. Pastikan hanya isi langsung, urut nama, melewati yang rusak, lalu kembali ke awal.
4. Coba folder kosong/semua rusak, batal memilih, dan kembali ke Bawaan. Pilihan gagal harus mempertahankan sumber sebelumnya.
5. Periksa posisi lanjut selama proses aplikasi hidup; setelah force stop mulai ulang. Uji file hilang/pindah, izin dicabut, dan memilih ulang URI yang sama.
6. Pastikan backsound diam selama video hidup, termasuk pause, PiP, dan audio latar. Uji juga musik aplikasi lain serta headset/Bluetooth.
7. Pilih **3 kolom** di Tampilan folder: periksa ikon, jarak, nama, guliran, buka/tekan-tahan folder, font besar, dan persistensi setelah restart. Pilihan 1/2/4 serta Reset ke 4 tetap berfungsi.

Codec nyata, performa lagu panjang, dan tampilan grid masih menunggu pembuktian Redmi.