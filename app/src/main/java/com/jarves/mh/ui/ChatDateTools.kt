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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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

private val WEEKDAY_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())

private val MONTH_DAY_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

private val MONTH_YEAR_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

private val SHORT_DATE_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())

internal fun chatDateBucketLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when {
    date == today -> "Today"
    date == today.minusDays(1) -> "Yesterday"
    date.isAfter(today.minusDays(7)) -> date.format(WEEKDAY_FMT)
    date.isAfter(today.minusDays(30)) -> date.format(MONTH_DAY_FMT)
    else -> date.format(MONTH_YEAR_FMT)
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
    activeMatchIndex: Int = 0,
    onPrevMatch: (() -> Unit)? = null,
    onNextMatch: (() -> Unit)? = null,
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
        if (searchQuery.isNotBlank() && matchCount > 0 && onPrevMatch != null && onNextMatch != null) {
            Text(
                text = "${(activeMatchIndex + 1).coerceIn(1, matchCount)}/$matchCount",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
            )
            Icon(
                Icons.Default.KeyboardArrowUp,
                contentDescription = "Previous match",
                modifier = Modifier.size(20.dp).clickable { onPrevMatch() },
                tint = MaterialTheme.colorScheme.primary,
            )
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = "Next match",
                modifier = Modifier.size(20.dp).clickable { onNextMatch() },
                tint = MaterialTheme.colorScheme.primary,
            )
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
 * Dark Orange-themed Calendar Dialog matching the requested design:
 * - Dark card background (#18181B), white text, PocketOrange (#FF9800) accents
 * - Orange calendar day badge in header showing selected day number
 * - Month dropdown pill + Year / 10-year decade zoom picker with < / > arrows
 * - SUN header in orange, dimmed prev/next-month overflow days
 * - Shows Pin / Bookmark folder badges for the selected date
 * - Big orange Confirm button
 */
@Composable
internal fun ChatCalendarPickerDialog(
    availableDates: Set<LocalDate>,
    selectedDate: LocalDate?,
    folderLabelsByDate: Map<LocalDate, List<String>> = emptyMap(),
    onSelectDate: (LocalDate?) -> Unit,
    onSelectFolderOnDate: ((LocalDate, String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val today = remember { LocalDate.now() }
    val orange = Color(0xFFFF9800)
    val cardBg = Color(0xFF18181B)
    val pillBg = Color(0xFF27272A)
    var candidateDate by remember { mutableStateOf(selectedDate ?: today) }
    var pickedYear by remember { mutableIntStateOf((selectedDate ?: today).year) }
    var pickedMonth by remember { mutableIntStateOf((selectedDate ?: today).monthValue) }
    var decadeStart by remember { mutableIntStateOf(((selectedDate ?: today).year / 10) * 10) }
    var selectedFolderLabel by remember(candidateDate) { mutableStateOf<String?>(null) }
    var mode by remember { mutableStateOf("day") } // "day" | "month" | "year"

    val monthNames = remember {
        listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December",
        )
    }
    val shortMonths = remember {
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cardBg,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Select Date",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    // Desk-calendar orange badge with top binder rings + DEC 2026 + large day number
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(bottom = 0.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0xFFE65100)),
                            )
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0xFFE65100)),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = orange,
                            shadowElevation = 4.dp,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFF57C00))
                                        .padding(horizontal = 10.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "${shortMonths[candidateDate.monthValue - 1].uppercase(Locale.US)} ${candidateDate.year}",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                                Text(
                                    text = String.format(Locale.US, "%02d", candidateDate.dayOfMonth),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .width(52.dp)
                                        .height(4.dp)
                                        .background(Color(0xFFE65100)),
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (mode == "month") orange.copy(alpha = 0.25f) else pillBg,
                        modifier = Modifier.clickable { mode = if (mode == "month") "day" else "month" },
                    ) {
                        Text(
                            text = "${monthNames[pickedMonth - 1]} ▾",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (mode == "month") orange else Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (mode == "year") orange.copy(alpha = 0.25f) else pillBg,
                        modifier = Modifier.clickable {
                            decadeStart = (pickedYear / 10) * 10
                            mode = if (mode == "year") "day" else "year"
                        },
                    ) {
                        Text(
                            text = if (mode == "year") "$decadeStart–${decadeStart + 9} ▾" else "$pickedYear ▾",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (mode == "year") orange else Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (mode) {
                    "year" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = { decadeStart -= 10 }) {
                                Text("‹ ${decadeStart - 10}", color = orange, fontSize = 12.sp)
                            }
                            Text(
                                text = "$decadeStart – ${decadeStart + 9}",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            TextButton(onClick = { decadeStart += 10 }) {
                                Text("${decadeStart + 10} ›", color = orange, fontSize = 12.sp)
                            }
                        }
                        val years = (decadeStart..decadeStart + 9).toList()
                        for (row in 0 until 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                for (col in 0 until 5) {
                                    val yr = years[row * 5 + col]
                                    val isSel = yr == pickedYear
                                    val hasAny = availableDates.any { it.year == yr }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) orange else if (hasAny) orange.copy(alpha = 0.22f) else pillBg,
                                        modifier = Modifier.weight(1f).clickable {
                                            pickedYear = yr
                                            candidateDate = candidateDate.withYear(yr)
                                            mode = "month"
                                        },
                                    ) {
                                        Text(
                                            text = yr.toString(),
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center,
                                            fontWeight = if (isSel || hasAny) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) Color.Black else if (hasAny) orange else Color.White,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    "month" -> {
                        for (row in 0 until 4) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                for (col in 0 until 3) {
                                    val m = row * 3 + col + 1
                                    val isSel = m == pickedMonth
                                    val hasAny = availableDates.any { it.year == pickedYear && it.monthValue == m }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) orange else if (hasAny) orange.copy(alpha = 0.22f) else pillBg,
                                        modifier = Modifier.weight(1f).clickable {
                                            pickedMonth = m
                                            val maxDay = YearMonth.of(pickedYear, m).lengthOfMonth()
                                            candidateDate = LocalDate.of(pickedYear, m, candidateDate.dayOfMonth.coerceAtMost(maxDay))
                                            mode = "day"
                                        },
                                    ) {
                                        Text(
                                            text = shortMonths[m - 1],
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.Center,
                                            fontWeight = if (isSel || hasAny) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) Color.Black else if (hasAny) orange else Color.White,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        val ym = YearMonth.of(pickedYear, pickedMonth)
                        val prevYm = ym.minusMonths(1)
                        val firstDow = ym.atDay(1).dayOfWeek.value % 7 // Sun = 0
                        val daysInMonth = ym.lengthOfMonth()
                        val daysInPrev = prevYm.lengthOfMonth()
                        val totalCells = ((firstDow + daysInMonth + 6) / 7) * 7
                        Row(Modifier.fillMaxWidth()) {
                            listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT").forEachIndexed { idx, d ->
                                Text(
                                    text = d,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx == 0) orange else Color.White.copy(alpha = 0.72f),
                                )
                            }
                        }
                        for (week in 0 until totalCells / 7) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                for (dow in 0 until 7) {
                                    val cellIdx = week * 7 + dow
                                    val dayNum = cellIdx - firstDow + 1
                                    val inCurrent = dayNum in 1..daysInMonth
                                    val cellDate = when {
                                        dayNum < 1 -> prevYm.atDay(daysInPrev + dayNum)
                                        dayNum > daysInMonth -> ym.plusMonths(1).atDay(dayNum - daysInMonth)
                                        else -> ym.atDay(dayNum)
                                    }
                                    val hasMsg = cellDate in availableDates
                                    val hasFolders = !folderLabelsByDate[cellDate].isNullOrEmpty()
                                    val isSel = cellDate == candidateDate
                                    val isToday = cellDate == today
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                when {
                                                    isSel -> orange.copy(alpha = 0.25f)
                                                    hasMsg && inCurrent -> Color.White.copy(alpha = 0.08f)
                                                    else -> Color.Transparent
                                                },
                                            )
                                            .then(
                                                if (isSel) Modifier.border(1.5.dp, orange, RoundedCornerShape(8.dp))
                                                else if (isToday) Modifier.border(1.dp, orange.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                                else Modifier,
                                            )
                                            .clickable {
                                                candidateDate = cellDate
                                                pickedYear = cellDate.year
                                                pickedMonth = cellDate.monthValue
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = String.format(Locale.US, "%02d", cellDate.dayOfMonth),
                                                fontSize = 12.sp,
                                                fontWeight = if (isSel || hasMsg) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    !inCurrent -> Color.White.copy(alpha = 0.28f)
                                                    isSel -> orange
                                                    dow == 0 -> orange
                                                    else -> Color.White
                                                },
                                            )
                                            if (hasFolders || hasMsg) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(if (hasFolders) orange else Color.White.copy(alpha = 0.55f)),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // Show Pin / Bookmark folder labels saved on candidateDate
                val dateFolders = folderLabelsByDate[candidateDate].orEmpty()
                if (dateFolders.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        dateFolders.forEach { label ->
                            val isFolderSelected = selectedFolderLabel == label
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isFolderSelected) orange else orange.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .then(
                                        if (isFolderSelected) Modifier.border(1.dp, Color.White, RoundedCornerShape(8.dp))
                                        else Modifier,
                                    )
                                    .clickable {
                                        selectedFolderLabel = if (isFolderSelected) null else label
                                    },
                            ) {
                                Text(
                                    text = if (isFolderSelected) "✓ $label" else label,
                                    fontSize = 10.sp,
                                    color = if (isFolderSelected) Color.Black else orange,
                                    fontWeight = if (isFolderSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row {
                    TextButton(onClick = {
                        onSelectDate(null)
                        onDismiss()
                    }) { Text("Show All", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp) }
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = orange,
                    modifier = Modifier.clickable {
                        val pickedFolder = selectedFolderLabel
                        if (pickedFolder != null && onSelectFolderOnDate != null) {
                            onSelectFolderOnDate(candidateDate, pickedFolder)
                        } else {
                            onSelectDate(candidateDate)
                        }
                        onDismiss()
                    },
                ) {
                    Text(
                        text = "Confirm",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp),
                    )
                }
            }
        },
    )
}

/**
 * Compact floating side button showing the 3 message age color dots (Green / Yellow / Pink).
 * Tapping expands a quick jump menu to scroll directly to the start of Today, Yesterday, or Older messages.
 */
@Composable
internal fun ChatAgeColorJumpButton(
    todayCount: Int,
    yesterdayCount: Int,
    olderCount: Int,
    onJumpToTier: (ChatAgeTier) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val greenDot = Color(0xFF4CAF50)
    val yellowDot = Color(0xFFFFCA28)
    val pinkDot = Color(0xFFF06292)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (expanded) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF18181B).copy(alpha = 0.96f),
                shadowElevation = 6.dp,
                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val items = listOf(
                        Triple(ChatAgeTier.TODAY, "Today ($todayCount)", greenDot),
                        Triple(ChatAgeTier.YESTERDAY, "Yesterday ($yesterdayCount)", yellowDot),
                        Triple(ChatAgeTier.OLDER, "Older ($olderCount)", pinkDot),
                    )
                    items.forEach { (tier, label, dotColor) ->
                        val count = when (tier) {
                            ChatAgeTier.TODAY -> todayCount
                            ChatAgeTier.YESTERDAY -> yesterdayCount
                            ChatAgeTier.OLDER -> olderCount
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (count > 0) dotColor.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable(enabled = count > 0) {
                                    expanded = false
                                    onJumpToTier(tier)
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (count > 0) dotColor else dotColor.copy(alpha = 0.3f)),
                            )
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (count > 0) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (count > 0) Color.White else Color.White.copy(alpha = 0.35f),
                            )
                        }
                    }
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFF18181B).copy(alpha = 0.88f),
            shadowElevation = 4.dp,
            modifier = Modifier
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                .clickable { expanded = !expanded },
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (todayCount > 0) greenDot else greenDot.copy(alpha = 0.25f)))
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (yesterdayCount > 0) yellowDot else yellowDot.copy(alpha = 0.25f)))
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (olderCount > 0) pinkDot else pinkDot.copy(alpha = 0.25f)))
            }
        }
    }
}
