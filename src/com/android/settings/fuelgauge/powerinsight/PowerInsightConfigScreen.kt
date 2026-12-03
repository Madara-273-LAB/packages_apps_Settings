/*
 * SPDX-FileCopyrightText: Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.android.settings.fuelgauge.powerinsight

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.android.settings.R
import kotlin.math.roundToInt

private val ScreenPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp)

private val AlarmFrequencyLabels = listOf(
    R.string.power_insight_alarm_freq_once,
    R.string.power_insight_alarm_freq_1,
    R.string.power_insight_alarm_freq_5,
    R.string.power_insight_alarm_freq_10,
    R.string.power_insight_alarm_freq_5min,
)

@Composable
fun PowerInsightConfigScreen(
    state: PowerInsightUiState,
    viewModel: PowerInsightViewModel,
    onPickSound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = state.config
    val context = LocalContext.current

    var showIntervalSheet by remember { mutableStateOf(false) }
    var showResetLevelSheet by remember { mutableStateOf(false) }
    var showResetConfirmSheet by remember { mutableStateOf(false) }
    var showAlarmFreqSheet by remember { mutableStateOf(false) }

    val intervalTitle = stringResource(R.string.power_insight_notif_interval)
    val intervalSummary = stringResource(
        R.string.power_insight_notif_interval_summary,
        config.monitorInterval / 1000,
    )
    val notifTitle = stringResource(R.string.power_insight_notif_toggle)
    val notifSummary = stringResource(R.string.power_insight_notif_toggle_summary)

    val autoResetLevelTitle = stringResource(R.string.power_insight_auto_reset_level_title)
    val autoResetLevelSummary = stringResource(R.string.power_insight_auto_reset_level_summary)
    val autoResetPercentTitle = stringResource(R.string.power_insight_auto_reset_level_percent)
    val autoResetPercentSummary = stringResource(
        R.string.power_insight_percent_value,
        config.autoResetLevel,
    )
    val resetPluggedTitle = stringResource(R.string.power_insight_reset_plugged)
    val resetPluggedSummary = stringResource(R.string.power_insight_reset_plugged_summary)
    val resetRebootTitle = stringResource(R.string.power_insight_reset_reboot)
    val resetRebootSummary = stringResource(R.string.power_insight_reset_reboot_summary)

    val alarmTitle = stringResource(R.string.power_insight_battery_alarm_title)
    val alarmSummary = stringResource(R.string.power_insight_battery_alarm_summary)
    val alarmFreqTitle = stringResource(R.string.power_insight_alarm_frequency)
    val alarmFreqSummary = stringResource(
        AlarmFrequencyLabels.getOrElse(config.alarmFrequency) {
            R.string.power_insight_placeholder_dash
        },
    )
    val alarmSoundTitle = stringResource(R.string.power_insight_alarm_sound)
    val alarmSoundSummary = remember(config.alarmSound) {
        ringtoneTitle(context, config.alarmSound)
    }
    val alarmVibrateTitle = stringResource(R.string.power_insight_alarm_vibrate)
    val alarmVibrateSummary = stringResource(R.string.power_insight_alarm_vibrate_summary)
    val fullChargeTitle = stringResource(R.string.power_insight_full_charge_alarm)
    val fullChargeSummary = stringResource(R.string.power_insight_full_charge_alarm_summary)

    val manualResetTitle = stringResource(R.string.power_insight_manual_reset)
    val manualResetSummary = stringResource(R.string.power_insight_manual_reset_summary)
    val errorColor = MaterialTheme.colorScheme.error

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = ScreenPadding,
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item(key = "general") {
            SettingsGroup(title = stringResource(R.string.power_insight_group_general)) {
                action(
                    title = intervalTitle,
                    summary = intervalSummary,
                    trailingIcon = Icons.Rounded.ChevronRight,
                    onClick = { showIntervalSheet = true },
                )
                toggle(
                    title = notifTitle,
                    summary = notifSummary,
                    checked = config.notificationEnabled,
                    enabled = state.monitoringEnabled,
                    onToggle = viewModel::setNotificationEnabled,
                )
            }
        }

        item(key = "autoreset") {
            SettingsGroup(title = stringResource(R.string.power_insight_group_auto_reset)) {
                toggle(
                    title = autoResetLevelTitle,
                    summary = autoResetLevelSummary,
                    checked = config.autoResetLevelEnabled,
                    onToggle = viewModel::setAutoResetLevelEnabled,
                )
                action(
                    title = autoResetPercentTitle,
                    summary = autoResetPercentSummary,
                    enabled = config.autoResetLevelEnabled,
                    trailingIcon = Icons.Rounded.ChevronRight,
                    onClick = { showResetLevelSheet = true },
                )
                toggle(
                    title = resetPluggedTitle,
                    summary = resetPluggedSummary,
                    checked = config.resetOnPlugged,
                    onToggle = viewModel::setResetOnPlugged,
                )
                toggle(
                    title = resetRebootTitle,
                    summary = resetRebootSummary,
                    checked = config.resetOnReboot,
                    onToggle = viewModel::setResetOnReboot,
                )
            }
        }

        item(key = "alarms") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsGroup(title = stringResource(R.string.power_insight_group_alarms)) {
                    toggle(
                        title = alarmTitle,
                        summary = alarmSummary,
                        checked = config.batteryAlarmEnabled,
                        onToggle = viewModel::setBatteryAlarmEnabled,
                    )
                    toggle(
                        title = fullChargeTitle,
                        summary = fullChargeSummary,
                        checked = config.fullChargeAlarmEnabled,
                        onToggle = viewModel::setFullChargeAlarmEnabled,
                    )
                }

                AnimatedVisibility(
                    visible = config.batteryAlarmEnabled,
                    enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                ) {
                    SettingsGroup {
                        custom { shape ->
                            ThresholdRow(
                                shape = shape,
                                low = config.batteryLowThreshold,
                                high = config.batteryHighThreshold,
                                onCommit = viewModel::setAlarmThresholds,
                            )
                        }
                        action(
                            title = alarmFreqTitle,
                            summary = alarmFreqSummary,
                            trailingIcon = Icons.Rounded.ChevronRight,
                            onClick = { showAlarmFreqSheet = true },
                        )
                        action(
                            title = alarmSoundTitle,
                            summary = alarmSoundSummary,
                            trailingIcon = Icons.Rounded.MusicNote,
                            onClick = onPickSound,
                        )
                        toggle(
                            title = alarmVibrateTitle,
                            summary = alarmVibrateSummary,
                            checked = config.alarmVibrate,
                            onToggle = viewModel::setAlarmVibrate,
                        )
                    }
                }
            }
        }

        item(key = "danger") {
            SettingsGroup {
                action(
                    title = manualResetTitle,
                    summary = manualResetSummary,
                    titleColor = errorColor,
                    onClick = { showResetConfirmSheet = true },
                )
            }
        }
    }

    if (showIntervalSheet) {
        val options = listOf(
            5_000 to stringResource(R.string.power_insight_interval_5s),
            10_000 to stringResource(R.string.power_insight_interval_10s),
            15_000 to stringResource(R.string.power_insight_interval_15s),
            30_000 to stringResource(R.string.power_insight_interval_30s),
            60_000 to stringResource(R.string.power_insight_interval_60s),
        )
        SingleChoiceSheet(
            title = intervalTitle,
            options = options.map { it.second },
            selectedIndex = options.indexOfFirst { it.first == config.monitorInterval },
            onDismiss = { showIntervalSheet = false },
            onSelect = { index ->
                viewModel.setMonitorInterval(options[index].first)
                showIntervalSheet = false
            },
        )
    }

    if (showAlarmFreqSheet) {
        SingleChoiceSheet(
            title = alarmFreqTitle,
            options = AlarmFrequencyLabels.map { stringResource(it) },
            selectedIndex = config.alarmFrequency,
            onDismiss = { showAlarmFreqSheet = false },
            onSelect = { index ->
                viewModel.setAlarmFrequency(index)
                showAlarmFreqSheet = false
            },
        )
    }

    if (showResetLevelSheet) {
        ResetLevelSheet(
            current = config.autoResetLevel,
            onDismiss = { showResetLevelSheet = false },
            onConfirm = { level ->
                viewModel.setAutoResetLevel(level)
                showResetLevelSheet = false
            },
        )
    }

    if (showResetConfirmSheet) {
        PowerInsightModalSheet(onDismissRequest = { showResetConfirmSheet = false }) {
            Text(
                text = stringResource(R.string.power_insight_reset_confirm_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.power_insight_reset_confirm_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = { showResetConfirmSheet = false },
                    shape = PowerInsightShapes.pill,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text(stringResource(R.string.power_insight_cancel))
                }
                Button(
                    onClick = {
                        viewModel.resetStats()
                        showResetConfirmSheet = false
                    },
                    shape = PowerInsightShapes.pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text(stringResource(R.string.power_insight_reset))
                }
            }
        }
    }
}

@Composable
private fun ThresholdRow(
    shape: Shape,
    low: Int,
    high: Int,
    onCommit: (Int, Int) -> Unit,
) {
    var range by remember(low, high) {
        mutableStateOf(low.toFloat()..high.toFloat())
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                InfoChip(
                    text = stringResource(
                        R.string.power_insight_threshold_low,
                        range.start.roundToInt(),
                    ),
                    color = accents.drain,
                    containerColor = accents.drainContainer,
                )
                InfoChip(
                    text = stringResource(
                        R.string.power_insight_threshold_high,
                        range.endInclusive.roundToInt(),
                    ),
                    color = accents.charge,
                    containerColor = accents.chargeContainer,
                )
            }
            Spacer(Modifier.height(8.dp))
            RangeSlider(
                value = range,
                onValueChange = { range = it },
                onValueChangeFinished = {
                    onCommit(range.start.roundToInt(), range.endInclusive.roundToInt())
                },
                valueRange = 1f..99f,
                steps = 97,
            )
        }
    }
}

@Composable
private fun ResetLevelSheet(
    current: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var value by remember { mutableFloatStateOf(current.toFloat()) }
    PowerInsightModalSheet(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.power_insight_auto_reset_level_percent),
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(
                R.string.power_insight_percent_value,
                value.roundToInt(),
            ),
            style = PowerInsightType.displayMetric,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(8.dp))
        Slider(
            value = value,
            onValueChange = { value = it },
            valueRange = 1f..100f,
            steps = 98,
        )
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = PowerInsightShapes.pill,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.power_insight_cancel))
            }
            Button(
                onClick = { onConfirm(value.roundToInt()) },
                shape = PowerInsightShapes.pill,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.power_insight_confirm))
            }
        }
    }
}

@Composable
private fun SingleChoiceSheet(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    PowerInsightModalSheet(onDismissRequest = onDismiss) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            options.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                Surface(
                    shape = groupedRowShape(index, options.size),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelect(index) },
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = isSelected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = onDismiss,
            shape = PowerInsightShapes.pill,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(stringResource(R.string.power_insight_cancel))
        }
    }
}

fun ringtoneTitle(context: Context, uriString: String?): String {
    val none = context.getString(R.string.power_insight_none)
    if (uriString.isNullOrEmpty()) return none
    return try {
        RingtoneManager.getRingtone(context, Uri.parse(uriString))
            ?.getTitle(context)
            ?: none
    } catch (e: Exception) {
        none
    }
}
