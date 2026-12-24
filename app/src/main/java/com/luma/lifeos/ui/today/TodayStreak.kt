package com.luma.lifeos.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import com.luma.lifeos.R
import com.luma.lifeos.language.localizedDate
import com.luma.lifeos.ui.common.LumaButton
import com.luma.lifeos.ui.common.LumaCard
import com.luma.lifeos.ui.common.LumaChoiceRow
import com.luma.lifeos.ui.common.LumaModalBottomSheet
import com.luma.lifeos.ui.common.LumaUi
import com.luma.lifeos.ui.common.LumaTextButton
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

internal fun activityStreak(days: Set<LocalDate>, today: LocalDate): Int {
    var day = if (today in days) today else today.minusDays(1)
    var count = 0
    while (day in days) {
        count++
        day = day.minusDays(1)
    }
    return count
}

internal data class StreakRun(val start: LocalDate, val end: LocalDate) {
    val length: Int get() = (ChronoUnit.DAYS.between(start, end) + 1).toInt()
    fun isCurrent(today: LocalDate): Boolean = end == today || end == today.minusDays(1)
}

internal fun activityStreakHistory(days: Set<LocalDate>, today: LocalDate): List<StreakRun> {
    val ordered = days.filter { !it.isAfter(today) }.sorted()
    if (ordered.isEmpty()) return emptyList()
    val runs = mutableListOf<StreakRun>()
    var start = ordered.first()
    var end = start
    for (day in ordered.drop(1)) {
        if (day == end.plusDays(1)) end = day
        else {
            runs += StreakRun(start, end)
            start = day
            end = day
        }
    }
    runs += StreakRun(start, end)
    return runs.sortedWith(compareByDescending<StreakRun> { it.length }.thenByDescending { it.end })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TodayStreak(days: Set<LocalDate>, today: LocalDate, onContinue: () -> Unit = {}) {
    var showHistory by remember { mutableStateOf(false) }
    if (showHistory) TodayStreakHistorySheet(days, today, onDismiss = { showHistory = false })
    val count = activityStreak(days, today)
    val description = pluralStringResource(R.plurals.today_streak_days, count, count)
    val configuration = LocalConfiguration.current
    val locale = configuration.locales[0] ?: Locale.getDefault()
    val firstDay = today.with(WeekFields.of(locale).dayOfWeek(), 1)
    LumaCard(modifier = Modifier.fillMaxWidth().testTag("today_streak")) {
        Column(Modifier.fillMaxWidth().padding(LumaUi.SectionPadding), verticalArrangement = Arrangement.spacedBy(LumaUi.ContentGap)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(LumaUi.ContentGap),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🔥  $description", style = MaterialTheme.typography.titleSmall)
                if (today !in days) {
                    LumaButton(onClick = onContinue, modifier = Modifier.testTag("today_streak_continue")) {
                        Text(stringResource(if (count == 0) R.string.today_streak_start else R.string.today_streak_continue))
                    }
                }
            }
            Text(
                text = stringResource(if (today in days) R.string.today_streak_done_today else R.string.today_streak_not_done_today),
                modifier = Modifier.testTag("today_streak_status"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            LumaTextButton(onClick = { showHistory = true }, modifier = Modifier.testTag("today_streak_history_open")) {
                Text(stringResource(R.string.today_streak_history_open))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(7) { index ->
                    val date = firstDay.plusDays(index.toLong())
                    val active = date in days && !date.isAfter(today)
                    val dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                    val state = stringResource(if (active) R.string.today_streak_active else R.string.today_streak_inactive)
                    Column(
                        modifier = Modifier.weight(1f).semantics { contentDescription = "$dayLabel, $state" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(LumaUi.RelatedGap),
                    ) {
                        Box(
                            Modifier.size(LumaUi.IconSize).background(
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                CircleShape,
                            ).clearAndSetSemantics { },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) Text("✓", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(dayLabel, modifier = Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TodayStreakHistorySheet(days: Set<LocalDate>, today: LocalDate, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val runs = remember(days, today) { activityStreakHistory(days, today) }
    LumaModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().testTag("today_streak_history_sheet"),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = LumaUi.PageGutter, vertical = LumaUi.SectionGap,
            ),
            verticalArrangement = Arrangement.spacedBy(LumaUi.SectionGap),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.today_streak_history_title), modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineSmall)
                    IconButton(onClick = onDismiss, modifier = Modifier.heightIn(min = LumaUi.MinTouchTargetHeight)
                        .testTag("today_streak_history_close")) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.close))
                    }
                }
            }
            if (runs.isEmpty()) item {
                Text(stringResource(R.string.today_streak_history_empty), modifier = Modifier.testTag("today_streak_history_empty"),
                    style = MaterialTheme.typography.bodyMedium)
            }
            items(runs, key = { it.start.toString() }) { run ->
                Column(Modifier.fillMaxWidth().testTag("today_streak_history_run"),
                    verticalArrangement = Arrangement.spacedBy(LumaUi.RelatedGap)) {
                    Text(pluralStringResource(R.plurals.today_streak_days, run.length, run.length),
                        style = MaterialTheme.typography.titleSmall)
                    Text(if (run.start == run.end) localizedDate(run.start, FormatStyle.MEDIUM) else
                        stringResource(R.string.today_streak_history_dates, localizedDate(run.start, FormatStyle.MEDIUM), localizedDate(run.end, FormatStyle.MEDIUM)),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (run.isCurrent(today)) Text(stringResource(R.string.today_streak_history_current),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TodayStreakActivitiesSheet(
    isStarting: Boolean,
    onDismiss: () -> Unit,
    onMood: () -> Unit,
    onMemory: () -> Unit,
    onTasks: (() -> Unit)?,
    onHabits: (() -> Unit)?,
    onFocus: (() -> Unit)?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    LumaModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = LumaUi.PageGutter, vertical = LumaUi.SectionGap)
                .testTag("today_streak_sheet"),
            verticalArrangement = Arrangement.spacedBy(LumaUi.ContentGap),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (isStarting) R.string.today_streak_start else R.string.today_streak_continue), modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss, modifier = Modifier.heightIn(min = LumaUi.MinTouchTargetHeight)
                    .testTag("today_streak_close")) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.close))
                }
            }
            Text(stringResource(if (isStarting) R.string.today_streak_sheet_intro_start else R.string.today_streak_sheet_intro),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LumaChoiceRow(title = stringResource(R.string.today_capture_mood), icon = R.drawable.ic_review_mood,
                onClick = onMood, modifier = Modifier.testTag("today_streak_mood"))
            LumaChoiceRow(title = stringResource(R.string.today_capture_memory), icon = R.drawable.ic_bookmark_outline,
                onClick = onMemory, modifier = Modifier.testTag("today_streak_memory"))
            onTasks?.let { action ->
                LumaChoiceRow(title = stringResource(R.string.today_streak_tasks), icon = R.drawable.ic_nav_tasks,
                    onClick = action, modifier = Modifier.testTag("today_streak_tasks"))
            }
            onHabits?.let { action ->
                LumaChoiceRow(title = stringResource(R.string.today_streak_habits), icon = R.drawable.ic_nav_habits,
                    onClick = action, modifier = Modifier.testTag("today_streak_habits"))
            }
            onFocus?.let { action ->
                LumaChoiceRow(title = stringResource(R.string.today_streak_focus), icon = R.drawable.ic_settings_focus,
                    onClick = action, modifier = Modifier.testTag("today_streak_focus"))
            }
        }
    }
}
