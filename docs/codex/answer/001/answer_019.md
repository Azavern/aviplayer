**B1 2.4.1 (`versionCode` 10) siap dites ulang.** Pasang [APK profile 2.4.1](../../../../app/build/outputs/apk/profile/app-profile.apk) langsung di atas 2.4.0 tanpa uninstall. Package dan sertifikat kedua APK sudah dicocokkan.

SRT/VTT sekarang tampil putih di latar transparan. Pengaturan **Outline subtitle** disimpan untuk semua video. **Ikuti file** adalah bawaan dan, seperti **Selalu aktif**, memberi outline hitam pada SRT/VTT. **Nonaktif** mematikan outline sambil tetap menampilkan teks.

Daftar file tersimpan per video. Beralih file atau memilih **Nonaktif** mempertahankan daftar. File rusak ditolak tanpa mengganti pilihan aktif, dan file yang tak bisa dibuka ditandai **Tidak tersedia**. Migrasi membawa file yang masih tersimpan di 2.4.0. File yang sebelumnya sudah diganti di versi itu perlu dipilih ulang sekali.

**Checklist Redmi Note 11**

1. Setelah upgrade, buka video yang sebelumnya punya subtitle. Pastikan file lamanya masih aktif dan muncul di daftar.
2. Cek adegan terang dan gelap. Pastikan kotak hitam hilang. Coba ketiga opsi outline, lalu buka ulang aplikasi untuk memastikan pilihannya tersimpan.
3. Pilih SRT, ganti ke VTT, lalu pilih kembali SRT dari daftar tanpa membuka pemilih Android. Pilih **Nonaktif**, buka ulang video, dan pastikan kedua file tetap ada.
4. Coba file rusak. Pastikan pilihan aktif bertahan dan file rusak tidak masuk daftar. Hapus atau pindahkan salah satu file tersimpan, lalu buka ulang popup. Barisnya harus bertanda **Tidak tersedia** dan video tetap berjalan.

`assembleDebug`, `lintDebug` (0 error, 27 peringatan), `assembleProfile` dengan R8, simulasi SQL Room 4→5, uji validator SRT/VTT di JVM, dan `git diff --check` lulus. Tidak ada emulator, commit, atau push. Saya menunggu hasil tes ulang Redmi.