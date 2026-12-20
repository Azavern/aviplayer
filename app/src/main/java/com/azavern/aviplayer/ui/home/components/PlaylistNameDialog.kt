package com.azavern.aviplayer.ui.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.azavern.aviplayer.R
import com.azavern.aviplayer.ui.theme.PopupAppearance
import com.azavern.aviplayer.ui.theme.withInter
import com.azavern.aviplayer.ui.theme.withManrope
import com.azavern.aviplayer.ui.theme.withTabularNumbers
import com.azavern.aviplayer.utils.PlaylistExpiry
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val PlaylistFieldShape = PopupAppearance.FieldShape

/** The same draft is used by create, edit and both Add to Playlist entry points. */
@Composable
fun PlaylistNameDialog(
    title: String,
    initialName: String,
    confirmText: String,
    onConfirm: (String, Long?, (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    initialExpiry: Long? = null
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var choice by rememberSaveable { mutableIntStateOf(if (initialExpiry == null) 0 else -2) }
    var customExpiry by rememberSaveable { mutableStateOf(initialExpiry) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var customOpen by rememberSaveable { mutableStateOf(false) }
    var menuWidth by remember { mutableIntStateOf(0) }
    val status = LocalPlaylistWriteStatus.current
    val initialRevision = rememberSaveable { status.revision }
    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val nameLabel = stringResource(R.string.playlist_name_hint)
    val reservedName = name.trim().equals("Today", ignoreCase = true)
    LaunchedEffect(status.revision) {
        if (status.revision != initialRevision) onDismiss()
    }
    AlertDialog(
        modifier = Modifier.shadow(PopupAppearance.DialogShadow, PopupAppearance.DialogShape),
        shape = PopupAppearance.DialogShape,
        containerColor = PopupAppearance.dialogColor,
        tonalElevation = 0.dp,
        onDismissRequest = { if (!status.busy && !customOpen) onDismiss() },
        title = { Text(title, style = MaterialTheme.typography.headlineSmall.withManrope()) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.playlist_name_hint), style = MaterialTheme.typography.labelMedium.withInter())
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(stringResource(R.string.playlist_name_placeholder)) },
                    enabled = !status.busy,
                    singleLine = true,
                    isError = reservedName,
                    shape = PlaylistFieldShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PopupAppearance.fieldColor,
                        unfocusedContainerColor = PopupAppearance.fieldColor,
                        disabledContainerColor = PopupAppearance.fieldColor,
                        errorContainerColor = PopupAppearance.fieldColor
                    ),
                    textStyle = MaterialTheme.typography.bodyLarge.withInter(),
                    modifier = Modifier.fillMaxWidth()
                        .semantics { contentDescription = nameLabel }
                )
                Text(
                    stringResource(R.string.playlist_expiry_label),
                    style = MaterialTheme.typography.labelMedium.withInter(),
                    modifier = Modifier.padding(top = 8.dp)
                )
                Box(Modifier.fillMaxWidth().onSizeChanged { menuWidth = it.width }) {
                    PlaylistChoiceField(
                        label = stringResource(R.string.playlist_expiry_label),
                        value = durationLabel(choice), expanded = menuOpen,
                        enabled = !status.busy,
                        onClick = { focus.clearFocus(); menuOpen = true }
                    )
                    DropdownMenu(
                        expanded = menuOpen && !status.busy,
                        onDismissRequest = { menuOpen = false },
                        modifier = Modifier.width(with(density) { menuWidth.toDp() }),
                        shape = PopupAppearance.MenuShape,
                        containerColor = PopupAppearance.menuColor,
                        tonalElevation = 0.dp,
                        shadowElevation = PopupAppearance.MenuShadow
                    ) {
                        listOf(0, 1, 3, 7, 30, -2).forEach { days ->
                            val isSelected = choice == days
                            DropdownMenuItem(
                                text = { Text(durationLabel(days), style = MaterialTheme.typography.bodyMedium.withInter()) },
                                trailingIcon = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (days == -2) Icon(Icons.Outlined.CalendarMonth, null)
                                        if (isSelected) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                modifier = Modifier.padding(horizontal = 8.dp)
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent, RoundedCornerShape(10.dp))
                                    .semantics { selected = isSelected },
                                onClick = {
                                    menuOpen = false
                                    invalid = false
                                    if (days == -2) customOpen = true else choice = days
                                }
                            )
                        }
                    }
                }
                // Reserve the same preview/error space so custom selection never grows this dialog.
                Box(Modifier.fillMaxWidth().height(with(density) { 54.sp.toDp() })) {
                    val message = when {
                        reservedName -> stringResource(R.string.today_reserved)
                        invalid -> stringResource(R.string.playlist_expiry_invalid)
                        choice == -2 && customExpiry != null -> stringResource(R.string.playlist_expiry_preview, PlaylistExpiry.preview(requireNotNull(customExpiry)))
                        else -> ""
                    }
                    Text(
                        message, style = MaterialTheme.typography.bodySmall.withTabularNumbers(),
                        color = if (reservedName || invalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3, overflow = TextOverflow.Ellipsis
                    )
                }
                Text(stringResource(R.string.playlist_expiry_help), style = MaterialTheme.typography.bodySmall.withInter())
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && !reservedName && !status.busy && !customOpen,
                shape = PlaylistFieldShape,
                onClick = {
                    val now = System.currentTimeMillis()
                    val expiry = if (choice > 0) PlaylistExpiry.preset(choice, now) else if (choice == -2) customExpiry else null
                    invalid = (choice == -2 && expiry == null) || (expiry != null && expiry <= now)
                    if (!invalid) onConfirm(name, expiry) {}
                }
            ) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(enabled = !status.busy && !customOpen, onClick = onDismiss) { Text(stringResource(R.string.playlist_cancel)) }
        }
    )
    if (customOpen) PlaylistCustomTimeDialog(
        initialExpiry = customExpiry,
        onDismiss = { customOpen = false },
        onConfirm = { expiry -> customExpiry = expiry; choice = -2; invalid = false; customOpen = false }
    )
}

@Composable
private fun durationLabel(choice: Int): String = when (choice) {
    0 -> stringResource(R.string.playlist_expiry_forever)
    -2 -> stringResource(R.string.playlist_expiry_custom)
    else -> stringResource(R.string.playlist_expiry_days, choice)
}

@Composable
private fun PlaylistChoiceField(label: String, value: String, expanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    var focused by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = onClick, enabled = enabled, shape = PlaylistFieldShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface, containerColor = PopupAppearance.fieldColor),
        border = BorderStroke(if (focused || expanded) 2.dp else 1.dp, if (focused || expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp).onFocusChanged { focused = it.isFocused }
            .semantics { contentDescription = label }
    ) {
        Text(value, style = MaterialTheme.typography.bodyLarge.withTabularNumbers(), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null)
    }
}

@Composable
private fun PlaylistCustomTimeDialog(initialExpiry: Long?, onDismiss: () -> Unit, onConfirm: (Long) -> Unit) {
    val seed = remember(initialExpiry) { PlaylistExpiry.customFields(initialExpiry) }
    var day by rememberSaveable { mutableIntStateOf(seed.dayOfMonth) }
    var month by rememberSaveable { mutableIntStateOf(seed.monthValue) }
    var year by rememberSaveable { mutableIntStateOf(seed.year) }
    var hour by rememberSaveable { mutableIntStateOf(seed.hour) }
    var minute by rememberSaveable { mutableIntStateOf(seed.minute) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    val largeFont = density.fontScale > 1.1f || with(density) { windowSize.width.toDp() } < 360.dp
    val wideDateRow = with(density) { windowSize.width.toDp() } >= 440.dp
    val currentYear = LocalDate.now().year
    val years = minOf(currentYear, seed.year)..maxOf(9999, seed.year)
    val days = 1..YearMonth.of(year, month).lengthOfMonth()
    fun changeMonth(value: Int) { month = value; day = day.coerceAtMost(YearMonth.of(year, month).lengthOfMonth()); invalid = false }
    fun changeYear(value: Int) { year = value; day = day.coerceAtMost(YearMonth.of(year, month).lengthOfMonth()); invalid = false }
    AlertDialog(
        modifier = Modifier.shadow(PopupAppearance.DialogShadow, PopupAppearance.DialogShape),
        shape = PopupAppearance.DialogShape,
        containerColor = PopupAppearance.dialogColor,
        tonalElevation = 0.dp,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.playlist_expiry_custom), style = MaterialTheme.typography.titleLarge.withManrope()) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (largeFont) {
                    PlaylistNumberField(R.string.playlist_custom_day, day, days, { it.toString().padStart(2, '0') }, onChange = { day = it; invalid = false })
                    PlaylistNumberField(R.string.playlist_custom_month, month, 1..12, { Month.of(it).getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("id-ID")) }, ::changeMonth)
                    PlaylistNumberField(R.string.playlist_custom_year, year, years, { it.toString() }, ::changeYear)
                } else if (!wideDateRow) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlaylistNumberField(R.string.playlist_custom_day, day, days, { it.toString().padStart(2, '0') }, { day = it; invalid = false }, Modifier.weight(1f))
                        PlaylistNumberField(R.string.playlist_custom_month, month, 1..12, { Month.of(it).getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("id-ID")) }, ::changeMonth, Modifier.weight(1f))
                    }
                    PlaylistNumberField(R.string.playlist_custom_year, year, years, { it.toString() }, ::changeYear)
                } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlaylistNumberField(R.string.playlist_custom_day, day, days, { it.toString().padStart(2, '0') }, { day = it; invalid = false }, Modifier.weight(1f))
                    PlaylistNumberField(R.string.playlist_custom_month, month, 1..12, { Month.of(it).getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("id-ID")) }, ::changeMonth, Modifier.weight(1.15f))
                    PlaylistNumberField(R.string.playlist_custom_year, year, years, { it.toString() }, ::changeYear, Modifier.weight(1.5f))
                }
                if (largeFont) {
                    PlaylistNumberField(R.string.playlist_custom_hour, hour, 0..23, { it.toString().padStart(2, '0') }, onChange = { hour = it; invalid = false })
                    PlaylistNumberField(R.string.playlist_custom_minute, minute, 0..59, { it.toString().padStart(2, '0') }, onChange = { minute = it; invalid = false })
                } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlaylistNumberField(R.string.playlist_custom_hour, hour, 0..23, { it.toString().padStart(2, '0') }, { hour = it; invalid = false }, Modifier.weight(1f))
                    PlaylistNumberField(R.string.playlist_custom_minute, minute, 0..59, { it.toString().padStart(2, '0') }, { minute = it; invalid = false }, Modifier.weight(1f))
                }
                Text(
                    if (invalid) stringResource(R.string.playlist_expiry_invalid) else stringResource(R.string.playlist_custom_local),
                    style = MaterialTheme.typography.bodySmall.withInter(),
                    color = if (invalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val expiry = PlaylistExpiry.custom(year, month, day, hour, minute)
                invalid = expiry == null || expiry <= System.currentTimeMillis()
                if (!invalid) onConfirm(requireNotNull(expiry))
            }) { Text(stringResource(R.string.playlist_custom_apply)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.playlist_cancel)) } }
    )
}

@Composable
private fun PlaylistNumberField(label: Int, value: Int, values: IntRange, text: (Int) -> String, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    val margin = with(density) { 8.dp.roundToPx() }
    val gap = with(density) { 4.dp.roundToPx() }
    val position = remember(margin, gap) { PlaylistMenuPositionProvider(margin, gap) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium.withInter())
        Box(Modifier.fillMaxWidth().onSizeChanged { width = it.width }) {
            PlaylistChoiceField(stringResource(label), text(value), expanded, onClick = { expanded = true })
            if (expanded) Popup(position, { expanded = false }, properties = PopupProperties(focusable = true)) {
                val menuWidth = with(density) { width.toDp() }
                    .coerceAtLeast(112.dp * density.fontScale.coerceAtLeast(1f))
                    .coerceAtMost((with(density) { windowSize.width.toDp() } - 32.dp).coerceAtLeast(112.dp))
                Surface(shape = PopupAppearance.MenuShape, color = PopupAppearance.menuColor, shadowElevation = PopupAppearance.MenuShadow) {
                    LazyColumn(
                        state = rememberLazyListState(initialFirstVisibleItemIndex = (value - values.first).coerceAtLeast(0)),
                        modifier = Modifier.width(menuWidth).height(minOf(240.dp, with(density) { windowSize.height.toDp() } * 0.45f).coerceAtLeast(48.dp))
                    ) {
                        items(values.last - values.first + 1, key = { it + values.first }) { index ->
                            val item = values.first + index
                            DropdownMenuItem(
                                text = { Text(text(item), style = MaterialTheme.typography.bodyMedium.withTabularNumbers()) },
                                trailingIcon = { if (item == value) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary) },
                                modifier = Modifier.background(if (item == value) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                                    .semantics { selected = item == value },
                                onClick = { expanded = false; onChange(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private class PlaylistMenuPositionProvider(private val margin: Int, private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset =
        VideoMenuPositionProvider(IntRect(0, 0, windowSize.width, windowSize.height), margin, gap)
            .calculatePosition(anchorBounds, windowSize, layoutDirection, popupContentSize)
}
