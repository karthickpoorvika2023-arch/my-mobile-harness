package com.jarves.mh.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal enum class ChatAgeTier { TODAY, YESTERDAY, OLDER }

/** User-customizable accent colors for the 3 chat age groups (Today / Yesterday / Older). */
internal data class ChatAgePalette(
    val today: Color = Color(0xFF4CAF50),
    val yesterday: Color = Color(0xFFFFCA28),
    val older: Color = Color(0xFFF06292),
    val background: Color? = null,
) {
    fun colorFor(tier: ChatAgeTier): Color = when (tier) {
        ChatAgeTier.TODAY -> today
        ChatAgeTier.YESTERDAY -> yesterday
        ChatAgeTier.OLDER -> older
    }
}

internal val LocalChatAgePalette = androidx.compose.runtime.compositionLocalOf { ChatAgePalette() }

internal val CHAT_AGE_COLOR_SWATCHES = listOf(
    Color(0xFF4CAF50), // Green
    Color(0xFF26A69A), // Teal
    Color(0xFF00BCD4), // Cyan
    Color(0xFF2196F3), // Blue
    Color(0xFF5C6BC0), // Indigo
    Color(0xFF9C27B0), // Purple
    Color(0xFFF06292), // Pink
    Color(0xFFEF5350), // Red
    Color(0xFFFF7043), // Deep Orange
    Color(0xFFFF9800), // Orange
    Color(0xFFFFCA28), // Yellow
    Color(0xFF9CCC65), // Lime
)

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
 * Returns the exact user-selected bubble color & brightness without darkening/dimming.
 */
@Composable
internal fun chatBubbleAgeColor(tier: ChatAgeTier, isUser: Boolean): Color {
    val palette = LocalChatAgePalette.current
    return palette.colorFor(tier).copy(alpha = 1f)
}

/** Picks crisp black text on bright bubble colors and white text on dark bubble colors. */
internal fun autoContrastTextColor(background: Color): Color =
    if (background.luminance() >= 0.45f) Color(0xFF111111) else Color(0xFFFFFFFF)

internal fun autoContrastSecondaryTextColor(background: Color): Color =
    if (background.luminance() >= 0.45f) Color(0xFF2B2B2B) else Color(0xFFE0E0E0)

internal fun autoContrastLinkColor(background: Color): Color =
    if (background.luminance() >= 0.45f) Color(0xFF0B4F9E) else Color(0xFFFFD580)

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
 * Compact floating side button showing the 3 customizable message age color dots.
 * - Tap to expand jump menu (Today / Yesterday / Older) + "Colors" customizer.
 * - Long-press to open the color customizer directly.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatAgeColorJumpButton(
    todayCount: Int,
    yesterdayCount: Int,
    olderCount: Int,
    onJumpToTier: (ChatAgeTier) -> Unit,
    onPaletteChanged: (ChatAgePalette) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var initialPickerTarget by remember { mutableStateOf(ColorTarget.TODAY) }
    val palette = LocalChatAgePalette.current
    val todayDot = palette.today
    val yesterdayDot = palette.yesterday
    val olderDot = palette.older
    val bgDot = palette.background ?: MaterialTheme.colorScheme.background
    val gapPx = with(LocalDensity.current) { 6.dp.roundToPx() }
    val marginPx = with(LocalDensity.current) { 8.dp.roundToPx() }
    val popupPositionProvider = remember(gapPx, marginPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val x = (anchorBounds.right - popupContentSize.width)
                    .coerceIn(marginPx, (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx))
                val aboveY = anchorBounds.top - popupContentSize.height - gapPx
                val y = if (aboveY >= marginPx) {
                    aboveY
                } else {
                    (anchorBounds.bottom + gapPx)
                        .coerceAtMost((windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx))
                }
                return IntOffset(x, y)
            }
        }
    }

    if (showColorPicker) {
        ChatAgeColorPickerDialog(
            initial = palette,
            initialTarget = initialPickerTarget,
            onSave = { updated ->
                onPaletteChanged(updated)
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false },
        )
    }

    Box(modifier = modifier) {
        if (expanded) {
            Popup(
                popupPositionProvider = popupPositionProvider,
                onDismissRequest = { expanded = false },
                properties = PopupProperties(
                    focusable = true,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                ),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF18181B).copy(alpha = 0.96f),
                    shadowElevation = 6.dp,
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .width(IntrinsicSize.Max)
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val items = listOf(
                            Triple(ChatAgeTier.TODAY, "Today ($todayCount)", todayDot),
                            Triple(ChatAgeTier.YESTERDAY, "Yesterday ($yesterdayCount)", yesterdayDot),
                            Triple(ChatAgeTier.OLDER, "Older ($olderCount)", olderDot),
                        )
                        items.forEach { (tier, label, dotColor) ->
                            val count = when (tier) {
                                ChatAgeTier.TODAY -> todayCount
                                ChatAgeTier.YESTERDAY -> yesterdayCount
                                ChatAgeTier.OLDER -> olderCount
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgDot.copy(alpha = 0.2f))
                                .clickable {
                                    expanded = false
                                    initialPickerTarget = ColorTarget.BACKGROUND
                                    showColorPicker = true
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(bgDot)
                                    .border(0.8.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                            )
                            Text(
                                text = "Background",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    expanded = false
                                    initialPickerTarget = ColorTarget.TODAY
                                    showColorPicker = true
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Customize colors",
                                tint = Color(0xFFFFB74D),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Colors",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFFB74D),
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
                .combinedClickable(
                    onClick = { expanded = !expanded },
                    onLongClick = {
                        expanded = false
                        initialPickerTarget = ColorTarget.TODAY
                        showColorPicker = true
                    },
                ),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (todayCount > 0) todayDot else todayDot.copy(alpha = 0.25f)))
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (yesterdayCount > 0) yesterdayDot else yesterdayDot.copy(alpha = 0.25f)))
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (olderCount > 0) olderDot else olderDot.copy(alpha = 0.25f)))
            }
        }
    }
}

internal enum class ColorTarget { TODAY, YESTERDAY, OLDER, BACKGROUND }

@Composable
internal fun ChatAgeColorPickerDialog(
    initial: ChatAgePalette,
    onSave: (ChatAgePalette) -> Unit,
    onDismiss: () -> Unit,
    initialTarget: ColorTarget = ColorTarget.TODAY,
) {
    val defaultBg = MaterialTheme.colorScheme.background
    var activeTarget by remember { mutableStateOf(initialTarget) }
    var todayColor by remember { mutableStateOf(initial.today) }
    var yesterdayColor by remember { mutableStateOf(initial.yesterday) }
    var olderColor by remember { mutableStateOf(initial.older) }
    var backgroundColor by remember { mutableStateOf(initial.background ?: defaultBg) }
    var bgCustomized by remember { mutableStateOf(initial.background != null) }

    fun colorFor(target: ColorTarget): Color = when (target) {
        ColorTarget.TODAY -> todayColor
        ColorTarget.YESTERDAY -> yesterdayColor
        ColorTarget.OLDER -> olderColor
        ColorTarget.BACKGROUND -> backgroundColor
    }

    fun setColor(target: ColorTarget, value: Color) {
        when (target) {
            ColorTarget.TODAY -> todayColor = value
            ColorTarget.YESTERDAY -> yesterdayColor = value
            ColorTarget.OLDER -> olderColor = value
            ColorTarget.BACKGROUND -> {
                backgroundColor = value
                bgCustomized = true
            }
        }
    }

    var hue by remember { mutableStateOf(0f) }
    var saturation by remember { mutableStateOf(0.7f) }
    var brightness by remember { mutableStateOf(0.8f) }

    fun loadHsvFrom(color: Color) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2]
    }

    // Sync HSV sliders whenever user switches between Today / Yesterday / Old Chat / Background tabs
    androidx.compose.runtime.LaunchedEffect(activeTarget) {
        loadHsvFrom(colorFor(activeTarget))
    }

    fun updateFromHsv(h: Float, s: Float, v: Float) {
        hue = h.coerceIn(0f, 360f)
        saturation = s.coerceIn(0f, 1f)
        brightness = v.coerceIn(0f, 1f)
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness))
        setColor(activeTarget, Color(argb))
    }

    val currentColor = colorFor(activeTarget)
    val hexText = remember(currentColor) { String.format("#%06X", 0xFFFFFF and currentColor.toArgb()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF18181B),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Palette, null, tint = Color(0xFFFFB74D), modifier = Modifier.size(20.dp))
                Text("Chat Age Colors", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // 2x2 tabs: Today / Yesterday / Old Chat / Background
                val tabRows = listOf(
                    listOf(ColorTarget.TODAY to "Today", ColorTarget.YESTERDAY to "Yesterday"),
                    listOf(ColorTarget.OLDER to "Old Chat", ColorTarget.BACKGROUND to "Background"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tabRows.forEach { rowTabs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowTabs.forEach { (target, label) ->
                                val selected = activeTarget == target
                                val dot = colorFor(target)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) dot.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) dot.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.14f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { activeTarget = target },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Box(
                                            Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(dot)
                                                .border(0.8.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            label,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Photoshop-style 2D Saturation / Brightness (Value) Color Box
                var boxSize by remember { mutableStateOf(IntSize.Zero) }
                val pureHueColor = remember(hue) {
                    Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                        .onSizeChanged { boxSize = it }
                        .pointerInput(activeTarget, hue) {
                            detectTapGestures { offset ->
                                if (boxSize.width > 0 && boxSize.height > 0) {
                                    val s = (offset.x / boxSize.width.toFloat()).coerceIn(0f, 1f)
                                    val v = (1f - offset.y / boxSize.height.toFloat()).coerceIn(0f, 1f)
                                    updateFromHsv(hue, s, v)
                                }
                            }
                        }
                        .pointerInput(activeTarget, hue) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                if (boxSize.width > 0 && boxSize.height > 0) {
                                    val s = (change.position.x / boxSize.width.toFloat()).coerceIn(0f, 1f)
                                    val v = (1f - change.position.y / boxSize.height.toFloat()).coerceIn(0f, 1f)
                                    updateFromHsv(hue, s, v)
                                }
                            }
                        },
                ) {
                    Canvas(Modifier.matchParentSize()) {
                        // Horizontal: White -> Pure Hue (Saturation)
                        drawRect(brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor)))
                        // Vertical: Transparent -> Black (Brightness)
                        drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                        // Picker crosshair ring
                        val cx = saturation * size.width
                        val cy = (1f - brightness) * size.height
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.65f),
                            radius = 10.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.dp.toPx()),
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 8.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }

                // Rainbow Hue Slider (0..360°)
                var hueSize by remember { mutableStateOf(IntSize.Zero) }
                val rainbow = remember {
                    listOf(
                        Color.Red,
                        Color.Yellow,
                        Color.Green,
                        Color.Cyan,
                        Color.Blue,
                        Color.Magenta,
                        Color.Red,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                        .onSizeChanged { hueSize = it }
                        .pointerInput(activeTarget, saturation, brightness) {
                            detectTapGestures { offset ->
                                if (hueSize.width > 0) {
                                    val h = (offset.x / hueSize.width.toFloat()).coerceIn(0f, 1f) * 360f
                                    updateFromHsv(h, saturation, brightness)
                                }
                            }
                        }
                        .pointerInput(activeTarget, saturation, brightness) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                if (hueSize.width > 0) {
                                    val h = (change.position.x / hueSize.width.toFloat()).coerceIn(0f, 1f) * 360f
                                    updateFromHsv(h, saturation, brightness)
                                }
                            }
                        },
                ) {
                    Canvas(Modifier.matchParentSize()) {
                        drawRect(brush = Brush.horizontalGradient(rainbow))
                        val tx = (hue / 360f).coerceIn(0f, 1f) * size.width
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.55f),
                            radius = 10.dp.toPx(),
                            center = Offset(tx, size.height / 2f),
                            style = Stroke(width = 3.dp.toPx()),
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 8.dp.toPx(),
                            center = Offset(tx, size.height / 2f),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }

                // Live Preview Row (exact selected color & brightness + auto-contrast font)
                val previewBubble = remember(currentColor) { currentColor.copy(alpha = 1f) }
                val previewTextColor = remember(previewBubble) { autoContrastTextColor(previewBubble) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(currentColor)
                            .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                    )
                    Text(hexText, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = previewBubble,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    ) {
                        Text(
                            if (activeTarget == ColorTarget.BACKGROUND) "Background" else "Preview",
                            color = previewTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        val defaults = ChatAgePalette()
                        todayColor = defaults.today
                        yesterdayColor = defaults.yesterday
                        olderColor = defaults.older
                        backgroundColor = defaultBg
                        bgCustomized = false
                        loadHsvFrom(colorFor(activeTarget))
                    },
                ) {
                    Text("Reset", color = Color(0xFFFFB74D))
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.7f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ChatAgePalette(
                            today = todayColor,
                            yesterday = yesterdayColor,
                            older = olderColor,
                            background = if (bgCustomized) backgroundColor else null,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800), contentColor = Color(0xFF1F1105)),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
    )
}
