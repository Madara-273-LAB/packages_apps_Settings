/*
 * SPDX-FileCopyrightText: Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.android.settings.fuelgauge.powerinsight

import android.os.BatteryManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ModeNight
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.internal.os.PowerInsightAppUsage
import com.android.internal.os.PowerInsightHistoryBucket
import com.android.settings.R
import kotlin.math.roundToInt

private val ScreenPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp)

@Composable
fun RealtimeScreen(
    state: PowerInsightUiState,
    onToggleMonitoring: (Boolean) -> Unit,
    onOpenHealth: () -> Unit,
    onOpenSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = state.stats
    val charging = stats.isCharging
    val live = state.serviceAvailable && state.monitoringEnabled

    var showCharging by remember { mutableStateOf(charging) }
    LaunchedEffect(charging) { showCharging = charging }

    val visibleSamples = remember(state.flow, showCharging) {
        state.flow.filter { it.isCharging == showCharging }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = ScreenPadding,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "hero") {
                BatteryTelemetryHeroCard(
                    state = state,
                    onToggleMonitoring = onToggleMonitoring,
                )
            }

            item(key = "chart") {
                Surface(
                    shape = PowerInsightShapes.hero,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(20.dp)) {
                        ExpressiveSegmentedControl(
                            options = listOf(
                                stringResource(R.string.power_insight_mode_charging),
                                stringResource(R.string.power_insight_mode_discharging),
                            ),
                            selectedIndex = if (showCharging) 0 else 1,
                            onSelect = { showCharging = it == 0 },
                            activeContainerColor = if (showCharging) {
                                accents.chargeContainer
                            } else {
                                accents.drainContainer
                            },
                            activeContentColor = if (showCharging) {
                                accents.charge
                            } else {
                                accents.drain
                            },
                        )
                        Spacer(Modifier.height(20.dp))
                        PowerFlowChart(
                            samples = visibleSamples,
                            charging = showCharging,
                            currentNow = stats.currentNow,
                            powerWatts = stats.powerWatts,
                            voltage = stats.voltage,
                            avgCurrent = stats.avgCurrent,
                            minCurrent = stats.minCurrent,
                            maxCurrent = stats.maxCurrent,
                            live = live && showCharging == charging,
                        )
                    }
                }
            }

            if (isWide) {
                item(key = "bento_wide_1") {
                    TileRow {
                        HealthTile(stats.healthPercent, stats.cycleCount, onOpenHealth, Modifier.weight(1f))
                        SessionTile(stats, onOpenSession, Modifier.weight(1f))
                        ActiveDrainTile(stats.activeDrainRate, Modifier.weight(1f))
                        IdleDrainTile(stats.idleDrainRate, Modifier.weight(1f))
                    }
                }
                item(key = "bento_wide_2") {
                    TileRow {
                        ScreenOnTile(stats.screenOnTime, Modifier.weight(1f))
                        DeepSleepTile(stats.deepSleepTime, Modifier.weight(1f))
                    }
                }
            } else {
                item(key = "bento_summary") {
                    TileRow {
                        HealthTile(stats.healthPercent, stats.cycleCount, onOpenHealth, Modifier.weight(1f))
                        SessionTile(stats, onOpenSession, Modifier.weight(1f))
                    }
                }
                item(key = "bento_drain") {
                    TileRow {
                        ActiveDrainTile(stats.activeDrainRate, Modifier.weight(1f))
                        IdleDrainTile(stats.idleDrainRate, Modifier.weight(1f))
                    }
                }
                item(key = "bento_time") {
                    TileRow {
                        ScreenOnTile(stats.screenOnTime, Modifier.weight(1f))
                        DeepSleepTile(stats.deepSleepTime, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryTelemetryHeroCard(
    state: PowerInsightUiState,
    onToggleMonitoring: (Boolean) -> Unit,
) {
    val stats = state.stats
    val enabled = state.monitoringEnabled
    val available = state.serviceAvailable
    val charging = stats.isCharging
    val active = enabled && available

    val badgeContainer = when {
        !active -> MaterialTheme.colorScheme.surfaceContainerHighest
        charging -> accents.chargeContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val badgeContent = when {
        !active -> MaterialTheme.colorScheme.onSurfaceVariant
        charging -> accents.charge
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val statusText = when {
        !available -> stringResource(R.string.power_insight_status_service_unavailable)
        !enabled -> stringResource(R.string.power_insight_status_paused)
        charging -> stringResource(R.string.power_insight_status_charging)
        else -> stringResource(R.string.power_insight_status_active)
    }
    val statusColor = when {
        !available -> MaterialTheme.colorScheme.error
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        charging -> accents.charge
        else -> MaterialTheme.colorScheme.primary
    }
    val meterColor by animateColorAsState(
        targetValue = when {
            !active -> MaterialTheme.colorScheme.outline
            charging -> accents.charge
            stats.level <= 20 -> accents.drain
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "heroMeterColor",
    )

    val plugType = pluggedSourceType(stats.plugged)
    val plugLabel = when (plugType) {
        BatteryManager.BATTERY_PLUGGED_AC -> stringResource(R.string.power_insight_plug_ac)
        BatteryManager.BATTERY_PLUGGED_USB -> stringResource(R.string.power_insight_plug_usb)
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> stringResource(R.string.power_insight_plug_wireless)
        else -> null
    }
    val plugIcon = when (plugType) {
        BatteryManager.BATTERY_PLUGGED_USB -> Icons.Rounded.Usb
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> Icons.Rounded.Wifi
        else -> Icons.Rounded.Power
    }

    Surface(
        shape = PowerInsightShapes.hero,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpressiveShapeBadge(
                    icon = when {
                        !available -> Icons.Rounded.Warning
                        charging -> Icons.Rounded.BatteryChargingFull
                        enabled -> Icons.Rounded.Bolt
                        else -> Icons.Rounded.PowerSettingsNew
                    },
                    containerColor = badgeContainer,
                    contentColor = badgeContent,
                    active = active,
                    charging = charging,
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AnimatedMetricText(
                            text = if (stats.level > 0) "${stats.level}%" else "—",
                            style = PowerInsightType.heroLevel,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (plugLabel != null && charging) {
                            InfoChip(
                                text = plugLabel,
                                icon = plugIcon,
                                color = accents.charge,
                                containerColor = accents.chargeContainer,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = statusColor,
                    )
                }
                Spacer(Modifier.width(12.dp))
                PowerInsightSwitch(
                    checked = enabled,
                    onCheckedChange = onToggleMonitoring,
                    enabled = available,
                )
            }

            Spacer(Modifier.height(18.dp))

            WavyMeter(
                progress = (stats.level / 100f).coerceIn(0f, 1f),
                color = meterColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                animate = active && charging,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val tempColor = thermalAccent(stats.temp)
                InfoChip(
                    text = formatTempCelsius(stats.temp),
                    icon = Icons.Rounded.DeviceThermostat,
                    color = tempColor,
                    containerColor = tempColor.copy(alpha = 0.14f),
                )
                if (stats.voltage > 0) {
                    InfoChip(
                        text = "${stats.voltage} mV",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                }
                if (stats.totalCapacity > 0) {
                    InfoChip(
                        text = formatMah(stats.totalCapacity),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthTile(
    healthPercent: Float,
    cycleCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExpressiveMetricCard(
        label = stringResource(R.string.power_insight_battery_health),
        value = formatPercent(healthPercent),
        subValue = stringResource(R.string.power_insight_cycles, cycleCount),
        icon = Icons.Rounded.Favorite,
        iconTint = accents.health,
        valueColor = accents.health,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun SessionTile(
    stats: com.android.internal.os.PowerInsightStats,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sub = if (stats.isCharging && stats.chargingDurationTime > 0L) {
        formatDuration(stats.chargingDurationTime)
    } else {
        stringResource(R.string.power_insight_session_sub)
    }
    ExpressiveMetricCard(
        label = stringResource(R.string.power_insight_session),
        value = stringResource(R.string.power_insight_session_value),
        subValue = sub,
        icon = Icons.Rounded.Assessment,
        iconTint = MaterialTheme.colorScheme.primary,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun ActiveDrainTile(rate: Float, modifier: Modifier = Modifier) {
    ExpressiveMetricCard(
        label = stringResource(R.string.power_insight_active_drain),
        value = formatRate(rate),
        subValue = stringResource(R.string.power_insight_screen_on_lower),
        icon = Icons.Rounded.FlashOn,
        iconTint = accents.drain,
        modifier = modifier,
    )
}

@Composable
private fun IdleDrainTile(rate: Float, modifier: Modifier = Modifier) {
    ExpressiveMetricCard(
        label = stringResource(R.string.power_insight_idle_drain),
        value = formatRate(rate),
        subValue = stringResource(R.string.power_insight_screen_off_lower),
        icon = Icons.Rounded.ModeNight,
        iconTint = accents.sleep,
        modifier = modifier,
    )
}

@Composable
private fun ScreenOnTile(screenOnTime: Long, modifier: Modifier = Modifier) {
    ExpressiveMetricCard(
        label = stringResource(R.string.power_insight_screen_on),
        value = formatDuration(screenOnTime),
        icon = Icons.Rounded.WbSunny,
        iconTint = accents.awake,
        modifier = modifier,
    )
}

@Composable
private fun DeepSleepTile(deepSleepTime: Long, modifier: Modifier = Modifier) {
    ExpressiveMetricCard(
        label = stringResource(R.string.power_insight_deep_sleep),
        value = formatDuration(deepSleepTime),
        icon = Icons.Rounded.Bedtime,
        iconTint = accents.sleep,
        modifier = modifier,
    )
}

@Composable
private fun TileRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun HistoryScreen(
    buckets: List<PowerInsightHistoryBucket>,
    modifier: Modifier = Modifier,
) {
    if (buckets.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                icon = Icons.Rounded.History,
                title = stringResource(R.string.power_insight_history_empty_title),
                body = stringResource(R.string.power_insight_history_empty_body),
            )
        }
        return
    }

    val peakDrain = remember(buckets) { buckets.maxOf { it.drainPercent }.coerceAtLeast(1) }
    var selectedIndex by remember(buckets.size) { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = ScreenPadding,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "overview") {
            Surface(
                shape = PowerInsightShapes.hero,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.power_insight_drain_by_hour),
                        style = PowerInsightType.sectionTitle,
                    )
                    Spacer(Modifier.height(16.dp))
                    HourlyDrainChart(
                        buckets = buckets,
                        selectedIndex = selectedIndex,
                        onSelectIndex = { selectedIndex = it },
                    )
                }
            }
        }

        item(key = "spacer") { Spacer(Modifier.height(14.dp)) }

        itemsIndexed(
            items = buckets,
            key = { index, bucket -> "bucket-$index-${bucket.hour}" },
        ) { index, bucket ->
            HistoryRow(
                bucket = bucket,
                peakDrain = peakDrain,
                highlighted = selectedIndex == index,
                shape = groupedRowShape(index, buckets.size),
                onClick = { selectedIndex = if (selectedIndex == index) null else index },
            )
        }
    }
}

@Composable
private fun HistoryRow(
    bucket: PowerInsightHistoryBucket,
    peakDrain: Int,
    highlighted: Boolean,
    shape: Shape,
    onClick: () -> Unit,
) {
    val container by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "historyRowBg",
    )
    Surface(
        onClick = onClick,
        shape = shape,
        color = container,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatHourLabel(bucket.hour),
                style = PowerInsightType.monoLabel,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.width(56.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        R.string.power_insight_screen_on_duration,
                        formatDuration(bucket.screenOnMs),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                ShareBar(
                    progress = bucket.drainPercent.toFloat() / peakDrain,
                    color = if (highlighted) MaterialTheme.colorScheme.primary else accents.drain,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = stringResource(
                    R.string.power_insight_drain_percent,
                    bucket.drainPercent,
                ),
                style = PowerInsightType.monoLabel,
                color = if (highlighted) MaterialTheme.colorScheme.primary else accents.drain,
            )
        }
    }
}

@Composable
fun AppsScreen(
    apps: List<PowerInsightAppUsage>,
    modifier: Modifier = Modifier,
) {
    if (apps.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                icon = Icons.Rounded.Apps,
                title = stringResource(R.string.power_insight_apps_empty_title),
                body = stringResource(R.string.power_insight_apps_empty_body),
            )
        }
        return
    }

    val totalMah = remember(apps) {
        apps.sumOf { it.consumedPowerMah }.coerceAtLeast(0.1)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = ScreenPadding,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "header") {
            Surface(
                shape = PowerInsightShapes.hero,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.power_insight_since_last_charge),
                            style = PowerInsightType.sectionTitle,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.power_insight_apps_summary,
                                apps.size,
                                formatMahPrecise(totalMah),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    InfoChip(
                        text = formatMahPrecise(totalMah),
                        color = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    )
                }
            }
        }

        itemsIndexed(
            items = apps,
            key = { index, app -> "app-$index-${app.packageName ?: "unknown"}" },
        ) { index, app ->
            AppRow(
                app = app,
                share = (app.consumedPowerMah / totalMah).toFloat(),
                shape = groupedRowShape(index, apps.size),
            )
        }
    }
}

@Composable
private fun AppRow(
    app: PowerInsightAppUsage,
    share: Float,
    shape: Shape,
) {
    val label = app.appLabel
        ?: app.packageName
        ?: stringResource(R.string.power_insight_unknown_app)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(packageName = app.packageName, label = label)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatMahPrecise(app.consumedPowerMah),
                        style = PowerInsightType.monoLabel,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.power_insight_app_row_detail,
                        (share * 100).roundToInt(),
                        formatDuration(app.foregroundTimeMs),
                        formatDuration(app.backgroundTimeMs),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                ShareBar(
                    progress = share,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                )
            }
        }
    }
}
