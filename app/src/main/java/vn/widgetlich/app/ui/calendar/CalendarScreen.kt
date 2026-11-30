package vn.widgetlich.app.ui.calendar

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.launch
import vn.widgetlich.app.data.UserEvent
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.ui.components.Dot
import vn.widgetlich.app.ui.theme.AppColors
import vn.widgetlich.lunar.DayInfo
import vn.widgetlich.lunar.DayRating
import vn.widgetlich.app.data.AppSettings
import vn.widgetlich.app.data.WeatherData
import vn.widgetlich.app.data.DeviceEvent
import vn.widgetlich.app.ui.tet.TetBanner
import vn.widgetlich.app.ui.tet.isTetActive

private const val BASE_YEAR = 1900
private const val MONTH_COUNT = 201 * 12 // 1900 .. 2100
private val CELL_HEIGHT = 58.dp

/** Số ô trống trước ngày [date] trong tuần (tuần bắt đầu Thứ Hai hoặc Chủ nhật). */
fun weekOffset(date: LocalDate, sundayFirst: Boolean): Int =
    if (sundayFirst) date.dayOfWeek.value % 7 else date.dayOfWeek.value - 1

/** Thứ tự chỉ số ngày trong tuần (0 = Thứ Hai ... 6 = Chủ nhật) để hiển thị. */
fun weekdayOrder(sundayFirst: Boolean): List<Int> = if (sundayFirst) listOf(6, 0, 1, 2, 3, 4, 5) else (0..6).toList()

private fun pageOf(date: LocalDate): Int = (date.year - BASE_YEAR) * 12 + date.monthValue - 1
private fun yearMonthOf(page: Int): YearMonth = YearMonth.of(BASE_YEAR + page / 12, page % 12 + 1)

@Composable
fun CalendarScreen(
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    events: List<UserEvent>,
    notes: Map<Long, String>,
    weather: WeatherData?,
    deviceEvents: Map<LocalDate, List<DeviceEvent>>,
    settings: AppSettings,
    onSaveNote: (Long, String) -> Unit,
    onAddEvent: (LocalDate) -> Unit,
) {
    val today = remember { LocalDate.now() }
    val pagerState = rememberPagerState(initialPage = pageOf(selected)) { MONTH_COUNT }
    val scope = rememberCoroutineScope()

    LaunchedEffect(selected) {
        val page = pageOf(selected)
        if (pagerState.currentPage != page) pagerState.animateScrollToPage(page)
    }

    val ym = yearMonthOf(pagerState.currentPage)
    val todayInfo = remember(today) { today.toDayInfo() }
    val tetActive = isTetActive(settings, todayInfo)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        if (tetActive) TetBanner(todayInfo, settings.animations)
        MonthHeader(
            ym = ym,
            showToday = selected != today || pagerState.currentPage != pageOf(today),
            onPrev = {
                scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
            },
            onNext = {
                scope.launch {
                    pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(MONTH_COUNT - 1))
                }
            },
            onToday = {
                onSelect(today)
                scope.launch { pagerState.animateScrollToPage(pageOf(today)) }
            },
        )
        WeekdayHeader(settings.sundayFirst)
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .height(CELL_HEIGHT * 6 + 8.dp),
        ) { page ->
            MonthGrid(
                ym = yearMonthOf(page),
                selected = selected,
                today = today,
                events = events,
                showGoodDays = settings.showGoodDays,
                sundayFirst = settings.sundayFirst,
                notes = notes,
                deviceEvents = deviceEvents,
                animate = settings.animations,
                onSelect = onSelect,
            )
        }
        val info = remember(selected) { selected.toDayInfo() }
        DayDetail(
            info = info,
            today = today,
            events = events.filter { it.matches(info) },
            birthYear = settings.birthYear,
            note = notes[selected.toEpochDay()],
            weather = weather,
            deviceEvents = deviceEvents[selected].orEmpty(),
            animate = settings.animations,
            skyHero = settings.skyHero,
            tetActive = tetActive,
            onSaveNote = { onSaveNote(selected.toEpochDay(), it) },
            onAddEvent = { onAddEvent(selected) },
            onPrevDay = { onSelect(selected.minusDays(1)) },
            onNextDay = { onSelect(selected.plusDays(1)) },
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MonthHeader(
    ym: YearMonth,
    showToday: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
) {
    val lunarText = remember(ym) {
        val first = ym.atDay(1).toDayInfo()
        val last = ym.atEndOfMonth().toDayInfo()
        val months = if (first.lunar.month == last.lunar.month && first.lunar.isLeap == last.lunar.isLeap) {
            "Tháng ${first.lunarMonthName}"
        } else {
            "Tháng ${first.lunarMonthName} – ${last.lunarMonthName}"
        }
        "$months · ${last.yearCanChi} (${last.zodiacAnimal})"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "Tháng ${ym.monthValue}, ${ym.year}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                lunarText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showToday) {
            FilledTonalButton(onClick = onToday) { Text("Hôm nay") }
        }
        IconButton(onClick = onPrev) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Tháng trước")
        }
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Tháng sau")
        }
    }
}

@Composable
private fun WeekdayHeader(sundayFirst: Boolean) {
    val holiday = AppColors.holiday()
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        weekdayOrder(sundayFirst).forEach { index ->
            val name = DayInfo.WEEKDAYS_SHORT[index]
            Text(
                name,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
                color = if (index == 6) holiday else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MonthGrid(
    ym: YearMonth,
    selected: LocalDate,
    today: LocalDate,
    events: List<UserEvent>,
    showGoodDays: Boolean,
    sundayFirst: Boolean,
    notes: Map<Long, String>,
    deviceEvents: Map<LocalDate, List<DeviceEvent>>,
    animate: Boolean,
    onSelect: (LocalDate) -> Unit,
) {
    val cells = remember(ym, sundayFirst) {
        val first = ym.atDay(1)
        val start = first.minusDays(weekOffset(first, sundayFirst).toLong())
        List(42) { i ->
            val date = start.plusDays(i.toLong())
            date to date.toDayInfo()
        }
    }
    Column(Modifier.padding(horizontal = 8.dp)) {
        for (week in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (dow in 0 until 7) {
                    val (date, info) = cells[week * 7 + dow]
                    DayCell(
                        date = date,
                        info = info,
                        inMonth = date.monthValue == ym.monthValue,
                        isToday = date == today,
                        isSelected = date == selected,
                        hasEvent = events.any { it.matches(info) },
                        isGoodDay = showGoodDays && info.rating == DayRating.GOOD,
                        hasNote = notes.containsKey(date.toEpochDay()),
                        deviceColor = deviceEvents[date]?.firstOrNull()?.color,
                        animate = animate,
                        onClick = { onSelect(date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    info: DayInfo,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    hasEvent: Boolean,
    isGoodDay: Boolean,
    hasNote: Boolean,
    deviceColor: Int?,
    animate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val holidayColor = AppColors.holiday()
    val holidays = remember(info) { info.holidays }
    val isOff = holidays.any { it.isDayOff }
    val isSunday = info.dayOfWeekIndex == 6
    val isSpecialLunar = info.lunar.day == 1 || info.lunar.day == 15
    val shape = RoundedCornerShape(16.dp)

    val background = when {
        isToday -> cs.primary
        isSelected -> cs.primaryContainer
        else -> Color.Transparent
    }
    val alpha = if (inMonth) 1f else 0.35f
    val solarColor = when {
        isToday -> cs.onPrimary
        isSelected -> cs.onPrimaryContainer
        isSunday || isOff -> holidayColor
        else -> cs.onSurface
    }.copy(alpha = alpha)
    val lunarColor = when {
        isToday -> cs.onPrimary.copy(alpha = 0.85f)
        isSpecialLunar -> holidayColor.copy(alpha = alpha)
        else -> cs.onSurfaceVariant.copy(alpha = 0.8f * alpha)
    }

    val pulse = if (isToday && animate) {
        val transition = rememberInfiniteTransition(label = "today")
        transition.animateFloat(
            0.25f,
            0.9f,
            infiniteRepeatable(tween(1_400), RepeatMode.Reverse),
            label = "pulse",
        ).value
    } else {
        0f
    }
    Box(
        modifier
            .height(CELL_HEIGHT)
            .padding(2.dp)
            .then(if (pulse > 0f) Modifier.border(2.dp, cs.primary.copy(alpha = pulse), shape) else Modifier)
            .padding(if (isToday && animate) 2.dp else 0.dp)
            .clip(shape)
            .background(background)
            .then(
                if (isToday && isSelected) Modifier.border(2.dp, cs.tertiary, shape) else Modifier,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${date.dayOfMonth}",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = solarColor,
            )
            Text(
                if (info.lunar.day == 1) info.lunarShort else "${info.lunar.day}",
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = if (isSpecialLunar) FontWeight.Bold else FontWeight.Normal,
                color = lunarColor,
            )
            Row(
                Modifier.height(7.dp).padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                val dotAlpha = if (isToday) 1f else alpha
                if (holidays.isNotEmpty()) {
                    Dot((if (isToday) cs.onPrimary else holidayColor).copy(alpha = dotAlpha))
                }
                if (hasEvent) Dot(AppColors.Gold.copy(alpha = dotAlpha))
                if (isGoodDay) Dot((if (isToday) cs.onPrimary else AppColors.lucky()).copy(alpha = dotAlpha))
                if (deviceColor != null) Dot((if (isToday) cs.onPrimary else Color(deviceColor)).copy(alpha = dotAlpha))
                if (hasNote) Dot((if (isToday) cs.onPrimary else cs.tertiary).copy(alpha = dotAlpha))
            }
        }
    }
}
