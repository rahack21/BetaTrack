package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object BetaCategories {
    const val PLAY_CLOSED_BETA = "Play Closed Beta"
    const val INTERNAL_TEST = "Internal Test"
    const val SIDELOADED = "Side-loaded APK"
    const val DAILY_UTILITY = "Daily Utility"

    val all = listOf(PLAY_CLOSED_BETA, INTERNAL_TEST, SIDELOADED, DAILY_UTILITY)
}

@Entity(tableName = "tracked_apps")
data class TrackedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val trackingStartTime: Long,
    val useInstallTime: Boolean = true,
    val goalDays: Int = 14,
    val category: String = BetaCategories.PLAY_CLOSED_BETA,
    val betaLink: String = "",
    val testerNotes: String = "",
    val isCurrentlyInstalled: Boolean = true,
    val uninstalledAt: Long? = null,
    val isArchived: Boolean = false,
    val checkInDatesCsv: String = "",
    val lastOpenedAt: Long? = null,
    val addedAt: Long = System.currentTimeMillis()
) {
    /** Anchor timestamp used for day counting. */
    val anchorTimeMillis: Long
        get() = if (useInstallTime && firstInstallTime > 0L) firstInstallTime else trackingStartTime

    fun elapsedMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val end = if (!isCurrentlyInstalled && uninstalledAt != null) uninstalledAt else nowMillis
        return (end - anchorTimeMillis).coerceAtLeast(0L)
    }

    fun daysInstalled(nowMillis: Long = System.currentTimeMillis()): Int {
        return TimeUnit.MILLISECONDS.toDays(elapsedMillis(nowMillis)).toInt()
    }

    fun remainingHoursOfCurrentDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val totalHours = TimeUnit.MILLISECONDS.toHours(elapsedMillis(nowMillis))
        return (totalHours % 24L).toInt()
    }

    fun progressFraction(nowMillis: Long = System.currentTimeMillis()): Float {
        if (goalDays <= 0) return 1f
        val targetMillis = TimeUnit.DAYS.toMillis(goalDays.toLong()).toFloat()
        return (elapsedMillis(nowMillis).toFloat() / targetMillis).coerceIn(0f, 1f)
    }

    fun remainingDays(nowMillis: Long = System.currentTimeMillis()): Int {
        return (goalDays - daysInstalled(nowMillis)).coerceAtLeast(0)
    }

    fun isGoalMet(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return daysInstalled(nowMillis) >= goalDays
    }

    fun readyDateMillis(): Long {
        return anchorTimeMillis + TimeUnit.DAYS.toMillis(goalDays.toLong())
    }

    val checkInDatesSet: Set<String>
        get() = checkInDatesCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    fun isCheckedInToday(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return checkInDatesSet.contains(DateFormatters.toDayKey(nowMillis))
    }

    fun isDueCheckInToday(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return isCurrentlyInstalled && !isGoalMet(nowMillis) && !isCheckedInToday(nowMillis)
    }

    fun currentStreak(nowMillis: Long = System.currentTimeMillis()): Int {
        val dates = checkInDatesSet
        if (dates.isEmpty()) return 0
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        // If not checked in today yet, start checking from yesterday
        val todayKey = DateFormatters.toDayKey(cal.timeInMillis)
        if (!dates.contains(todayKey)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        while (dates.contains(DateFormatters.toDayKey(cal.timeInMillis))) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    fun toggleCheckInForDate(dayKey: String): TrackedAppEntity {
        val updated = checkInDatesSet.toMutableSet()
        if (updated.contains(dayKey)) {
            updated.remove(dayKey)
        } else {
            updated.add(dayKey)
        }
        return copy(checkInDatesCsv = updated.sorted().joinToString(","))
    }

    fun addCheckInForDate(dayKey: String): TrackedAppEntity {
        val updated = checkInDatesSet.toMutableSet()
        updated.add(dayKey)
        return copy(checkInDatesCsv = updated.sorted().joinToString(","))
    }

    fun formatAgeCompact(nowMillis: Long = System.currentTimeMillis()): String {
        val days = daysInstalled(nowMillis)
        val hrs = remainingHoursOfCurrentDay(nowMillis)
        return when {
            days == 0 && hrs == 0 -> "< 1h"
            days == 0 -> "${hrs}h"
            hrs == 0 -> "${days}d"
            else -> "${days}d ${hrs}h"
        }
    }
}

object DateFormatters {
    private val dayKeyLocale = Locale.US

    fun toDayKey(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", dayKeyLocale).format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(millis))
    }

    fun formatCompactDate(millis: Long): String {
        return SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(millis))
    }

    fun formatTimeAgo(millis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = (nowMillis - millis).coerceAtLeast(0L)
        val days = TimeUnit.MILLISECONDS.toDays(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff) % 24
        return when {
            days == 0L && hours == 0L -> "Just now"
            days == 0L -> "${hours}h ago"
            days == 1L -> "1 day ago"
            else -> "$days days ago"
        }
    }
}
