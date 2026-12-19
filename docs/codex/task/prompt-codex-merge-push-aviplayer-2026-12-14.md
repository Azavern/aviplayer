Merge patch AviPlayer yang sudah dites Veo ke `main`, lalu push `main` ke `origin`. Ini tugas Git saja. Jangan mengubah kode, jangan mulai update UI, jangan membuat branch UI, jangan menaikkan versi, dan jangan membuat tag atau release.

Kamu bekerja dari root repo `aviplayer`.

Keadaan yang diharapkan:

- Branch sumber: `feat/aviplayer-update-2026-12-14`
- Commit sumber: `4113c350a6e4c3191fbbdb697ab65ed9fe4f16aa`
- Pesan: `feat: add bundled fonts, screen ratio, and gesture fixes`
- `main` lokal dan `origin/main` sebelum merge: `0a54484bf0d6d132295ac9cdfbdc23b3b54f773f` (v1.2.0)
- Untracked yang memang ditinggalkan: `app/schemas/` dan `gradle/gradle-daemon-jvm.properties`

Langkah:

1. Verifikasi root Git, branch aktif, HEAD, commit branch sumber, `main`, remote `origin`, dan `git status --short`.
2. Jalankan `git fetch origin` lalu verifikasi `origin/main` masih tepat `0a54484bf0d6d132295ac9cdfbdc23b3b54f773f`.
3. Bila commit sumber, `main`, atau `origin/main` berbeda dari keadaan di atas, berhenti dan laporkan. Jangan pull, rebase, reset, stash, checkout paksa, atau menyelesaikan divergensi sendiri.
4. Jangan sentuh, stage, hapus, atau ignore `app/schemas/` dan `gradle/gradle-daemon-jvm.properties`. Folder lokal `/docs/`, `/dariku/`, output build, `app/release/`, `.idea/`, `local.properties`, bahan signing, dan folder di luar repo juga jangan disentuh. Saat sebentar berada di `main` lama, sebagian folder lokal mungkin terlihat untracked karena `.gitignore` baru belum masuk; itu bukan alasan menghapus atau mengomitkannya.
5. Pindah ke `main`, lalu merge `feat/aviplayer-update-2026-12-14`. Karena `main` adalah induk langsung commit sumber, hasil yang diharapkan fast-forward ke `4113c350a6e4c3191fbbdb697ab65ed9fe4f16aa`, tanpa merge commit tambahan. Bila Git tidak bisa fast-forward atau muncul konflik, berhenti dan laporkan tanpa memaksa.
6. Verifikasi HEAD `main` tepat commit sumber dan status hanya menyisakan dua untracked yang memang ditinggalkan, selain file yang diabaikan Git.
7. Push hanya `main` ke `origin`. Jangan push branch fitur, jangan force-push, dan jangan menghapus branch lokal.
8. Sesudah push, verifikasi `main` lokal dan `origin/main` sama-sama `4113c350a6e4c3191fbbdb697ab65ed9fe4f16aa`.

Tidak perlu build ulang. Patch yang sama sudah lulus `assembleDebug`, `lintDebug`, dan tes Redmi Note 11 sebelum dikomit.

Laporan akhir cukup sebutkan hasil merge, hash `main` lokal dan `origin/main`, sisa status, serta tegaskan branch fitur masih ada lokal dan tidak ada UI, tag, release, atau perubahan kode dalam tugas ini.
