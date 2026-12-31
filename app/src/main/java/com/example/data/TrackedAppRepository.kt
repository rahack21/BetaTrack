package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class TrackedAppRepository(
    private val dao: TrackedAppDao,
    val packageInspector: PackageInspector
) {
    val allApps: Flow<List<TrackedAppEntity>> = dao.observeAll()

    fun observeApp(packageName: String): Flow<TrackedAppEntity?> = dao.observeByPackage(packageName)

    suspend fun getInstalledLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        packageInspector.getLaunchableApps()
    }

    suspend fun inspectPackage(packageName: String): InstalledAppInfo? = withContext(Dispatchers.IO) {
        packageInspector.inspectPackage(packageName.trim())
    }

    suspend fun addApps(
        apps: List<InstalledAppInfo>,
        goalDays: Int,
        useInstallTime: Boolean,
        category: String = BetaCategories.PLAY_CLOSED_BETA
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entities = apps.map { info ->
            val existing = dao.getByPackageOnce(info.packageName)
            if (existing != null) {
                existing.copy(
                    appName = info.appName,
                    versionName = info.versionName,
                    versionCode = info.versionCode,
                    firstInstallTime = info.firstInstallTime,
                    lastUpdateTime = info.lastUpdateTime,
                    isCurrentlyInstalled = true,
                    uninstalledAt = null,
                    goalDays = goalDays,
                    useInstallTime = useInstallTime
                )
            } else {
                TrackedAppEntity(
                    packageName = info.packageName,
                    appName = info.appName,
                    versionName = info.versionName,
                    versionCode = info.versionCode,
                    firstInstallTime = info.firstInstallTime,
                    lastUpdateTime = info.lastUpdateTime,
                    trackingStartTime = now,
                    useInstallTime = useInstallTime,
                    goalDays = goalDays,
                    category = category,
                    isCurrentlyInstalled = true,
                    addedAt = now
                )
            }
        }
        dao.upsertAll(entities)
    }

    suspend fun syncWithDevicePackages(): Int = withContext(Dispatchers.IO) {
        val tracked = dao.getAllOnce()
        if (tracked.isEmpty()) return@withContext 0
        val now = System.currentTimeMillis()
        var changedCount = 0

        for (app in tracked) {
            val live = packageInspector.inspectPackage(app.packageName)
            if (live != null) {
                val updated = app.copy(
                    appName = live.appName,
                    versionName = live.versionName,
                    versionCode = live.versionCode,
                    firstInstallTime = live.firstInstallTime,
                    lastUpdateTime = live.lastUpdateTime,
                    isCurrentlyInstalled = true,
                    uninstalledAt = null
                )
                if (updated != app) {
                    dao.update(updated)
                    changedCount++
                }
            } else if (app.isCurrentlyInstalled) {
                dao.update(
                    app.copy(
                        isCurrentlyInstalled = false,
                        uninstalledAt = now
                    )
                )
                changedCount++
            }
        }
        changedCount
    }

    suspend fun toggleCheckIn(packageName: String, dayKey: String) = withContext(Dispatchers.IO) {
        val app = dao.getByPackageOnce(packageName) ?: return@withContext
        dao.update(app.toggleCheckInForDate(dayKey))
    }

    suspend fun markOpenedAndCheckIn(packageName: String, autoCheckIn: Boolean) = withContext(Dispatchers.IO) {
        val app = dao.getByPackageOnce(packageName) ?: return@withContext
        val now = System.currentTimeMillis()
        val updated = if (autoCheckIn) {
            app.addCheckInForDate(DateFormatters.toDayKey(now)).copy(lastOpenedAt = now)
        } else {
            app.copy(lastOpenedAt = now)
        }
        dao.update(updated)
    }

    suspend fun updateApp(app: TrackedAppEntity) = withContext(Dispatchers.IO) {
        dao.update(app)
    }

    suspend fun removeFromTracker(packageName: String) = withContext(Dispatchers.IO) {
        dao.deleteByPackage(packageName)
    }

    fun buildExportSummary(apps: List<TrackedAppEntity>): String {
        val now = System.currentTimeMillis()
        val sb = StringBuilder()
        sb.appendLine("BetaTrack — Closed Beta Summary")
        sb.appendLine("Generated: ${DateFormatters.formatShortDate(now)}")
        sb.appendLine("Total Tracked: ${apps.size}")
        sb.appendLine()
        if (apps.isEmpty()) {
            sb.appendLine("No apps currently tracked.")
            return sb.toString()
        }
        for (app in apps.sortedByDescending { it.daysInstalled(now) }) {
            val status = when {
                !app.isCurrentlyInstalled -> "Uninstalled"
                app.isGoalMet(now) -> "Goal Met (Ready to Uninstall)"
                else -> "Active"
            }
            sb.appendLine("• ${app.appName} (${app.packageName})")
            sb.appendLine("  Status: $status | Progress: ${app.daysInstalled(now)}/${app.goalDays} days (${app.formatAgeCompact(now)})")
            sb.appendLine("  Check-ins: ${app.checkInDatesSet.size} | Category: ${app.category}")
            if (app.testerNotes.isNotBlank()) {
                sb.appendLine("  Notes: ${app.testerNotes.trim()}")
            }
            sb.appendLine()
        }
        return sb.toString().trim()
    }
}
