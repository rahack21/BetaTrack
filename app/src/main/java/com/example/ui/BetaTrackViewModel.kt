package com.example.ui

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BetaCategories
import com.example.data.DateFormatters
import com.example.data.InstalledAppInfo
import com.example.data.PackageInspector
import com.example.data.PreferencesRepository
import com.example.data.TrackedAppEntity
import com.example.data.TrackedAppRepository
import com.example.data.UserPreferences
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TrackerFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    READY("Goal Met"),
    DUE("Due Today"),
    UNINSTALLED("Uninstalled")
}

enum class TrackerSort(val label: String) {
    LEAST_DAYS("Fewest Days"),
    MOST_DAYS("Most Days"),
    PROGRESS("Progress"),
    NAME("Name A–Z")
}

data class TrackerStats(
    val activeCount: Int = 0,
    val readyCount: Int = 0,
    val dueTodayCount: Int = 0,
    val uninstalledCount: Int = 0,
    val totalInstalled: Int = 0,
    val averageProgress: Float = 0f
)

data class DashboardUiState(
    val allApps: List<TrackedAppEntity> = emptyList(),
    val filteredApps: List<TrackedAppEntity> = emptyList(),
    val stats: TrackerStats = TrackerStats(),
    val selectedFilter: TrackerFilter = TrackerFilter.ALL,
    val selectedSort: TrackerSort = TrackerSort.LEAST_DAYS,
    val searchQuery: String = "",
    val isSyncing: Boolean = false
)

data class AppPickerUiState(
    val isLoading: Boolean = false,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val trackedPackages: Set<String> = emptySet(),
    val selectedPackages: Set<String> = emptySet(),
    val searchQuery: String = "",
    val hideAlreadyTracked: Boolean = true,
    val userAppsOnly: Boolean = true,
    val goalDays: Int = 14,
    val useInstallTime: Boolean = true,
    val category: String = BetaCategories.PLAY_CLOSED_BETA
) {
    val visibleApps: List<InstalledAppInfo>
        get() {
            val q = searchQuery.trim().lowercase()
            return installedApps.filter { app ->
                (!userAppsOnly || !app.isSystemApp) &&
                    (!hideAlreadyTracked || app.packageName !in trackedPackages) &&
                    (q.isEmpty() ||
                        app.appName.lowercase().contains(q) ||
                        app.packageName.lowercase().contains(q))
            }
        }
}

sealed class UiEvent {
    data class ShowMessage(val message: String) : UiEvent()
    data class LaunchUninstall(val intent: Intent, val packageName: String) : UiEvent()
    data class ShareSummary(val text: String) : UiEvent()
}

class BetaTrackViewModel(
    private val repository: TrackedAppRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val packageInspector: PackageInspector get() = repository.packageInspector
    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences

    private val _selectedFilter = MutableStateFlow(TrackerFilter.ALL)
    private val _selectedSort = MutableStateFlow(TrackerSort.LEAST_DAYS)
    private val _searchQuery = MutableStateFlow("")
    private val _isSyncing = MutableStateFlow(false)
    private val _clockTick = MutableStateFlow(System.currentTimeMillis())

    private val _pickerState = MutableStateFlow(AppPickerUiState())
    val pickerState: StateFlow<AppPickerUiState> = _pickerState.asStateFlow()

    private val _uninstallQueue = MutableStateFlow<List<String>>(emptyList())
    val uninstallQueueCount: StateFlow<Int> = combine(_uninstallQueue) { it[0].size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    val dashboardState: StateFlow<DashboardUiState> = combine(
        repository.allApps,
        _selectedFilter,
        _selectedSort,
        _searchQuery,
        _isSyncing,
        _clockTick
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val apps = values[0] as List<TrackedAppEntity>
        val filter = values[1] as TrackerFilter
        val sort = values[2] as TrackerSort
        val query = values[3] as String
        val syncing = values[4] as Boolean
        val now = values[5] as Long

        val installed = apps.filter { it.isCurrentlyInstalled }
        val ready = installed.filter { it.isGoalMet(now) }
        val active = installed.filter { !it.isGoalMet(now) }
        val due = installed.filter { it.isDueCheckInToday(now) }
        val uninstalled = apps.filter { !it.isCurrentlyInstalled }
        val avgProgress = if (installed.isEmpty()) 0f else {
            installed.map { it.progressFraction(now) }.average().toFloat()
        }

        val stats = TrackerStats(
            activeCount = active.size,
            readyCount = ready.size,
            dueTodayCount = due.size,
            uninstalledCount = uninstalled.size,
            totalInstalled = installed.size,
            averageProgress = avgProgress
        )

        val q = query.trim().lowercase()
        val filtered = apps.filter { app ->
            val matchesFilter = when (filter) {
                TrackerFilter.ALL -> true
                TrackerFilter.ACTIVE -> app.isCurrentlyInstalled && !app.isGoalMet(now)
                TrackerFilter.READY -> app.isCurrentlyInstalled && app.isGoalMet(now)
                TrackerFilter.DUE -> app.isDueCheckInToday(now)
                TrackerFilter.UNINSTALLED -> !app.isCurrentlyInstalled
            }
            val matchesQuery = q.isEmpty() ||
                app.appName.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q) ||
                app.category.lowercase().contains(q)
            matchesFilter && matchesQuery
        }

        val sorted = when (sort) {
            TrackerSort.LEAST_DAYS -> filtered.sortedWith(
                compareBy<TrackedAppEntity> { !it.isCurrentlyInstalled }
                    .thenBy { it.daysInstalled(now) }
                    .thenBy { it.appName.lowercase() }
            )
            TrackerSort.MOST_DAYS -> filtered.sortedWith(
                compareBy<TrackedAppEntity> { !it.isCurrentlyInstalled }
                    .thenByDescending { it.daysInstalled(now) }
                    .thenBy { it.appName.lowercase() }
            )
            TrackerSort.PROGRESS -> filtered.sortedWith(
                compareBy<TrackedAppEntity> { !it.isCurrentlyInstalled }
                    .thenByDescending { it.progressFraction(now) }
                    .thenBy { it.appName.lowercase() }
            )
            TrackerSort.NAME -> filtered.sortedBy { it.appName.lowercase() }
        }

        DashboardUiState(
            allApps = apps,
            filteredApps = sorted,
            stats = stats,
            selectedFilter = filter,
            selectedSort = sort,
            searchQuery = query,
            isSyncing = syncing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    val readyToUninstallApps: StateFlow<List<TrackedAppEntity>> = combine(
        repository.allApps,
        _clockTick
    ) { apps, now ->
        apps.filter { it.isCurrentlyInstalled && it.isGoalMet(now) }
            .sortedByDescending { it.daysInstalled(now) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uninstalledHistoryApps: StateFlow<List<TrackedAppEntity>> = combine(
        repository.allApps,
        _clockTick
    ) { apps, _ ->
        apps.filter { !it.isCurrentlyInstalled }
            .sortedByDescending { it.uninstalledAt ?: it.addedAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observeApp(packageName: String): StateFlow<TrackedAppEntity?> {
        return repository.observeApp(packageName)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    fun setFilter(filter: TrackerFilter) {
        _selectedFilter.value = filter
    }

    fun setSort(sort: TrackerSort) {
        _selectedSort.value = sort
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun syncWithDevice(showFeedback: Boolean = false) {
        viewModelScope.launch {
            _isSyncing.value = true
            _clockTick.value = System.currentTimeMillis()
            val changed = repository.syncWithDevicePackages()
            _isSyncing.value = false
            if (showFeedback) {
                val msg = if (changed > 0) {
                    "Synced: $changed app status update${if (changed == 1) "" else "s"}"
                } else {
                    "All tracked apps are up to date"
                }
                _events.emit(UiEvent.ShowMessage(msg))
            }
        }
    }

    fun loadInstalledAppsForPicker() {
        val prefs = preferences.value
        val trackedPkgs = dashboardState.value.allApps.map { it.packageName }.toSet()
        _pickerState.value = _pickerState.value.copy(
            isLoading = true,
            trackedPackages = trackedPkgs,
            selectedPackages = emptySet(),
            searchQuery = "",
            goalDays = prefs.defaultGoalDays,
            useInstallTime = prefs.defaultUseInstallTime
        )
        viewModelScope.launch {
            val installed = repository.getInstalledLaunchableApps()
            val currentTracked = dashboardState.value.allApps.map { it.packageName }.toSet()
            _pickerState.value = _pickerState.value.copy(
                isLoading = false,
                installedApps = installed,
                trackedPackages = currentTracked
            )
        }
    }

    fun updatePickerSearch(query: String) {
        _pickerState.value = _pickerState.value.copy(searchQuery = query)
    }

    fun togglePickerHideTracked() {
        val cur = _pickerState.value
        _pickerState.value = cur.copy(hideAlreadyTracked = !cur.hideAlreadyTracked)
    }

    fun togglePickerUserOnly() {
        val cur = _pickerState.value
        _pickerState.value = cur.copy(userAppsOnly = !cur.userAppsOnly)
    }

    fun setPickerGoalDays(days: Int) {
        _pickerState.value = _pickerState.value.copy(goalDays = days.coerceIn(1, 365))
    }

    fun setPickerUseInstallTime(useInstallTime: Boolean) {
        _pickerState.value = _pickerState.value.copy(useInstallTime = useInstallTime)
    }

    fun setPickerCategory(category: String) {
        _pickerState.value = _pickerState.value.copy(category = category)
    }

    fun togglePickerSelection(packageName: String) {
        val cur = _pickerState.value
        val next = cur.selectedPackages.toMutableSet()
        if (!next.add(packageName)) next.remove(packageName)
        _pickerState.value = cur.copy(selectedPackages = next)
    }

    fun confirmAddSelectedApps(onDone: () -> Unit) {
        val state = _pickerState.value
        val chosen = state.installedApps.filter { it.packageName in state.selectedPackages }
        if (chosen.isEmpty()) return
        viewModelScope.launch {
            repository.addApps(
                apps = chosen,
                goalDays = state.goalDays,
                useInstallTime = state.useInstallTime,
                category = state.category
            )
            _events.emit(
                UiEvent.ShowMessage(
                    "Added ${chosen.size} app${if (chosen.size == 1) "" else "s"} to BetaTrack"
                )
            )
            onDone()
        }
    }

    fun addManualPackage(packageName: String, onSuccess: () -> Unit) {
        val trimmed = packageName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val found = repository.inspectPackage(trimmed)
            if (found == null) {
                _events.emit(UiEvent.ShowMessage("Package not found on this phone: $trimmed"))
                return@launch
            }
            val state = _pickerState.value
            repository.addApps(
                apps = listOf(found),
                goalDays = state.goalDays,
                useInstallTime = state.useInstallTime,
                category = state.category
            )
            _events.emit(UiEvent.ShowMessage("Added ${found.appName}"))
            onSuccess()
        }
    }

    fun toggleTodayCheckIn(packageName: String) {
        val today = DateFormatters.toDayKey(System.currentTimeMillis())
        viewModelScope.launch {
            repository.toggleCheckIn(packageName, today)
        }
    }

    fun toggleDateCheckIn(packageName: String, dayKey: String) {
        viewModelScope.launch {
            repository.toggleCheckIn(packageName, dayKey)
        }
    }

    fun openTrackedApp(app: TrackedAppEntity) {
        val opened = packageInspector.launchApp(app.packageName)
        viewModelScope.launch {
            if (opened) {
                repository.markOpenedAndCheckIn(
                    packageName = app.packageName,
                    autoCheckIn = preferences.value.autoCheckInOnOpen
                )
                if (preferences.value.autoCheckInOnOpen && !app.isCheckedInToday()) {
                    _events.emit(UiEvent.ShowMessage("Opened ${app.appName} • Today marked tested"))
                }
            } else {
                _events.emit(UiEvent.ShowMessage("Cannot launch ${app.appName}"))
            }
        }
    }

    fun openAppInfo(packageName: String) {
        if (!packageInspector.openAppDetailsSettings(packageName)) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("Could not open system App Info"))
            }
        }
    }

    fun openBetaLink(url: String) {
        if (!packageInspector.openExternalLink(url)) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("Enter a valid URL to open"))
            }
        }
    }

    private var lastUninstallPackage: String? = null

    fun requestUninstall(packageName: String) {
        lastUninstallPackage = packageName
        val intent = packageInspector.buildUninstallIntent(packageName)
        viewModelScope.launch {
            _events.emit(UiEvent.LaunchUninstall(intent, packageName))
        }
    }

    fun startBatchUninstall(packageNames: List<String>) {
        if (packageNames.isEmpty()) return
        _uninstallQueue.value = packageNames
        val first = packageNames.first()
        requestUninstall(first)
    }

    fun onUninstallActivityFinished() {
        viewModelScope.launch {
            val targetPkg = lastUninstallPackage
            lastUninstallPackage = null
            repository.syncWithDevicePackages()
            _clockTick.value = System.currentTimeMillis()
            val queue = _uninstallQueue.value
            if (queue.isNotEmpty()) {
                val remaining = queue.drop(1)
                _uninstallQueue.value = remaining
                if (remaining.isNotEmpty()) {
                    val next = remaining.first()
                    lastUninstallPackage = next
                    _events.emit(UiEvent.LaunchUninstall(packageInspector.buildUninstallIntent(next), next))
                } else {
                    _events.emit(UiEvent.ShowMessage("Cleanup queue finished"))
                }
            } else if (targetPkg != null) {
                val app = dashboardState.value.allApps.firstOrNull { it.packageName == targetPkg }
                val label = app?.appName ?: targetPkg
                if (!packageInspector.isPackageInstalled(targetPkg)) {
                    _events.emit(UiEvent.ShowMessage("$label uninstalled"))
                } else {
                    _events.emit(UiEvent.ShowMessage("$label is still installed"))
                }
            }
        }
    }

    fun updateAppMetadata(app: TrackedAppEntity) {
        viewModelScope.launch {
            repository.updateApp(app)
            _clockTick.value = System.currentTimeMillis()
        }
    }

    fun removeFromTracker(packageName: String, appName: String) {
        viewModelScope.launch {
            repository.removeFromTracker(packageName)
            _events.emit(UiEvent.ShowMessage("Removed $appName from BetaTrack"))
        }
    }

    fun exportSummary() {
        val text = repository.buildExportSummary(dashboardState.value.allApps)
        viewModelScope.launch {
            _events.emit(UiEvent.ShareSummary(text))
        }
    }

    fun setDefaultGoalDays(days: Int) = preferencesRepository.setDefaultGoalDays(days)
    fun setDefaultUseInstallTime(useInstall: Boolean) = preferencesRepository.setDefaultUseInstallTime(useInstall)
    fun setAutoCheckInOnOpen(enabled: Boolean) = preferencesRepository.setAutoCheckInOnOpen(enabled)
    fun setThemeMode(mode: ThemeMode) = preferencesRepository.setThemeMode(mode)

    class Factory(
        private val repository: TrackedAppRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BetaTrackViewModel(repository, preferencesRepository) as T
        }
    }
}
