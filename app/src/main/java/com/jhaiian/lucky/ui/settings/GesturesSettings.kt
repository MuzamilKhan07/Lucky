package com.jhaiian.lucky.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jhaiian.lucky.R
import com.jhaiian.lucky.data.LuckyPrefs
import com.jhaiian.lucky.ui.components.ChoiceRow
import com.jhaiian.lucky.ui.components.LuckyActionButton
import com.jhaiian.lucky.ui.components.RowDivider
import com.jhaiian.lucky.ui.components.SettingsRow
import com.jhaiian.lucky.ui.components.SettingsSwitchRow
import com.jhaiian.lucky.ui.components.SubPage
import com.jhaiian.lucky.ui.components.rememberHaptics
import com.jhaiian.lucky.ui.components.section
import com.jhaiian.lucky.ui.player.ControlSlot
import com.jhaiian.lucky.ui.player.HoldSpeeds
import com.jhaiian.lucky.ui.player.KeyBindings
import com.jhaiian.lucky.ui.player.PlayerAction
import com.jhaiian.lucky.ui.player.formatSpeed
import com.jhaiian.lucky.ui.theme.LocalLuckyColors

private enum class KeyStep { CAPTURE, PICK }

@Composable
private fun holdLabel(speed: Float): String =
    if (speed <= 0f) stringResource(R.string.player_option_off) else formatSpeed(speed)

private fun slotIcon(slot: ControlSlot): ImageVector = when (slot) {
    ControlSlot.DOUBLE_TAP_LEFT, ControlSlot.DOUBLE_TAP_CENTER, ControlSlot.DOUBLE_TAP_RIGHT -> Icons.Rounded.TouchApp
    ControlSlot.LONG_PRESS -> Icons.Rounded.PanTool
    ControlSlot.TWO_FINGER_TAP -> Icons.Rounded.Gesture
    ControlSlot.VOLUME_UP_KEY -> Icons.AutoMirrored.Rounded.VolumeUp
    ControlSlot.VOLUME_DOWN_KEY -> Icons.AutoMirrored.Rounded.VolumeDown
}

@Composable
internal fun GesturesSettings(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val colors = LocalLuckyColors.current
    val swipeSeek = rememberBooleanPref(LuckyPrefs.PLAYER_SWIPE_SEEK, true)
    val swipeBrightness = rememberBooleanPref(LuckyPrefs.PLAYER_SWIPE_BRIGHTNESS, true)
    val swipeVolume = rememberBooleanPref(LuckyPrefs.PLAYER_SWIPE_VOLUME, true)
    val swapSides = rememberBooleanPref(LuckyPrefs.PLAYER_SWAP_SIDES, false)
    val pinchZoom = rememberBooleanPref(LuckyPrefs.PLAYER_PINCH_ZOOM, true)
    val holdSpeed = rememberFloatPref(LuckyPrefs.PLAYER_HOLD_SPEED, 2f)
    val slots = ControlSlot.entries.associateWith { slot ->
        rememberPref(
            slot.prefKey,
            slot.default,
            { PlayerAction.parse(getString(slot.prefKey, null), slot.default) },
            { putString(slot.prefKey, it.key) }
        )
    }
    val keys = rememberPref(
        LuckyPrefs.CONTROL_KEYS,
        KeyBindings.defaults,
        { KeyBindings.read(this) },
        { KeyBindings.write(this, it) }
    )
    var slotDialog by remember { mutableStateOf<ControlSlot?>(null) }
    var holdDialog by remember { mutableStateOf(false) }
    var keyStep by remember { mutableStateOf<KeyStep?>(null) }
    var keyCode by remember { mutableStateOf<Int?>(null) }
    var keyIsNew by remember { mutableStateOf(false) }

    val touchSlots = listOf(
        ControlSlot.DOUBLE_TAP_LEFT,
        ControlSlot.DOUBLE_TAP_CENTER,
        ControlSlot.DOUBLE_TAP_RIGHT,
        ControlSlot.LONG_PRESS,
        ControlSlot.TWO_FINGER_TAP
    )
    val volumeSlots = listOf(ControlSlot.VOLUME_UP_KEY, ControlSlot.VOLUME_DOWN_KEY)
    val bindings = keys.value.entries.sortedBy { KeyBindings.label(context, it.key) }
    val pageTitle = stringResource(R.string.settings_player_gestures_page)
    val touchTitle = stringResource(R.string.gestures_section_touch)
    val touchNote = stringResource(R.string.gestures_section_touch_note)
    val swipesTitle = stringResource(R.string.gestures_section_swipes)
    val swipesNote = stringResource(R.string.settings_player_gestures_note)
    val volumeTitle = stringResource(R.string.gestures_section_volume_keys)
    val volumeNote = stringResource(R.string.gestures_section_volume_keys_note)
    val keyboardTitle = stringResource(R.string.gestures_section_keyboard)
    val keyboardNote = stringResource(R.string.gestures_section_keyboard_note)

    Box(modifier.fillMaxSize()) {
        SubPage(title = pageTitle, onBack = onBack) {
            section(key = "gestures_touch", title = touchTitle, note = touchNote) {
                touchSlots.forEachIndexed { index, slot ->
                    if (index > 0) RowDivider()
                    SettingsRow(
                        icon = slotIcon(slot),
                        title = stringResource(slot.labelRes),
                        subtitle = stringResource(slots.getValue(slot).value.labelRes),
                        onClick = { slotDialog = slot }
                    )
                }
            }
            section(key = "gestures_swipes", title = swipesTitle, note = swipesNote) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.SwipeLeft,
                    title = stringResource(R.string.settings_player_swipe_seek),
                    subtitle = stringResource(R.string.settings_player_swipe_seek_summary),
                    checked = swipeSeek.value,
                    onCheckedChange = { swipeSeek.update(it) }
                )
                RowDivider()
                SettingsSwitchRow(
                    icon = Icons.Rounded.Brightness6,
                    title = stringResource(R.string.settings_player_swipe_brightness),
                    subtitle = stringResource(if (swapSides.value) R.string.settings_player_right_side else R.string.settings_player_left_side),
                    checked = swipeBrightness.value,
                    onCheckedChange = { swipeBrightness.update(it) }
                )
                RowDivider()
                SettingsSwitchRow(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    title = stringResource(R.string.settings_player_swipe_volume),
                    subtitle = stringResource(if (swapSides.value) R.string.settings_player_left_side else R.string.settings_player_right_side),
                    checked = swipeVolume.value,
                    onCheckedChange = { swipeVolume.update(it) }
                )
                RowDivider()
                SettingsSwitchRow(
                    icon = Icons.Rounded.SwapHoriz,
                    title = stringResource(R.string.settings_player_swap_sides),
                    subtitle = stringResource(R.string.settings_player_swap_sides_summary),
                    checked = swapSides.value,
                    onCheckedChange = { swapSides.update(it) },
                    enabled = swipeBrightness.value || swipeVolume.value
                )
                RowDivider()
                SettingsSwitchRow(
                    icon = Icons.Rounded.ZoomIn,
                    title = stringResource(R.string.settings_player_pinch_zoom),
                    subtitle = stringResource(R.string.settings_player_pinch_zoom_summary),
                    checked = pinchZoom.value,
                    onCheckedChange = { pinchZoom.update(it) }
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.FastForward,
                    title = stringResource(R.string.settings_player_hold_speed),
                    subtitle = holdLabel(holdSpeed.value),
                    onClick = { holdDialog = true }
                )
            }
            section(key = "gestures_volume_keys", title = volumeTitle, note = volumeNote) {
                volumeSlots.forEachIndexed { index, slot ->
                    if (index > 0) RowDivider()
                    SettingsRow(
                        icon = slotIcon(slot),
                        title = stringResource(slot.labelRes),
                        subtitle = stringResource(slots.getValue(slot).value.labelRes),
                        onClick = { slotDialog = slot }
                    )
                }
            }
            section(key = "gestures_keyboard", title = keyboardTitle, note = keyboardNote) {
                bindings.forEach { binding ->
                    SettingsRow(
                        icon = Icons.Rounded.Keyboard,
                        title = KeyBindings.label(context, binding.key),
                        subtitle = stringResource(binding.value.labelRes),
                        onClick = {
                            keyCode = binding.key
                            keyIsNew = false
                            keyStep = KeyStep.PICK
                        }
                    )
                    RowDivider()
                }
                if (bindings.isEmpty()) {
                    Text(
                        stringResource(R.string.keys_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                    )
                }
                LuckyActionButton(
                    label = stringResource(R.string.keys_add),
                    onClick = {
                        keyCode = null
                        keyIsNew = true
                        keyStep = KeyStep.CAPTURE
                    },
                    icon = Icons.Rounded.Add,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                )
                LuckyActionButton(
                    label = stringResource(R.string.keys_reset),
                    onClick = {
                        haptics.tick()
                        keys.update(KeyBindings.defaults)
                    },
                    icon = Icons.Rounded.RestartAlt,
                    primary = false,
                    enabled = keys.value != KeyBindings.defaults,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
                )
            }
        }

        val activeSlot = slotDialog
        SettingsDialog(
            visible = activeSlot != null,
            icon = activeSlot?.let { slotIcon(it) } ?: Icons.Rounded.TouchApp,
            title = activeSlot?.let { stringResource(it.labelRes) }.orEmpty(),
            onDismiss = { slotDialog = null }
        ) {
            if (activeSlot != null) {
                val selected = slots.getValue(activeSlot).value
                activeSlot.choices.forEach { action ->
                    ChoiceRow(stringResource(action.labelRes), action == selected, onClick = {
                        haptics.tick()
                        slots.getValue(activeSlot).update(action)
                        slotDialog = null
                    })
                }
            }
        }
        SettingsDialog(
            visible = holdDialog,
            icon = Icons.Rounded.FastForward,
            title = stringResource(R.string.settings_player_hold_speed),
            header = stringResource(R.string.settings_player_hold_speed_hint),
            onDismiss = { holdDialog = false }
        ) {
            HoldSpeeds.forEach { speed ->
                ChoiceRow(holdLabel(speed), speed == holdSpeed.value, onClick = {
                    haptics.tick()
                    holdSpeed.update(speed)
                    holdDialog = false
                })
            }
        }
        SettingsDialog(
            visible = keyStep == KeyStep.CAPTURE,
            icon = Icons.Rounded.Keyboard,
            title = stringResource(R.string.keys_add),
            header = stringResource(R.string.keys_capture_hint),
            onDismiss = { keyStep = null }
        ) {
            KeyCaptureBox(onKey = { code ->
                keyCode = code
                keyStep = KeyStep.PICK
            })
        }
        val pickedCode = keyCode
        val existing = pickedCode?.let { keys.value[it] }
        SettingsDialog(
            visible = keyStep == KeyStep.PICK && pickedCode != null,
            icon = Icons.Rounded.Keyboard,
            title = pickedCode?.let { KeyBindings.label(context, it) }.orEmpty(),
            header = existing?.takeIf { keyIsNew }?.let { stringResource(R.string.keys_conflict, stringResource(it.labelRes)) },
            onDismiss = { keyStep = null }
        ) {
            if (pickedCode != null) {
                PlayerAction.choices(allowHold = true, allowNone = false).forEach { action ->
                    ChoiceRow(stringResource(action.labelRes), action == existing, onClick = {
                        haptics.tick()
                        keys.update(keys.value + (pickedCode to action))
                        keyStep = null
                    })
                }
                if (existing != null) {
                    LuckyActionButton(
                        label = stringResource(R.string.keys_remove),
                        onClick = {
                            haptics.tick()
                            keys.update(keys.value - pickedCode)
                            keyStep = null
                        },
                        primary = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyCaptureBox(onKey: (Int) -> Unit) {
    val colors = LocalLuckyColors.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .heightIn(min = 96.dp)
            .background(colors.background, RoundedCornerShape(16.dp))
            .border(1.dp, colors.primary, RoundedCornerShape(16.dp))
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent { event ->
                val code = event.key.nativeKeyCode
                if (event.type == KeyEventType.KeyDown && KeyBindings.bindable(code)) {
                    onKey(code)
                    true
                } else {
                    false
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            stringResource(R.string.keys_capture_waiting),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(16.dp)
        )
    }
}
