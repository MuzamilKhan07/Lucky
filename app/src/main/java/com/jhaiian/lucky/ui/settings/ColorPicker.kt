package com.jhaiian.lucky.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.input.then
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jhaiian.lucky.R
import com.jhaiian.lucky.ui.components.DialogButtonRole
import com.jhaiian.lucky.ui.components.DialogCard
import com.jhaiian.lucky.ui.components.LuckyDialog
import com.jhaiian.lucky.ui.components.LuckySlider
import com.jhaiian.lucky.ui.components.LuckyTextButton
import com.jhaiian.lucky.ui.components.RowArrow
import com.jhaiian.lucky.ui.components.settingsSpotlight
import com.jhaiian.lucky.ui.library.StreamField
import com.jhaiian.lucky.ui.theme.LocalLuckyColors
import java.util.Locale

private val QuickColors = listOf(
    0xFFE53935, 0xFFD81B60, 0xFF8E24AA, 0xFF5E35B1, 0xFF3949AB, 0xFF1E88E5,
    0xFF00ACC1, 0xFF00897B, 0xFF43A047, 0xFF7CB342, 0xFFFDD835, 0xFFFB8C00,
    0xFF6D4C41, 0xFF546E7A, 0xFF101014, 0xFFF5F5F7
).map { it.toInt() }

internal fun colorHex(argb: Int): String = String.format(Locale.US, "#%06X", argb and 0xFFFFFF)

internal fun parseColorHex(text: String): Int? {
    val digits = text.trim().removePrefix("#")
    if (digits.length != 6 || !digits.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    return digits.toLong(16).toInt() or 0xFF000000.toInt()
}

@Composable
internal fun ColorRow(title: String, argb: Int, onClick: () -> Unit) {
    val colors = LocalLuckyColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .settingsSpotlight(title)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(argb))
                .border(BorderStroke(1.dp, colors.divider), CircleShape)
        )
        Column(
            Modifier
                .weight(1f)
                .padding(start = 14.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                colorHex(argb),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = colors.secondaryText,
                maxLines = 1,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        RowArrow()
    }
}

@Composable
internal fun ColorPickerDialog(
    visible: Boolean,
    title: String,
    initial: Int,
    restoreLabel: String,
    onPick: (Int) -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalLuckyColors.current
    val start = remember(visible, initial) { FloatArray(3).also { android.graphics.Color.colorToHSV(initial, it) } }
    var hue by remember(visible, initial) { mutableFloatStateOf(start[0]) }
    var saturation by remember(visible, initial) { mutableFloatStateOf(start[1]) }
    var brightness by remember(visible, initial) { mutableFloatStateOf(start[2]) }
    val hexState = remember(visible, initial) { TextFieldState(colorHex(initial)) }
    val hex = hexState.text.toString()
    val argb = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness))
    val hexValid = parseColorHex(hex) != null

    fun setFrom(value: Int) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(value, hsv)
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2]
    }

    LuckyDialog(visible = visible, onDismiss = onDismiss) {
        DialogCard(
            icon = Icons.Rounded.Palette,
            title = title,
            onClose = onDismiss,
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.ime))
                .padding(vertical = 16.dp)
        ) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, top = 14.dp)
                ) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(argb))
                            .border(BorderStroke(1.dp, colors.divider), RoundedCornerShape(16.dp))
                    )
                    Box(Modifier.weight(1f)) {
                        StreamField(label = stringResource(R.string.color_hex_label), error = !hexValid) {
                            BasicTextField(
                                state = hexState,
                                lineLimits = TextFieldLineLimits.SingleLine,
                                inputTransformation = InputTransformation.maxLengthTrim(7).then(
                                    InputTransformation { parseColorHex(asCharSequence().toString())?.let { setFrom(it) } }
                                ),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = colors.onSurface,
                                    fontFamily = FontFamily.Monospace
                                ),
                                cursorBrush = SolidColor(colors.primary),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 14.dp)
                            )
                        }
                    }
                }
                GradientSlider(
                    label = stringResource(R.string.color_hue),
                    value = hue,
                    range = 0f..360f,
                    brush = Brush.horizontalGradient(listOf(0f, 60f, 120f, 180f, 240f, 300f, 360f).map { Color.hsv(it, 1f, 1f) }),
                    onValueChange = {
                        hue = it
                        hexState.setTextAndPlaceCursorAtEnd(colorHex(android.graphics.Color.HSVToColor(floatArrayOf(it, saturation, brightness))))
                    }
                )
                GradientSlider(
                    label = stringResource(R.string.color_saturation),
                    value = saturation,
                    range = 0f..1f,
                    brush = Brush.horizontalGradient(listOf(Color.hsv(hue, 0f, brightness), Color.hsv(hue, 1f, brightness))),
                    onValueChange = {
                        saturation = it
                        hexState.setTextAndPlaceCursorAtEnd(colorHex(android.graphics.Color.HSVToColor(floatArrayOf(hue, it, brightness))))
                    }
                )
                GradientSlider(
                    label = stringResource(R.string.color_brightness),
                    value = brightness,
                    range = 0f..1f,
                    brush = Brush.horizontalGradient(listOf(Color.Black, Color.hsv(hue, saturation, 1f))),
                    onValueChange = {
                        brightness = it
                        hexState.setTextAndPlaceCursorAtEnd(colorHex(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, it))))
                    }
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    QuickColors.forEach { quick ->
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(quick))
                                .border(BorderStroke(1.dp, colors.divider), CircleShape)
                                .clickable {
                                    setFrom(quick)
                                    hexState.setTextAndPlaceCursorAtEnd(colorHex(quick))
                                }
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onRestore)
                        .padding(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                    Text(
                        restoreLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurface,
                        modifier = Modifier.padding(start = 14.dp)
                    )
                }
            }
            DialogActions {
                LuckyTextButton(label = stringResource(R.string.settings_action_cancel), role = DialogButtonRole.SECONDARY, onClick = onDismiss)
                LuckyTextButton(label = stringResource(R.string.color_apply), onClick = { onPick(argb) })
            }
        }
    }
}

@Composable
private fun GradientSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    brush: Brush,
    onValueChange: (Float) -> Unit
) {
    val colors = LocalLuckyColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 2.dp)
            .padding(top = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
            LuckySlider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(
                    thumbColor = colors.onSurface,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
