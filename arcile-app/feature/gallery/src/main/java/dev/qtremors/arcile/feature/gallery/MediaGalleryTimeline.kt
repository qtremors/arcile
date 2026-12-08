@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package dev.qtremors.arcile.feature.gallery

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

internal enum class TimeSection {
    TODAY, WEEK, MONTH, OLDER
}

internal fun getTimeSection(lastModified: Long, now: Long = System.currentTimeMillis()): TimeSection {
    val diff = now - lastModified
    val oneDay = 24 * 60 * 60 * 1000L
    val oneWeek = 7 * oneDay
    val oneMonth = 30 * oneDay
    return when {
        diff < oneDay -> TimeSection.TODAY
        diff < oneWeek -> TimeSection.WEEK
        diff < oneMonth -> TimeSection.MONTH
        else -> TimeSection.OLDER
    }
}

internal data class GroupKey(val label: String, val timestamp: Long) : Comparable<GroupKey> {
    override fun compareTo(other: GroupKey): Int {
        return other.timestamp.compareTo(this.timestamp)
    }
}

internal fun getWeekLabel(timestamp: Long): String {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = timestamp
    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
    cal.set(java.util.Calendar.MINUTE, 0)
    cal.set(java.util.Calendar.SECOND, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    
    val firstDayOfWeek = cal.firstDayOfWeek
    while (cal.get(java.util.Calendar.DAY_OF_WEEK) != firstDayOfWeek) {
        cal.add(java.util.Calendar.DAY_OF_MONTH, -1)
    }
    val startDate = cal.time
    
    cal.add(java.util.Calendar.DAY_OF_MONTH, 6)
    val endDate = cal.time
    
    val weekFormatter = java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault())
    val yearFormatter = java.text.SimpleDateFormat("yyyy", java.util.Locale.getDefault())
    
    return "${weekFormatter.format(startDate)} - ${weekFormatter.format(endDate)}, ${yearFormatter.format(startDate)}"
}

internal const val GALLERY_MAX_THUMBNAIL_PX = 512
