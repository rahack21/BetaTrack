package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.core.content.pm.PackageInfoCompat
import java.util.concurrent.TimeUnit

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val isSystemApp: Boolean
) {
    fun installedDaysAgo(nowMillis: Long = System.currentTimeMillis()): Int {
        return TimeUnit.MILLISECONDS.toDays((nowMillis - firstInstallTime).coerceAtLeast(0L)).toInt()
    }
}

class PackageInspector(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    /**
     * Loads all launchable apps visible via our Play-policy-compliant <queries> filter.
     */
    fun getLaunchableApps(): List<InstalledAppInfo> {
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val selfPkg = context.packageName
        val resolveInfos = pm.queryIntentActivities(launcherIntent, 0)
        val seen = mutableSetOf<String>()
        val results = mutableListOf<InstalledAppInfo>()

        for (resolve in resolveInfos) {
            val pkg = resolve.activityInfo?.packageName ?: continue
            if (pkg == selfPkg || !seen.add(pkg)) continue
            val info = getPackageInfoSafe(pkg) ?: continue
            val appInfo = info.applicationInfo ?: continue
            val label = resolve.loadLabel(pm).toString().ifBlank {
                appInfo.loadLabel(pm).toString().ifBlank { pkg }
            }
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            results.add(
                InstalledAppInfo(
                    packageName = pkg,
                    appName = label,
                    versionName = info.versionName ?: "1.0",
                    versionCode = PackageInfoCompat.getLongVersionCode(info),
                    firstInstallTime = info.firstInstallTime,
                    lastUpdateTime = info.lastUpdateTime,
                    isSystemApp = isSystem && !isUpdatedSystem
                )
            )
        }
        return results.sortedBy { it.appName.lowercase() }
    }

    fun inspectPackage(packageName: String): InstalledAppInfo? {
        val info = getPackageInfoSafe(packageName) ?: return null
        val appInfo = info.applicationInfo ?: return null
        val label = appInfo.loadLabel(pm).toString().ifBlank { packageName }
        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        return InstalledAppInfo(
            packageName = packageName,
            appName = label,
            versionName = info.versionName ?: "1.0",
            versionCode = PackageInfoCompat.getLongVersionCode(info),
            firstInstallTime = info.firstInstallTime,
            lastUpdateTime = info.lastUpdateTime,
            isSystemApp = isSystem && !isUpdatedSystem
        )
    }

    fun loadAppIcon(packageName: String): Drawable? {
        return try {
            pm.getApplicationIcon(packageName)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    fun launchApp(packageName: String): Boolean {
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun buildUninstallIntent(packageName: String): Intent {
        return Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
        }
    }

    fun isPackageInstalled(packageName: String): Boolean {
        return getPackageInfoSafe(packageName) != null
    }

    fun openAppDetailsSettings(packageName: String): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openExternalLink(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun getPackageInfoSafe(packageName: String): PackageInfo? {
        return try {
            pm.getPackageInfo(packageName, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }
}
