/*
 * SPDX-FileCopyrightText: 2026 kenway214
 * SPDX-FileCopyrightText: Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.android.settings.fuelgauge.powerinsight

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.settings.R

class PowerInsightActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PowerInsightTheme {
                PowerInsightRoot(onNavigateBack = ::finish)
            }
        }
    }
}

@Composable
fun PowerInsightRoot(
    onNavigateBack: () -> Unit,
    viewModel: PowerInsightViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(PowerInsightTab.Live) }
    var showHealthSheet by rememberSaveable { mutableStateOf(false) }
    var showSessionDetails by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(selectedTab) {
        viewModel.setActiveTab(selectedTab)
    }

    val ringtonePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data
                ?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            viewModel.setAlarmSound(uri?.toString())
        }
    }

    val currentSound = state.config.alarmSound
    val pickerTitle = stringResource(R.string.power_insight_alarm_sound)
    val launchRingtonePicker: () -> Unit = {
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, pickerTitle)
            if (!currentSound.isNullOrEmpty()) {
                putExtra(
                    RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                    Uri.parse(currentSound),
                )
            }
        }
        ringtonePicker.launch(intent)
    }

    BackHandler(enabled = showSessionDetails) {
        showSessionDetails = false
    }

    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    AnimatedContent(
        targetState = showSessionDetails,
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally(spatial) { it / 4 } + fadeIn(effects)) togetherWith
                    (slideOutHorizontally(spatial) { -it / 6 } + fadeOut(effects))
            } else {
                (slideInHorizontally(spatial) { -it / 6 } + fadeIn(effects)) togetherWith
                    (slideOutHorizontally(spatial) { it / 4 } + fadeOut(effects))
            }
        },
        label = "sessionNav",
    ) { inSession ->
        if (inSession) {
            SessionDetailsScreen(
                stats = state.stats,
                onBack = { showSessionDetails = false },
            )
        } else {
            PowerInsightMainScaffold(
                state = state,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                onNavigateBack = onNavigateBack,
                onRefresh = viewModel::refreshNow,
                onToggleMonitoring = viewModel::setEnabled,
                onOpenHealth = { showHealthSheet = true },
                onOpenSession = { showSessionDetails = true },
                viewModel = viewModel,
                onPickSound = launchRingtonePicker,
            )
        }
    }

    if (showHealthSheet) {
        BatteryHealthSheet(
            stats = state.stats,
            onDismiss = { showHealthSheet = false },
        )
    }
}

@Composable
private fun PowerInsightMainScaffold(
    state: PowerInsightUiState,
    selectedTab: PowerInsightTab,
    onSelectTab: (PowerInsightTab) -> Unit,
    onNavigateBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleMonitoring: (Boolean) -> Unit,
    onOpenHealth: () -> Unit,
    onOpenSession: () -> Unit,
    viewModel: PowerInsightViewModel,
    onPickSound: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val tabSpatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val tabEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    val refreshRotation = if (state.refreshing) {
        rememberInfiniteTransition(label = "refreshSpin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "refreshAngle",
        ).value
    } else {
        0f
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.power_insight_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.power_insight_navigate_up),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        enabled = state.serviceAvailable && !state.refreshing,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.power_insight_refresh),
                            modifier = Modifier.graphicsLayer { rotationZ = refreshRotation },
                        )
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding()),
        ) {
            when {
                state.loading -> LoadingPane()
                !state.serviceAvailable -> ServiceUnavailablePane()
                else -> AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        val shift: (Int) -> Int = { full -> full / 10 }
                        (
                            slideInHorizontally(tabSpatial) {
                                if (forward) shift(it) else -shift(it)
                            } + fadeIn(tabEffects)
                            ) togetherWith (
                            slideOutHorizontally(tabSpatial) {
                                if (forward) -shift(it) else shift(it)
                            } + fadeOut(tabEffects)
                            )
                    },
                    label = "tabContent",
                    modifier = Modifier.fillMaxSize(),
                ) { tab ->
                    when (tab) {
                        PowerInsightTab.Live -> RealtimeScreen(
                            state = state,
                            onToggleMonitoring = onToggleMonitoring,
                            onOpenHealth = onOpenHealth,
                            onOpenSession = onOpenSession,
                        )
                        PowerInsightTab.History -> HistoryScreen(state.history)
                        PowerInsightTab.Apps -> AppsScreen(state.apps)
                        PowerInsightTab.Settings -> PowerInsightConfigScreen(
                            state = state,
                            viewModel = viewModel,
                            onPickSound = onPickSound,
                        )
                    }
                }
            }

            ExpressiveNavPillBar(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun LoadingPane(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ServiceUnavailablePane(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            icon = Icons.Rounded.Warning,
            title = stringResource(R.string.power_insight_service_unavailable_title),
            body = stringResource(R.string.power_insight_service_unavailable_body),
        )
    }
}
