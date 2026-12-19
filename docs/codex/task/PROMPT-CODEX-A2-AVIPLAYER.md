Saya tidak punya file multi-audio, jadi tes Redmi A1 ditunda. Lanjutkan A2 saja sesuai `docs/plan/PLANNING-road_to_3.0.0.md`.

A1 belum terbukti di perangkat dan belum boleh di-commit atau di-push. Pertahankan batas perubahannya sejelas mungkin, jangan menganggap A1 lulus, dan catat penundaan tesnya di ledger. Jangan masuk A3.

Sekalian buat fixture tes lokal di luar repo bila perkakas yang sudah ada di laptop memungkinkan: dua video pendek dalam folder yang sama, masing-masing dengan trek Jepang dan Inggris yang suaranya mudah dibedakan, satu video satu trek, dan satu video tanpa audio. Jangan mengunduh media, jangan memasang perkakas baru tanpa bertanya, dan jangan memasukkan fixture ke Git. Laporkan lokasi fixture dan isi treknya. Bila perkakasnya tidak ada, katakan saja dan lanjutkan A2 tanpa fixture.

Untuk A2, tetapkan versi internal berikutnya dan versionCode lebih tinggi dari 6 sebelum APK dibuat, lalu catat di ledger. Kerjakan resolver preferensi berlapis video, folder asal, global, lalu bawaan file, termasuk Auto eksplisit, toggle yang tidak menghapus data, halaman pengaturan Trek Audio, migrasi aditif, dan ekspor skema. Jangan mengubah isi playlist atau resume.

Jalankan verifikasi yang diwajibkan planning. Sediakan APK profile terbaru dan checklist gabungan A1+A2 untuk Redmi Note 11, termasuk upgrade dari baseline profile 2.0.0 tanpa uninstall. Berhenti menunggu tes saya.

Jangan commit, push, tag, atau release. Jangan sentuh bahan penandatanganan atau konfigurasi lokal pribadi.
