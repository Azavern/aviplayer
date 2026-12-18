package com.azavern.aviplayer.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.ui.theme.withInter
import com.azavern.aviplayer.ui.theme.withTabularNumbers
import com.azavern.aviplayer.data.model.VideoItem
import com.azavern.aviplayer.utils.FileUtils
import com.azavern.aviplayer.utils.TimeUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FileInfoMaxBodyHeight = 420.dp
private val FileInfoColumnGap = 12.dp
private val FileInfoRowPadding = 8.dp
private const val FileInfoLabelWeight = 0.38f
private const val FileInfoValueWeight = 0.62f
private const val FileInfoMinTextContrast = 4.5f

/**
 * Dialog-dialog aksi file dari menu titik-tiga video (permintaan
 * Veo 2026-11-04): ganti nama, informasi file, dan hapus file.
 */

/** Ganti nama file: hanya nama dasar yang diedit; ekstensi dipertahankan. */
@Composable
fun RenameVideoDialog(
    video: VideoItem,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(video.path) { mutableStateOf(video.name) }
    val extension = video.fileName.substringAfterLast('.', "")
    val canSave = name.trim().isNotEmpty() && name.trim() != video.name

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_rename_title), style = LocalTextStyle.current.withInter()) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.home_rename_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (extension.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.home_rename_extension_note, extension),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = canSave) {
                Text(stringResource(R.string.home_dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.home_dialog_cancel))
            }
        }
    )
}

/** Informasi lengkap satu file video, dari data MediaStore yang sudah dimuat. */
@Composable
fun FileInfoDialog(
    video: VideoItem,
    onDismiss: () -> Unit
) {
    val unavailable = stringResource(R.string.home_info_unavailable)
    val extension = video.fileName.substringAfterLast('.', "")
    val resolutionLabel = FileUtils.getResolutionLabel(video.width, video.height)
    val resolution = if (resolutionLabel.isNotEmpty()) {
        "${video.width} × ${video.height} ($resolutionLabel)"
    } else unavailable
    // DATE_ADDED MediaStore bernilai 0 saat tanggal tidak tersedia.
    val addedDate = remember(video.dateAdded, unavailable) {
        if (video.dateAdded > 0L) {
            SimpleDateFormat("d MMMM yyyy, HH:mm:ss", Locale.forLanguageTag("id-ID"))
                .format(Date(video.dateAdded * 1000L))
        } else unavailable
    }
    val modifiedDate = remember(video.dateModified, unavailable) {
        if (video.dateModified > 0L) {
            SimpleDateFormat("d MMMM yyyy, HH:mm:ss", Locale.forLanguageTag("id-ID"))
                .format(Date(video.dateModified * 1000L))
        } else unavailable
    }
    val fields = buildList {
        add(stringResource(R.string.home_info_name) to video.fileName.ifBlank { unavailable })
        add(stringResource(R.string.home_info_location) to video.folderPath.ifBlank { unavailable })
        add(stringResource(R.string.home_info_size) to FileUtils.getFileSizeReadable(video.sizeBytes))
        add(stringResource(R.string.home_info_duration) to TimeUtils.msToDurationReadable(video.durationMs))
        add(stringResource(R.string.home_info_resolution) to resolution)
        if (extension.isNotEmpty()) {
            add(stringResource(R.string.home_info_format) to extension.uppercase())
        }
        add(stringResource(R.string.home_info_added) to addedDate)
        add(stringResource(R.string.home_info_modified) to modifiedDate)
    }
    val containerColor = AlertDialogDefaults.containerColor
    val colors = MaterialTheme.colorScheme
    val labelColor = remember(colors.primary, containerColor, colors.onSurface) {
        readableFileInfoAccent(colors.primary, containerColor, colors.onSurface)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerColor,
        title = {
            Text(stringResource(R.string.home_info_title), style = LocalTextStyle.current.withInter())
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .heightIn(max = FileInfoMaxBodyHeight)
                    .verticalScroll(rememberScrollState())
            ) {
                fields.forEachIndexed { index, (label, value) ->
                    if (index > 0) HorizontalDivider(color = colors.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .semantics(mergeDescendants = true) {}
                            .padding(vertical = FileInfoRowPadding),
                        horizontalArrangement = Arrangement.spacedBy(FileInfoColumnGap),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = label,
                            color = labelColor,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(FileInfoLabelWeight)
                        )
                        Text(
                            text = value,
                            color = colors.onSurface,
                            style = MaterialTheme.typography.bodyMedium.withTabularNumbers(),
                            modifier = Modifier.weight(FileInfoValueWeight)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.home_info_close), color = labelColor)
            }
        }
    )
}

private fun readableFileInfoAccent(accent: Color, background: Color, readableText: Color): Color {
    val accentOnBackground = accent.compositeOver(background)
    val backgroundLuminance = background.luminance()

    fun meetsContrast(color: Color): Boolean {
        val luminance = color.luminance()
        val ratio = (maxOf(luminance, backgroundLuminance) + 0.05f) /
            (minOf(luminance, backgroundLuminance) + 0.05f)
        return ratio >= FileInfoMinTextContrast
    }

    if (meetsContrast(accentOnBackground)) return accent
    var low = 0f
    var high = 1f
    // Keep the theme accent as close as possible while meeting text contrast on this dialog.
    repeat(8) {
        val fraction = (low + high) / 2f
        val candidate = readableText.copy(alpha = fraction).compositeOver(accentOnBackground)
        if (meetsContrast(candidate)) high = fraction else low = fraction
    }
    return readableText.copy(alpha = high).compositeOver(accentOnBackground)
}

@Composable
private fun InfoField(label: String, value: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.withInter(),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium.withTabularNumbers(),
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(12.dp))
}

/** Ringkasan info untuk pilihan banyak file di mode seleksi. */
@Composable
fun SelectionInfoDialog(
    videos: List<VideoItem>,
    onDismiss: () -> Unit
) {
    val totalSize = videos.sumOf { it.sizeBytes }
    val totalDuration = videos.sumOf { it.durationMs }
    val folders = videos.map { it.folderPath }.distinct()
    val location = if (folders.size == 1) {
        videos.first().folderName
    } else {
        stringResource(R.string.home_selection_info_folders, folders.size)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_selection_info_title), style = LocalTextStyle.current.withInter()) },
        text = {
            Column {
                InfoField(
                    stringResource(R.string.home_selection_info_count),
                    videos.size.toString()
                )
                InfoField(
                    stringResource(R.string.home_selection_info_total_size),
                    FileUtils.getFileSizeReadable(totalSize)
                )
                InfoField(
                    stringResource(R.string.home_selection_info_total_duration),
                    TimeUtils.msToDurationReadable(totalDuration)
                )
                InfoField(stringResource(R.string.home_info_location), location)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.home_info_close))
            }
        }
    )
}

/** Konfirmasi hapus batch dari mode seleksi: semua file terpilih hilang permanen. */
@Composable
fun DeleteSelectionDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_delete_selection_title, count), style = LocalTextStyle.current.withTabularNumbers()) },
        text = { Text(stringResource(R.string.home_delete_selection_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.home_action_delete),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.home_dialog_cancel))
            }
        }
    )
}

/** Konfirmasi hapus: file hilang permanen dari perangkat. */
@Composable
fun DeleteVideoDialog(
    video: VideoItem,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_delete_title), style = LocalTextStyle.current.withInter()) },
        text = { Text(stringResource(R.string.home_delete_message, video.fileName)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.home_action_delete),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.home_dialog_cancel))
            }
        }
    )
}
