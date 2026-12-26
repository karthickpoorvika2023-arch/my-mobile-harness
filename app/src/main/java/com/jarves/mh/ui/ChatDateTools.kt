package com.jarves.mh.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal enum class ChatAgeTier { TODAY, YESTERDAY, OLDER }

internal fun instantToLocalDate(instant: Instant): LocalDate =
    instant.atZone(ZoneId.systemDefault()).toLocalDate()

internal fun chatAgeTier(instant: Instant, today: LocalDate = LocalDate.now()): ChatAgeTier {
    val d = instantToLocalDate(instant)
    return when {
        d == today -> ChatAgeTier.TODAY
        d == today.minusDays(1) -> ChatAgeTier.YESTERDAY
        else -> ChatAgeTier.OLDER
    }
}

private val DATE_LABEL_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())

private val SHORT_DATE_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())

internal fun chatDateBucketLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> date.format(DATE_LABEL_FMT)
}

/**
 * Subtle WhatsApp-inspired bubble background tint by message age:
 * - Today: soft light green
 * - Yesterday: soft light yellow / off-white
 * - Older: soft light pink
 */
@Composable
internal fun chatBubbleAgeColor(tier: ChatAgeTier, isUser: Boolean): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (isDark) {
        when (tier) {
            ChatAgeTier.TODAY -> if (isUser) Color(0xFF1F3828) else Color(0xFF182A1E)
            ChatAgeTier.YESTERDAY -> if (isUser) Color(0xFF363322) else Color(0xFF28261A)
            ChatAgeTier.OLDER -> if (isUser) Color(0xFF3A252E) else Color(0xFF2B1C23)
        }
    } else {
        when (tier) {
            ChatAgeTier.TODAY -> if (isUser) Color(0xFFD8F3DC) else Color(0xFFEBF9EE)
            ChatAgeTier.YESTERDAY -> if (isUser) Color(0xFFFFF8DC) else Color(0xFFFFFCEF)
            ChatAgeTier.OLDER -> if (isUser) Color(0xFFFCE4EC) else Color(0xFFFFF0F5)
        }
    }
}

/** Centered WhatsApp-style rounded date header pill inside the chat timeline. */
@Composable
internal fun ChatDatePill(label: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            tonalElevation = 1.dp,
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

/** Compact search bar + calendar date picker button for ChatTab. */
@Composable
internal fun ChatSearchAndDateBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedDate: LocalDate?,
    onOpenCalendar: () -> Unit,
    onClearDate: () -> Unit,
    matchCount: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(6.dp))
                Box(Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = if (selectedDate != null) "Filtered · $matchCount msg" else "Search messages…",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Clear search",
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onSearchQueryChange("") },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (selectedDate != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                modifier = Modifier.clickable { onClearDate() },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = selectedDate.format(SHORT_DATE_FMT),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Clear date",
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (selectedDate != null) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            },
            modifier = Modifier.clickable { onOpenCalendar() },
        ) {
            Box(Modifier.padding(7.dp), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.CalendarMonth,
                    contentDescription = "Pick date",
                    modifier = Modifier.size(18.dp),
                    tint = if (selectedDate != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Interactive Year -> Month -> Day calendar dialog highlighting dates that contain messages.
 */
@Composable
internal fun ChatCalendarPickerDialog(
    availableDates: Set<LocalDate>,
    selectedDate: LocalDate?,
    onSelectDate: (LocalDate?) -> Unit,
    onDismiss: () -> Unit,
) {
    val today = remember { LocalDate.now() }
    val initial = selectedDate ?: today
    var pickedYear by remember { mutableIntStateOf(initial.year) }
    var pickedMonth by remember { mutableIntStateOf(initial.monthValue) }
    var mode by remember { mutableStateOf("day") } // "year" | "month" | "day"

    val yearOptions = remember(availableDates, today) {
        val years = (availableDates.map { it.year } + listOf(today.year - 2, today.year - 1, today.year, today.year + 1)).toSortedSet()
        years.toList()
    }
    val monthNames = remember {
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Jump to Date", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (mode == "month") MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { mode = if (mode == "month") "day" else "month" },
                    ) {
                        Text(
                            monthNames[pickedMonth - 1],
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (mode == "year") MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { mode = if (mode == "year") "day" else "year" },
                    ) {
                        Text(
                            pickedYear.toString(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        },
        text = {
            when (mode) {
                "year" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        yearOptions.forEach { yr ->
                            val hasAny = availableDates.any { it.year == yr }
                            val isSel = yr == pickedYear
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable {
                                    pickedYear = yr
                                    mode = "month"
                                },
                            ) {
                                Text(
                                    text = yr.toString(),
                                    fontSize = 13.sp,
                                    fontWeight = if (hasAny || isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
                "month" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (row in 0 until 4) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                for (col in 0 until 3) {
                                    val m = row * 3 + col + 1
                                    val hasAny = availableDates.any { it.year == pickedYear && it.monthValue == m }
                                    val isSel = m == pickedMonth
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.weight(1f).clickable {
                                            pickedMonth = m
                                            mode = "day"
                                        },
                                    ) {
                                        Text(
                                            text = monthNames[m - 1],
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.Center,
                                            fontWeight = if (hasAny || isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val ym = YearMonth.of(pickedYear, pickedMonth)
                    val firstDow = ym.atDay(1).dayOfWeek.value % 7 // Sun = 0
                    val daysInMonth = ym.lengthOfMonth()
                    val totalCells = ((firstDow + daysInMonth + 6) / 7) * 7
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth()) {
                            listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                                Text(
                                    d,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        for (week in 0 until totalCells / 7) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                for (dow in 0 until 7) {
                                    val dayNum = week * 7 + dow - firstDow + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val date = ym.atDay(dayNum)
                                        val hasMsg = date in availableDates
                                        val isSel = date == selectedDate
                                        val isToday = date == today
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isSel -> MaterialTheme.colorScheme.primary
                                                        hasMsg -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                        else -> Color.Transparent
                                                    },
                                                )
                                                .then(
                                                    if (isToday && !isSel) {
                                                        Modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                                    } else Modifier,
                                                )
                                                .clickable {
                                                    onSelectDate(date)
                                                    onDismiss()
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                fontSize = 12.sp,
                                                fontWeight = if (hasMsg || isSel || isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isSel -> MaterialTheme.colorScheme.onPrimary
                                                    hasMsg -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSelectDate(null)
                onDismiss()
            }) { Text("Show All") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
