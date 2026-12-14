package com.jhaiian.lucky.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jhaiian.lucky.R
import com.jhaiian.lucky.data.SubtitleFonts
import com.jhaiian.lucky.ui.components.ChoiceRow
import com.jhaiian.lucky.ui.components.ChoiceTiles
import com.jhaiian.lucky.ui.components.LuckyActionButton
import com.jhaiian.lucky.ui.components.LuckyIconButton
import com.jhaiian.lucky.ui.components.settingsSpotlight
import com.jhaiian.lucky.ui.player.SubtitleBoxColor
import com.jhaiian.lucky.ui.theme.LocalLuckyColors

@Composable
internal fun SubtitleTilesRow(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    enabled: Boolean = true
) {
    Text(
        title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = LocalLuckyColors.current.onSurface,
        modifier = Modifier
            .settingsSpotlight(title)
            .alpha(if (enabled) 1f else 0.6f)
            .padding(start = 20.dp, end = 20.dp, top = 14.dp)
    )
    ChoiceTiles(options, selected, onSelect, Modifier.padding(12.dp), enabled)
}

@Composable
internal fun SubtitleFontDialog(
    visible: Boolean,
    fonts: List<SubtitleFonts.Entry>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    onRemove: (SubtitleFonts.Entry) -> Unit,
    onImport: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalLuckyColors.current
    SettingsDialog(
        visible = visible,
        icon = Icons.Rounded.TextFields,
        title = stringResource(R.string.settings_player_subtitle_font),
        header = stringResource(R.string.settings_player_subtitle_font_hint),
        onDismiss = onDismiss
    ) {
        ChoiceRow(
            stringResource(R.string.settings_player_subtitle_font_default),
            selectedKey == SubtitleFonts.DEFAULT_KEY,
            onClick = { onSelect(SubtitleFonts.DEFAULT_KEY) }
        )
        fonts.forEach { entry ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChoiceRow(entry.family, entry.key == selectedKey, onClick = { onSelect(entry.key) }, modifier = Modifier.weight(1f))
                if (entry.imported) {
                    LuckyIconButton(onClick = { onRemove(entry) }) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.settings_player_subtitle_font_remove, entry.family),
                            tint = colors.secondaryText
                        )
                    }
                }
            }
        }
        LuckyActionButton(
            label = stringResource(R.string.settings_player_subtitle_font_import),
            onClick = onImport,
            icon = Icons.Rounded.Add,
            primary = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )
    }
}

@Composable
internal fun SubtitleBoxColorDialog(
    visible: Boolean,
    selected: SubtitleBoxColor,
    onSelect: (SubtitleBoxColor) -> Unit,
    onDismiss: () -> Unit
) {
    SettingsDialog(
        visible = visible,
        icon = Icons.Rounded.FormatColorFill,
        title = stringResource(R.string.settings_player_subtitle_box_color),
        onDismiss = onDismiss
    ) {
        SubtitleBoxColor.entries.forEach { option ->
            ChoiceRow(stringResource(option.labelRes), option == selected, onClick = { onSelect(option) })
        }
    }
}
