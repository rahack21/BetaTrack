package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoDelete
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BetaTrackViewModel
import com.example.ui.UiEvent
import com.example.ui.screens.AppDetailScreen
import com.example.ui.screens.AppPickerScreen
import com.example.ui.screens.CleanupScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BetaTrackTheme

private enum class RootTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TRACKER(R.string.nav_tracker, Icons.Rounded.GridView, Icons.Outlined.GridView),
    CLEANUP(R.string.nav_cleanup, Icons.Rounded.AutoDelete, Icons.Outlined.AutoDelete),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as BetaTrackApplication).container
        val factory = BetaTrackViewModel.Factory(
            repository = appContainer.trackedAppRepository,
            preferencesRepository = appContainer.preferencesRepository
        )

        setContent {
            val viewModel: BetaTrackViewModel = viewModel(factory = factory)
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            BetaTrackTheme(themeMode = preferences.themeMode) {
                BetaTrackApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun BetaTrackApp(viewModel: BetaTrackViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val pickerState by viewModel.pickerState.collectAsStateWithLifecycle()
    val readyApps by viewModel.readyToUninstallApps.collectAsStateWithLifecycle()
    val historyApps by viewModel.uninstalledHistoryApps.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(RootTab.TRACKER) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var selectedDetailPackage by rememberSaveable { mutableStateOf<String?>(null) }

    // System Uninstall Launcher
    val uninstallLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onUninstallActivityFinished()
    }

    // Auto-sync PackageManager state every time the app resumes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncWithDevice(showFeedback = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Collect one-shot UI events (snackbars, uninstall intents, share summary)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short
                    )
                }
                is UiEvent.LaunchUninstall -> {
                    try {
                        uninstallLauncher.launch(event.intent)
                    } catch (_: Exception) {
                        viewModel.openAppInfo(event.packageName)
                        snackbarHostState.showSnackbar(
                            message = "Opened App Info — tap Uninstall there",
                            duration = SnackbarDuration.Short
                        )
                    }
                }
                is UiEvent.ShareSummary -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "BetaTrack — Closed Beta Summary")
                        putExtra(Intent.EXTRA_TEXT, event.text)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Export BetaTrack Summary"))
                }
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        val activeOverlay = when {
            showPicker -> "picker"
            selectedDetailPackage != null -> "detail"
            else -> "tabs"
        }

        AnimatedContent(
            targetState = activeOverlay,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "root_navigation"
        ) { overlay ->
            when (overlay) {
                "picker" -> {
                    AppPickerScreen(
                        uiState = pickerState,
                        packageInspector = viewModel.packageInspector,
                        onBack = { showPicker = false },
                        onSearchChanged = viewModel::updatePickerSearch,
                        onToggleHideTracked = viewModel::togglePickerHideTracked,
                        onToggleUserOnly = viewModel::togglePickerUserOnly,
                        onGoalDaysChanged = viewModel::setPickerGoalDays,
                        onUseInstallTimeChanged = viewModel::setPickerUseInstallTime,
                        onToggleSelection = viewModel::togglePickerSelection,
                        onConfirmAdd = {
                            viewModel.confirmAddSelectedApps(onDone = { showPicker = false })
                        },
                        onAddManualPackage = { pkg ->
                            viewModel.addManualPackage(pkg, onSuccess = { showPicker = false })
                        }
                    )
                }

                "detail" -> {
                    val pkg = selectedDetailPackage.orEmpty()
                    val fallbackApp = remember(pkg, dashboardState.allApps) {
                        dashboardState.allApps.firstOrNull { it.packageName == pkg }
                    }
                    val observedApp by remember(pkg) { viewModel.observeApp(pkg) }
                        .collectAsStateWithLifecycle()
                    AppDetailScreen(
                        app = observedApp ?: fallbackApp,
                        packageInspector = viewModel.packageInspector,
                        onBack = { selectedDetailPackage = null },
                        onToggleDateCheckIn = viewModel::toggleDateCheckIn,
                        onOpenApp = viewModel::openTrackedApp,
                        onOpenAppInfo = viewModel::openAppInfo,
                        onOpenBetaLink = viewModel::openBetaLink,
                        onUninstallConfirmed = viewModel::requestUninstall,
                        onUpdateApp = viewModel::updateAppMetadata,
                        onRemoveFromTracker = viewModel::removeFromTracker
                    )
                }

                else -> {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        val useRail = maxWidth >= 600.dp
                        val openPickerAction = {
                            viewModel.loadInstalledAppsForPicker()
                            showPicker = true
                        }

                        if (useRail) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                NavigationRail(
                                    header = {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        FloatingActionButton(
                                            onClick = openPickerAction,
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.testTag("fab_add_app")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = stringResource(R.string.action_add_app)
                                            )
                                        }
                                    },
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    RootTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                TabIconWithBadge(
                                                    tab = tab,
                                                    selected = selected,
                                                    readyCount = readyApps.size
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                        )
                                    }
                                }

                                Scaffold(
                                    snackbarHost = { SnackbarHost(snackbarHostState) },
                                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                    modifier = Modifier.weight(1f)
                                ) { padding ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(padding),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        TabContent(
                                            currentTab = currentTab,
                                            viewModel = viewModel,
                                            dashboardState = dashboardState,
                                            readyApps = readyApps,
                                            historyApps = historyApps,
                                            preferences = preferences,
                                            onAddClick = openPickerAction,
                                            onAppClick = { selectedDetailPackage = it },
                                            modifier = Modifier.widthIn(max = 1040.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Scaffold(
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                floatingActionButton = {
                                    if (currentTab == RootTab.TRACKER) {
                                        ExtendedFloatingActionButton(
                                            onClick = openPickerAction,
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = null
                                                )
                                            },
                                            text = { Text(stringResource(R.string.action_add_app)) },
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.testTag("fab_add_app")
                                        )
                                    }
                                },
                                bottomBar = {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 2.dp
                                    ) {
                                        RootTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    TabIconWithBadge(
                                                        tab = tab,
                                                        selected = selected,
                                                        readyCount = readyApps.size
                                                    )
                                                },
                                                label = { Text(stringResource(tab.labelRes)) },
                                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            ) { padding ->
                                TabContent(
                                    currentTab = currentTab,
                                    viewModel = viewModel,
                                    dashboardState = dashboardState,
                                    readyApps = readyApps,
                                    historyApps = historyApps,
                                    preferences = preferences,
                                    onAddClick = openPickerAction,
                                    onAppClick = { selectedDetailPackage = it },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(padding)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: RootTab,
    selected: Boolean,
    readyCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    val label = stringResource(tab.labelRes)
    if (tab == RootTab.CLEANUP && readyCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (readyCount > 99) "99+" else "$readyCount")
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}

@Composable
private fun TabContent(
    currentTab: RootTab,
    viewModel: BetaTrackViewModel,
    dashboardState: com.example.ui.DashboardUiState,
    readyApps: List<com.example.data.TrackedAppEntity>,
    historyApps: List<com.example.data.TrackedAppEntity>,
    preferences: com.example.data.UserPreferences,
    onAddClick: () -> Unit,
    onAppClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (currentTab) {
        RootTab.TRACKER -> DashboardScreen(
            uiState = dashboardState,
            packageInspector = viewModel.packageInspector,
            onAddClick = onAddClick,
            onFilterSelected = viewModel::setFilter,
            onSortSelected = viewModel::setSort,
            onSearchChanged = viewModel::setSearchQuery,
            onSyncClick = { viewModel.syncWithDevice(showFeedback = true) },
            onAppClick = onAppClick,
            onCheckInClick = viewModel::toggleTodayCheckIn,
            onOpenAppClick = viewModel::openTrackedApp,
            onUninstallConfirmed = viewModel::requestUninstall,
            onRemoveFromTracker = viewModel::removeFromTracker,
            modifier = modifier
        )

        RootTab.CLEANUP -> CleanupScreen(
            readyApps = readyApps,
            historyApps = historyApps,
            packageInspector = viewModel.packageInspector,
            onAppClick = onAppClick,
            onUninstallSingle = viewModel::requestUninstall,
            onBatchUninstall = viewModel::startBatchUninstall,
            onRemoveHistory = viewModel::removeFromTracker,
            modifier = modifier
        )

        RootTab.SETTINGS -> SettingsScreen(
            preferences = preferences,
            trackedCount = dashboardState.allApps.size,
            onDefaultGoalChanged = viewModel::setDefaultGoalDays,
            onDefaultUseInstallTimeChanged = viewModel::setDefaultUseInstallTime,
            onAutoCheckInChanged = viewModel::setAutoCheckInOnOpen,
            onThemeModeChanged = viewModel::setThemeMode,
            onSyncNow = { viewModel.syncWithDevice(showFeedback = true) },
            onExportSummary = viewModel::exportSummary,
            modifier = modifier
        )
    }
}
