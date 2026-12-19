Audit read-only selesai. Branch aktif tetap `feat/aviplayer-update-2026-12-14` pada `4113c350a6e4c3191fbbdb697ab65ed9fe4f16aa`. Keempat perubahan tracked masih unstaged.

### 1. Diff lengkap Kotlin

```diff
diff --git a/app/src/main/java/com/azavern/aviplayer/ui/player/components/PlayerScreen.kt b/app/src/main/java/com/azavern/aviplayer/ui/player/components/PlayerScreen.kt
index 95dc423..8f1d178 100644
--- a/app/src/main/java/com/azavern/aviplayer/ui/player/components/PlayerScreen.kt
+++ b/app/src/main/java/com/azavern/aviplayer/ui/player/components/PlayerScreen.kt
@@ -186,6 +186,7 @@ fun PlayerScreen(
     // Wadah tempat slot LOCK tinggal saat ini (kanan atas atau
     // gugus bawah) — sanitized() menjamin LOCK ada tepat di satu
     // area; saat terkunci hanya wadah itulah yang tetap dirender.
+    val titleMeasurements = remember { TitleMeasurements() }
     val lockInTopBar = ControlSlot.LOCK in layout.topRightSlots

     Box(
@@ -283,6 +284,7 @@ fun PlayerScreen(
                 brightnessLevel = uiState.brightnessLevel,
                 onVolumeChange = { noteInteraction(); onVolumeChange(it) },
                 onBrightnessChange = { noteInteraction(); onBrightnessChange(it) },
+                measurements = titleMeasurements,
                 lockedOnly = uiState.isLocked
             )
         }
diff --git a/app/src/main/java/com/azavern/aviplayer/ui/player/components/TitleDisplay.kt b/app/src/main/java/com/azavern/aviplayer/ui/player/components/TitleDisplay.kt
index 4573909..dabda5b 100644
--- a/app/src/main/java/com/azavern/aviplayer/ui/player/components/TitleDisplay.kt
+++ b/app/src/main/java/com/azavern/aviplayer/ui/player/components/TitleDisplay.kt
@@ -42,10 +42,13 @@ import androidx.compose.ui.Alignment
 import androidx.compose.ui.Modifier
 import androidx.compose.ui.draw.clip
 import androidx.compose.ui.graphics.Color
+import androidx.compose.ui.layout.onSizeChanged
 import androidx.compose.ui.platform.LocalContext
+import androidx.compose.ui.platform.LocalDensity
 import androidx.compose.ui.res.stringResource
 import androidx.compose.ui.text.font.FontWeight
 import androidx.compose.ui.text.style.TextOverflow
+import androidx.compose.ui.unit.IntSize
 import androidx.compose.ui.unit.dp
 import androidx.compose.ui.unit.sp
 import com.azavern.aviplayer.R
@@ -60,6 +63,12 @@ import java.text.SimpleDateFormat
 import java.util.Date
 import java.util.Locale

+/** Ukuran spacer harus bertahan saat animasi mengeluarkan bar dari komposisi. */
+class TitleMeasurements {
+    var titleHeight by mutableIntStateOf(0)
+    var statusSize by mutableStateOf(IntSize.Zero)
+}
+
 /**
  * Bar atas player — mengikuti referensi Veo (2026-11-04):
  * panah kembali, judul satu baris, lalu indikator baterai + jam
@@ -115,8 +124,10 @@ fun TitleDisplay(
     onVolumeChange: (Float) -> Unit,
     onBrightnessChange: (Float) -> Unit,
     modifier: Modifier = Modifier,
-    lockedOnly: Boolean = false
+    lockedOnly: Boolean = false,
+    measurements: TitleMeasurements = remember { TitleMeasurements() }
 ) {
+    val density = LocalDensity.current
     var modeMenuOpen by remember { mutableStateOf(false) }
     Row(
         modifier = modifier
@@ -141,7 +152,7 @@ fun TitleDisplay(
         if (lockedOnly) {
             // Spacer polos pengganti judul; bobot sama supaya slot
             // kanan atas tidak bergeser dari posisi aslinya.
-            Box(Modifier.weight(1f))
+            Box(Modifier.weight(1f).height(with(density) { measurements.titleHeight.toDp() }))
         } else {
             Text(
                 text = title,
@@ -157,6 +168,7 @@ fun TitleDisplay(
                 },
                 modifier = Modifier
                     .weight(1f)
+                    .onSizeChanged { measurements.titleHeight = it.height }
                     .then(
                         if (titleConfig.marqueeEnabled && titleConfig.maxLines == 1) {
                             Modifier.basicMarquee()
@@ -274,10 +286,14 @@ fun TitleDisplay(
         }
         // Kotak baterai + jam: tetap, paling pojok kanan atas.
         if (lockedOnly) {
-            // Spacer polos pengganti kotak baterai/jam (lebar ±38dp).
-            Box(Modifier.width(38.dp))
+            Box(
+                Modifier.size(
+                    width = with(density) { measurements.statusSize.width.toDp() },
+                    height = with(density) { measurements.statusSize.height.toDp() }
+                )
+            )
         } else {
-            SystemStatusIndicator()
+            SystemStatusIndicator(Modifier.onSizeChanged { measurements.statusSize = it })
         }
     }
 }
```

### 2. Waktu modifikasi

Waktu author dan committer `4113c35` sama, **14 Desember 2026 pukul 14:02:24 WITA**.

| File | Modifikasi terakhir, 14 Desember 2026 WITA | Selisih dari commit |
|---|---:|---:|
| `PlayerScreen.kt` | 14:36:56.949 | +34 menit 32,949 detik |
| `TitleDisplay.kt` | 14:36:56.949 | +34 menit 32,949 detik |
| `licenses/inter-OFL.txt` | 14:36:00.398 | +33 menit 36,398 detik |
| `licenses/manrope-OFL.txt` | 14:36:00.398 | +33 menit 36,398 detik |

Keempat waktu modifikasi tercatat sesudah commit. Timestamp filesystem tidak menunjukkan siapa atau alat apa yang menulis file.

### 3. Dampak terhadap LOCK

**Ini perbaikan sebagian untuk posisi LOCK di bar atas, dengan perubahan perilaku layout dibanding `4113c35`.** Saat terkunci, `4113c35` memakai spacer judul tanpa tinggi eksplisit dan spacer status selebar 38 dp. Perubahan lokal memakai tinggi judul serta lebar dan tinggi kotak baterai/jam yang terakhir terukur saat bar terbuka. Ini dapat mengurangi pergeseran horizontal saat lebar kotak status berbeda dari 38 dp, dan pergeseran vertikal saat judul atau status menentukan tinggi bar. Ukuran disimpan di `PlayerScreen`, sehingga masih tersedia saat `AnimatedVisibility` melepas bar atas dari komposisi lalu menampilkannya kembali.

Cakupannya hanya geometri bar atas. Jalur LOCK di bawah, logika kunci/buka kunci, timer, dan gesture tidak berubah. Risiko yang tersisa adalah ukuran awal nol jika bar belum diukur, atau ukuran lama yang tetap dipakai bila orientasi, skala font, atau lebar jendela berubah saat terkunci. Dalam kondisi itu, posisi LOCK masih bisa bergeser. Penilaian ini dari kode saja, tanpa build atau tes perangkat.

### 4. Lisensi dan status untracked

**Ya, perubahan isi kedua lisensi hanya penghapusan satu spasi di akhir baris 21 masing-masing.** Saya juga membandingkan byte langsung dengan blob `4113c35`. Working copy memakai CRLF, sedangkan blob Git memakai LF. Setelah CRLF dinormalisasi, kedua file identik dengan versi commit setelah penghapusan satu spasi tersebut.

Untracked saat ini:

- `app/schemas/com.azavern.aviplayer.data.db.AppDatabase/1.json`
- `app/schemas/com.azavern.aviplayer.data.db.AppDatabase/2.json`
- `gradle/gradle-daemon-jvm.properties`

Saya berhenti di sini. Tidak ada perpindahan branch, stash, commit, perubahan file, atau pekerjaan redesign dan evaluasi splash.
