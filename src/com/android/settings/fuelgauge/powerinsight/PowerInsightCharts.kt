/*
 * SPDX-FileCopyrightText: Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.android.settings.fuelgauge.powerinsight

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.android.internal.os.PowerInsightFlowSample
import com.android.internal.os.PowerInsightHistoryBucket
import com.android.settings.R
import kotlin.math.abs
import kotlin.math.roundToInt

private const val GRID_LINES = 5

@Composable
fun PowerFlowChart(
    samples: List<PowerInsightFlowSample>,
    charging: Boolean,
    currentNow: Int,
    powerWatts: Float,
    voltage: Int,
    avgCurrent: Int,
    minCurrent: Int,
    maxCurrent: Int,
    live: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent by animateColorAsState(
        targetValue = if (charging) accents.charge else accents.drain,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "flowAccent",
    )
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)

    var scrubbedIndex by remember(charging, samples.size) { mutableStateOf<Int?>(null) }
    val scrubbedSample = scrubbedIndex?.let { idx -> samples.getOrNull(idx) }

    val displayedMa = scrubbedSample?.let { abs(it.current) } ?: abs(currentNow)
    val subtitleText = if (scrubbedSample != null) {
        stringResource(
            R.string.power_insight_scrub_time,
            formatTimeShort(scrubbedSample.timestamp),
        )
    } else {
        "${formatWatts(powerWatts)} · $voltage mV"
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                AnimatedMetricText(
                    text = formatMilliamps(displayedMa),
                    style = PowerInsightType.displayMetric,
                    color = accent,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            InfoChip(
                text = when {
                    scrubbedSample != null -> stringResource(R.string.power_insight_inspecting)
                    samples.isEmpty() -> stringResource(R.string.power_insight_samples_none)
                    else -> stringResource(R.string.power_insight_samples_count, samples.size)
                },
                color = accent,
                containerColor = accent.copy(alpha = 0.14f),
            )
        }

        Spacer(Modifier.height(18.dp))

        if (samples.isEmpty()) {
            EmptyChartSurface(
                message = stringResource(
                    if (charging) {
                        R.string.power_insight_chart_empty_charging
                    } else {
                        R.string.power_insight_chart_empty_discharging
                    },
                ),
                gridColor = gridColor,
            )
        } else {
            FlowTrace(
                samples = samples,
                accent = accent,
                gridColor = gridColor,
                live = live && scrubbedIndex == null,
                charging = charging,
                avgCurrent = avgCurrent,
                minCurrent = minCurrent,
                maxCurrent = maxCurrent,
                scrubbedIndex = scrubbedIndex,
                onScrubIndex = { scrubbedIndex = it },
            )
        }

        Spacer(Modifier.height(18.dp))

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiniStat(
                    label = stringResource(R.string.power_insight_stat_average),
                    value = formatMilliamps(abs(avgCurrent)),
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(Modifier.height(26.dp), color = dividerColor)
                MiniStat(
                    label = stringResource(R.string.power_insight_stat_minimum),
                    value = formatMilliamps(abs(minCurrent)),
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(Modifier.height(26.dp), color = dividerColor)
                MiniStat(
                    label = stringResource(R.string.power_insight_stat_maximum),
                    value = formatMilliamps(abs(maxCurrent)),
                    valueColor = accent,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun FlowTrace(
    samples: List<PowerInsightFlowSample>,
    accent: Color,
    gridColor: Color,
    live: Boolean,
    charging: Boolean,
    avgCurrent: Int,
    minCurrent: Int,
    maxCurrent: Int,
    scrubbedIndex: Int?,
    onScrubIndex: (Int?) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val magnitudes = remember(samples) { FloatArray(samples.size) { abs(samples[it].current).toFloat() } }
    val targetPeak = remember(magnitudes) {
        var maxVal = 0f
        for (v in magnitudes) if (v > maxVal) maxVal = v
        maxVal.coerceAtLeast(100f) * 1.14f
    }
    val peak by animateFloatAsState(
        targetValue = targetPeak,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "chartPeak",
    )

    val reveal = remember(charging) { Animatable(0f) }
    val slowSpatial = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(charging) { reveal.animateTo(1f, slowSpatial) }

    val pulse = if (live) {
        rememberInfiniteTransition(label = "pulse").animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulseValue",
        ).value
    } else {
        0.5f
    }

    val linePath = remember { Path() }
    val fillPath = remember { Path() }

    val spoken = stringResource(
        if (charging) {
            R.string.power_insight_chart_a11y_charging
        } else {
            R.string.power_insight_chart_a11y_discharging
        },
        samples.size,
        abs(avgCurrent),
        abs(minCurrent),
        abs(maxCurrent),
    )

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(204.dp)
                .semantics { contentDescription = spoken }
                .pointerInput(samples.size, scrubbedIndex) {
                    if (samples.size <= 1) return@pointerInput
                    fun indexForX(x: Float): Int {
                        val fraction = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        return (fraction * (samples.size - 1)).roundToInt()
                    }
                    detectTapGestures(
                        onTap = { offset ->
                            val idx = indexForX(offset.x)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onScrubIndex(if (scrubbedIndex == idx) null else idx)
                        },
                    )
                }
                .pointerInput(samples.size) {
                    if (samples.size <= 1) return@pointerInput
                    var lastIdx = -1
                    fun indexForX(x: Float): Int {
                        val fraction = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        return (fraction * (samples.size - 1)).roundToInt()
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val idx = indexForX(offset.x)
                            lastIdx = idx
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onScrubIndex(idx)
                        },
                        onDragEnd = {
                            lastIdx = -1
                            onScrubIndex(null)
                        },
                        onDragCancel = {
                            lastIdx = -1
                            onScrubIndex(null)
                        },
                        onHorizontalDrag = { change, _ ->
                            val idx = indexForX(change.position.x)
                            if (idx != lastIdx) {
                                lastIdx = idx
                                onScrubIndex(idx)
                            }
                        },
                    )
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 6.dp.toPx()))

                for (i in 0 until GRID_LINES) {
                    val y = h * i / (GRID_LINES - 1)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (i == GRID_LINES - 1) null else dashEffect,
                    )
                }

                val count = magnitudes.size
                if (count == 0) return@Canvas
                val visibleCount = (count * reveal.value).roundToInt().coerceIn(1, count)

                fun pointX(index: Int): Float =
                    if (count > 1) w * index / (count - 1).toFloat() else w / 2f

                fun pointY(index: Int): Float =
                    (h - (magnitudes[index] / peak * h)).coerceIn(0f, h)

                if (visibleCount == 1) {
                    drawCircle(accent, radius = 5.dp.toPx(), center = Offset(pointX(0), pointY(0)))
                    return@Canvas
                }

                linePath.reset()
                var prevX = pointX(0)
                var prevY = pointY(0)
                linePath.moveTo(prevX, prevY)
                for (i in 1 until visibleCount) {
                    val curX = pointX(i)
                    val curY = pointY(i)
                    val midX = prevX + (curX - prevX) * 0.5f
                    linePath.cubicTo(midX, prevY, midX, curY, curX, curY)
                    prevX = curX
                    prevY = curY
                }

                fillPath.reset()
                fillPath.addPath(linePath)
                fillPath.lineTo(prevX, h)
                fillPath.lineTo(pointX(0), h)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accent.copy(alpha = 0.26f), Color.Transparent),
                    ),
                )

                drawPath(
                    path = linePath,
                    color = accent,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                val focusIndex = scrubbedIndex?.coerceIn(0, visibleCount - 1) ?: (visibleCount - 1)
                val focusX = pointX(focusIndex)
                val focusY = pointY(focusIndex)

                if (scrubbedIndex != null) {
                    drawLine(
                        color = accent.copy(alpha = 0.55f),
                        start = Offset(focusX, 0f),
                        end = Offset(focusX, h),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                    drawCircle(accent.copy(alpha = 0.24f), radius = 14.dp.toPx(), center = Offset(focusX, focusY))
                    drawCircle(accent, radius = 6.dp.toPx(), center = Offset(focusX, focusY))
                } else {
                    drawCircle(
                        accent.copy(alpha = 0.24f * pulse),
                        radius = 12.dp.toPx(),
                        center = Offset(focusX, focusY),
                    )
                    drawCircle(accent, radius = 5.dp.toPx(), center = Offset(focusX, focusY))
                }
            }

            Text(
                text = formatMilliamps(peak.roundToInt()),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp),
                style = PowerInsightType.monoSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.power_insight_axis_oldest),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (samples.size > 1 && scrubbedIndex == null) {
                Text(
                    text = stringResource(R.string.power_insight_chart_scrub_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
            Text(
                text = stringResource(R.string.power_insight_axis_now),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyChartSurface(message: String, gridColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(204.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 6.dp.toPx()))
            for (i in 0 until GRID_LINES) {
                val y = size.height * i / (GRID_LINES - 1)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (i == GRID_LINES - 1) null else dashEffect,
                )
            }
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun HourlyDrainChart(
    buckets: List<PowerInsightHistoryBucket>,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (buckets.isEmpty()) return

    val haptics = LocalHapticFeedback.current
    val drainColor = accents.drain
    val selectedColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val peak = remember(buckets) {
        buckets.maxOf { it.drainPercent }.coerceAtLeast(1)
    }
    val spoken = stringResource(
        R.string.power_insight_hourly_a11y,
        buckets.size,
        peak,
        formatHourLabel(buckets.maxByOrNull { it.drainPercent }?.hour ?: 0),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = spoken },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            buckets.forEachIndexed { index, bucket ->
                val isSelected = selectedIndex == index
                val fraction = (bucket.drainPercent.toFloat() / peak).coerceIn(0f, 1f)
                val animatedFraction by animateFloatAsState(
                    targetValue = fraction,
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    label = "bar${bucket.hour}",
                )
                val barColor by animateColorAsState(
                    targetValue = when {
                        isSelected -> selectedColor
                        selectedIndex != null -> drainColor.copy(alpha = 0.45f)
                        else -> drainColor
                    },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "barColor$index",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectIndex(if (isSelected) null else index)
                        },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val radius = (size.width / 2f).coerceAtMost(6.dp.toPx())
                        val barHeight = (size.height * animatedFraction)
                            .coerceAtLeast(if (bucket.drainPercent > 0) radius * 2 else 3.dp.toPx())
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(0f, 0f),
                            size = size,
                            cornerRadius = CornerRadius(radius),
                        )
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(0f, size.height - barHeight),
                            size = Size(size.width, barHeight),
                            cornerRadius = CornerRadius(radius),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatHourLabel(buckets.first().hour),
                style = PowerInsightType.monoSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val focused = selectedIndex?.let { buckets.getOrNull(it) }
            if (focused != null) {
                InfoChip(
                    text = "${formatHourLabel(focused.hour)} · −${focused.drainPercent}%",
                    color = selectedColor,
                    containerColor = selectedColor.copy(alpha = 0.14f),
                )
            } else {
                Text(
                    text = stringResource(R.string.power_insight_peak_percent, peak),
                    style = PowerInsightType.monoSmall,
                    color = drainColor,
                )
            }
            Text(
                text = formatHourLabel(buckets.last().hour),
                style = PowerInsightType.monoSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
