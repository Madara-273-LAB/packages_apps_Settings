/*
 * SPDX-FileCopyrightText: Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.android.settings.fuelgauge.powerinsight

import android.app.Activity
import android.os.BatteryManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.android.settings.widget.SettingsOverscroll
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class PowerInsightAccents(
    val charge: Color,
    val chargeContainer: Color,
    val drain: Color,
    val drainContainer: Color,
    val sleep: Color,
    val sleepContainer: Color,
    val awake: Color,
    val awakeContainer: Color,
    val health: Color,
    val healthContainer: Color,
    val thermalCool: Color,
    val thermalWarm: Color,
    val thermalHot: Color,
)

private val LightAccents = PowerInsightAccents(
    charge = Color(0xFF146C38),
    chargeContainer = Color(0xFFB7F3C9),
    drain = Color(0xFFB3261E),
    drainContainer = Color(0xFFFFDAD6),
    sleep = Color(0xFF533991),
    sleepContainer = Color(0xFFE9DDFF),
    awake = Color(0xFF7D5700),
    awakeContainer = Color(0xFFFFDEA6),
    health = Color(0xFF98385C),
    healthContainer = Color(0xFFFFD9E3),
    thermalCool = Color(0xFF006495),
    thermalWarm = Color(0xFF8C5000),
    thermalHot = Color(0xFFB3261E),
)

private val DarkAccents = PowerInsightAccents(
    charge = Color(0xFF82DB9F),
    chargeContainer = Color(0xFF005228),
    drain = Color(0xFFFFB4AB),
    drainContainer = Color(0xFF7E1D17),
    sleep = Color(0xFFCDBCFF),
    sleepContainer = Color(0xFF3B2078),
    awake = Color(0xFFF4BF4F),
    awakeContainer = Color(0xFF5E4000),
    health = Color(0xFFFFB0C9),
    healthContainer = Color(0xFF7B2145),
    thermalCool = Color(0xFF8BCEFF),
    thermalWarm = Color(0xFFFFB86B),
    thermalHot = Color(0xFFFFB4AB),
)

val LocalPowerInsightAccents = staticCompositionLocalOf { LightAccents }

val accents: PowerInsightAccents
    @Composable
    @ReadOnlyComposable
    get() = LocalPowerInsightAccents.current

@Composable
fun PowerInsightTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseScheme = if (darkTheme) {
        dynamicDarkColorScheme(context)
    } else {
        dynamicLightColorScheme(context)
    }
    val colorScheme = baseScheme.copy(
        background = baseScheme.surfaceContainer,
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
    ) {
        CompositionLocalProvider(
            LocalPowerInsightAccents provides if (darkTheme) DarkAccents else LightAccents,
        ) {
            SettingsOverscroll(content = content)
        }
    }
}

object PowerInsightType {
    private const val TABULAR_NUMS = "tnum"

    val heroLevel: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.displayMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1.25).sp,
            fontFeatureSettings = TABULAR_NUMS,
        )

    val displayMetric: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.headlineLarge.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.75).sp,
            fontFeatureSettings = TABULAR_NUMS,
        )

    val metric: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.headlineSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.25).sp,
            fontFeatureSettings = TABULAR_NUMS,
        )

    val tileMetric: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = TABULAR_NUMS,
        )

    val monoLabel: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = TABULAR_NUMS,
        )

    val monoSmall: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.labelSmall.copy(
            fontFeatureSettings = TABULAR_NUMS,
        )

    val sectionTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.SemiBold,
        )

    val groupHeader: TextStyle
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.25.sp,
        )
}

private val GroupOuterCorner = 24.dp
private val GroupInnerCorner = 6.dp

fun groupedRowShape(index: Int, count: Int): Shape {
    if (count <= 1) return RoundedCornerShape(GroupOuterCorner)
    return when (index) {
        0 -> RoundedCornerShape(
            topStart = GroupOuterCorner,
            topEnd = GroupOuterCorner,
            bottomStart = GroupInnerCorner,
            bottomEnd = GroupInnerCorner,
        )
        count - 1 -> RoundedCornerShape(
            topStart = GroupInnerCorner,
            topEnd = GroupInnerCorner,
            bottomStart = GroupOuterCorner,
            bottomEnd = GroupOuterCorner,
        )
        else -> RoundedCornerShape(GroupInnerCorner)
    }
}

object PowerInsightShapes {
    val hero = RoundedCornerShape(32.dp)
    val card = RoundedCornerShape(24.dp)
    val tile = RoundedCornerShape(22.dp)
    val pill = CircleShape
    val chip = RoundedCornerShape(14.dp)
    val groupOuter = RoundedCornerShape(GroupOuterCorner)
    val groupInner = RoundedCornerShape(GroupInnerCorner)

    val chargingBadge: Shape
        @Composable get() = MaterialShapes.Cookie6Sided.toShape()

    val activeBadge: Shape
        @Composable get() = MaterialShapes.Clover4Leaf.toShape()

    val emptyBadge: Shape
        @Composable get() = MaterialShapes.Cookie4Sided.toShape()
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val hours = minutes / 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%dh %02dm", hours, minutes % 60)
    } else {
        String.format(Locale.getDefault(), "%dm %02ds", minutes, totalSeconds % 60)
    }
}

fun formatDurationPrecise(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val seconds = totalSeconds % 60
    val totalMinutes = totalSeconds / 60
    val minutes = totalMinutes % 60
    val hours = totalMinutes / 60
    return when {
        hours > 0 -> String.format(Locale.getDefault(), "%dh %dm %ds", hours, minutes, seconds)
        minutes > 0 -> String.format(Locale.getDefault(), "%dm %ds", minutes, seconds)
        else -> String.format(Locale.getDefault(), "%ds", seconds)
    }
}

fun formatDateTime(timestamp: Long): String {
    if (timestamp <= 0L) return "—"
    val format = SimpleDateFormat("h:mm a, d MMM", Locale.getDefault())
    return format.format(Date(timestamp))
}

fun formatTimeShort(timestamp: Long): String {
    if (timestamp <= 0L) return "—"
    val format = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return format.format(Date(timestamp))
}

fun formatHourLabel(hour: Int): String =
    String.format(Locale.getDefault(), "%02d:00", hour)

fun formatPercent(value: Float, decimals: Int = 1): String =
    String.format(Locale.getDefault(), "%.${decimals}f%%", value)

fun formatRate(percentPerHour: Float): String =
    String.format(Locale.getDefault(), "%.1f%%/h", percentPerHour)

fun formatMah(mah: Int): String =
    String.format(Locale.getDefault(), "%d mAh", mah)

fun formatMahPrecise(mah: Double): String =
    String.format(Locale.getDefault(), "%.1f mAh", mah)

fun formatMilliamps(ma: Int): String =
    String.format(Locale.getDefault(), "%d mA", ma)

fun formatWatts(watts: Float): String =
    String.format(Locale.getDefault(), "%.2f W", watts)

fun formatTempCelsius(tempTenths: Int): String {
    if (tempTenths <= 0) return "—"
    return String.format(Locale.getDefault(), "%.1f°C", tempTenths / 10f)
}

@Composable
@ReadOnlyComposable
fun thermalAccent(tempTenths: Int): Color {
    val celsius = tempTenths / 10f
    return when {
        celsius >= 41f -> accents.thermalHot
        celsius >= 36f -> accents.thermalWarm
        else -> accents.thermalCool
    }
}

fun pluggedSourceType(plugged: Int): Int = when {
    (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> BatteryManager.BATTERY_PLUGGED_AC
    (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> BatteryManager.BATTERY_PLUGGED_USB
    (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> BatteryManager.BATTERY_PLUGGED_WIRELESS
    else -> 0
}

private const val CYCLE_BUDGET = 800f
private const val CYCLE_MAX_PENALTY = 35f
private const val CAPACITY_WEIGHT = 0.7f
private const val CYCLE_WEIGHT = 0.3f

@Immutable
data class BatteryHealthBreakdown(
    val capacityHealth: Float,
    val cycleHealth: Float,
    val weightedHealth: Float,
)

fun batteryHealthBreakdown(capacityHealth: Float, cycleCount: Int): BatteryHealthBreakdown {
    val penalty = ((cycleCount / CYCLE_BUDGET) * CYCLE_MAX_PENALTY).coerceIn(0f, CYCLE_MAX_PENALTY)
    val cycleHealth = (100f - penalty).coerceIn(0f, 100f)
    val weighted = ((capacityHealth * CAPACITY_WEIGHT) + (cycleHealth * CYCLE_WEIGHT))
        .coerceIn(0f, 100f)
    return BatteryHealthBreakdown(
        capacityHealth = capacityHealth.coerceIn(0f, 100f),
        cycleHealth = cycleHealth,
        weightedHealth = weighted,
    )
}
