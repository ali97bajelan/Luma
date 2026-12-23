package com.luma.lifeos.ui.today

import com.luma.lifeos.ui.common.LumaUi
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.luma.lifeos.ui.common.LumaTextButton
import com.luma.lifeos.ui.common.LumaButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.luma.lifeos.R
import com.luma.lifeos.ui.common.AppSectionHeading
import com.luma.lifeos.ui.common.LumaSectionHeader
import com.luma.lifeos.ui.common.LumaReadingPane
import com.luma.lifeos.ui.common.AccessibleFeedback
import com.luma.lifeos.domain.model.EventId
import com.luma.lifeos.domain.model.EventType
import com.luma.lifeos.domain.model.LifeEventRecord
import com.luma.lifeos.ui.timeline.DayNavigation
import com.luma.lifeos.ui.timeline.EventCard
import com.luma.lifeos.ui.common.entryLogCounts
import com.luma.lifeos.ui.common.DetailsDisclosure
import com.luma.lifeos.ui.common.CaptureDateChoice
import com.luma.lifeos.ui.summary.DailySummaryState
import com.luma.lifeos.ui.summary.DailySummaryCard
import java.time.LocalDate
import java.time.ZoneId
import com.luma.lifeos.ui.habits.HabitsUiState
import com.luma.lifeos.ui.habits.TodayHabitsCard
import com.luma.lifeos.ui.integrations.IntegrationAvailabilityState
import com.luma.lifeos.domain.focus.FocusState
import com.luma.lifeos.ui.focus.todayFocusActionLabel
import com.luma.lifeos.ui.focus.FocusDayReport
import com.luma.lifeos.ui.focus.FocusReportState
import com.luma.lifeos.ui.focus.TodayFocusCard
import com.luma.lifeos.domain.todo.TodoTask
import com.luma.lifeos.ui.todo.TodayTasksActionState
import com.luma.lifeos.ui.todo.TodayTasksCard
import com.luma.lifeos.ui.todo.TodayTasksState
import java.util.UUID
import com.luma.lifeos.ui.tour.TourAnchorModifier

@Composable
fun TodayScreen(
    date: LocalDate,
    zone: ZoneId,
    state: TodayUiState,
    onSelectDate: (LocalDate) -> Unit,
    onToday: () -> Unit,
    onRetry: () -> Unit,
    onMoodClick: (EventId) -> Unit = {},
    onJournalClick: (EventId) -> Unit = {},
    onMemoryClick: (EventId) -> Unit = {},
    @StringRes heading: Int = R.string.today,
    screenTag: String = "screen_today",
    onEventClick: (EventId) -> Unit = {},
    summaryState: DailySummaryState? = null,
    onSummaryRetry: () -> Unit = {},
    integrationAvailability: IntegrationAvailabilityState = IntegrationAvailabilityState(),
    onIntegrations: () -> Unit = {},
    habitsState: HabitsUiState? = null,
    habitLogCount: Int? = null,
    onHabits: () -> Unit = {},
    onCreateHabit: () -> Unit = {},
    onHabit: (UUID, LocalDate) -> Unit = { _, _ -> },
    onHabitLog: (UUID) -> Unit = {},
    onHabitRetryLog: (UUID) -> Unit = {},
    onHabitRetry: () -> Unit = {},
    onHabitUndo: (UUID) -> Unit = {},
    onCapture: (EventType, LocalDate?) -> Unit = { _, _ -> },
    todayTasks: TodayTasksState? = null,
    todayTaskActions: TodayTasksActionState = TodayTasksActionState(),
    onTask: (UUID) -> Unit = {},
    onSetTaskCompleted: (TodoTask, Boolean) -> Unit = { _, _ -> },
    onAllTasks: () -> Unit = {},
    onLoadMoreTasks: () -> Unit = {},
    onAddTask: () -> Unit = {},
    onRetryTasks: () -> Unit = {},
    onRetryTask: (UUID) -> Unit = {},
    onDismissTaskError: (UUID) -> Unit = {},
    onHabitOpenDate: (LocalDate) -> Unit = {},
    deviceDate: LocalDate,
    onFocus: (() -> Unit)? = null,
    focusPaused: Boolean = false,
    focusReport: FocusReportState<FocusDayReport>? = null,
    focusInProgressMillis: Long? = null,
    focusInProgressState: FocusState? = null,
    onFocusReportRetry: () -> Unit = {},
    onFocusHistory: (LocalDate, LocalDate, ZoneId) -> Unit = { _, _, _ -> },
    onRequestProtectedFocusUnlock: () -> Unit = {},
    onSearch: (() -> Unit)? = null,
    focusInProgressMillisFlow: kotlinx.coroutines.flow.StateFlow<Long>? = null,
    tourAnchorModifier: TourAnchorModifier = { Modifier },
    streakDays: Set<LocalDate>? = null,
) {
    var showStreakActivities by rememberSaveable(deviceDate) { mutableStateOf(false) }
    var choosingDateFor by rememberSaveable(date) { mutableStateOf<EventType?>(null) }
    var choosingCaptureDate by rememberSaveable(date) { mutableStateOf<String?>(null) }
    fun requestCapture(type: EventType, captureDate: LocalDate) {
        if (captureDate == LocalDate.now(zone)) onCapture(type, null)
        else {
            choosingDateFor = type
            choosingCaptureDate = captureDate.toString()
        }
    }
    val focusAction = onFocus

    if (showStreakActivities && date == deviceDate && streakDays != null && deviceDate !in streakDays) {
        TodayStreakActivitiesSheet(
            isStarting = activityStreak(streakDays, deviceDate) == 0,
            onDismiss = { showStreakActivities = false },
            onMood = { showStreakActivities = false; onCapture(EventType.MOOD, null) },
            onMemory = { showStreakActivities = false; onCapture(EventType.MEMORY, null) },
            onTasks = if (todayTasks != null) ({ showStreakActivities = false; onAllTasks() }) else null,
            onHabits = if (habitsState != null) ({ showStreakActivities = false; onHabits() }) else null,
            onFocus = focusAction?.let { action -> { showStreakActivities = false; action() } },
        )
    }

    LumaReadingPane(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(screenTag),
            contentPadding = PaddingValues(start = LumaUi.PageGutter, end = LumaUi.PageGutter, top = LumaUi.SectionGap, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(LumaUi.SectionGap),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(LumaUi.RelatedGap)) {
                    LumaSectionHeader(
                        title = stringResource(heading),
                        actionLabel = onSearch?.let { stringResource(R.string.search_entries_title) },
                        onAction = onSearch,
                        actionModifier = Modifier.testTag("today_search"),
                        style = MaterialTheme.typography.headlineMedium,
                        actionStackBreakpoint = 340.dp,
                    )
                    DayNavigation(date, onSelectDate, onToday)
                    if (date != deviceDate) TodayDateNotice(selectedDate = date, currentDate = deviceDate)
                }
            }
            item(key = "capture") {
                TodayCaptureActions(
                    onDateCapture = { requestCapture(it, date) },
                    tourAnchorModifier = tourAnchorModifier,
                )
            }
            if (date == deviceDate && streakDays != null) {
                item(key = "streak") { TodayStreak(streakDays, deviceDate, onContinue = { showStreakActivities = true }) }
            }
            if (date == deviceDate) {
                if (todayTasks != null || habitsState != null || focusAction != null || focusReport != null) {
                    item(key = "today_actions_heading") {
                        AppSectionHeading(
                            stringResource(R.string.today_actions),
                            modifier = Modifier.testTag("today_actions_heading"),
                        )
                    }
                }
                todayTasks?.let { taskState -> item(key = "today_tasks") {
                    TodayTasksCard(
                        state = taskState,
                        actions = todayTaskActions,
                        today = date,
                        onTask = onTask,
                        onSetCompleted = onSetTaskCompleted,
                        onAllTasks = onAllTasks,
                        onLoadMoreTasks = onLoadMoreTasks,
                        onAddTask = onAddTask,
                        onRetry = onRetryTasks,
                        onRetryTask = onRetryTask,
                        onDismissTaskError = onDismissTaskError,
                    )
                } }
            }
            habitsState?.let { item(key = "habits") {
                TodayHabitsCard(it, date, onHabits, onCreateHabit, onHabit, onHabitLog, onHabitRetryLog, onHabitUndo, onHabitRetry,
                    onOpenDate = onHabitOpenDate)
            } }
            if (focusReport != null) item(key = "focus_report") {
                TodayFocusCard(
                    report = focusReport,
                    inProgressMillis = focusInProgressMillis,
                    inProgressState = focusInProgressState,
                    inProgressMillisFlow = focusInProgressMillisFlow,
                    onRetry = onFocusReportRetry,
                    onHistory = { onFocusHistory(date, date, zone) },
                    onFocus = focusAction,
                    onRequestUnlock = onRequestProtectedFocusUnlock,
                )
            }
            if (focusAction != null && focusReport == null) item(key = "focus") {
                if (focusPaused) Text(stringResource(R.string.today_focus_paused))
                LumaButton(
                    onClick = focusAction,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("today_focus"),
                ) { Text(stringResource(todayFocusActionLabel(focusInProgressState))) }
            }
            item(key = "recent_entries") {
                Column(verticalArrangement = Arrangement.spacedBy(LumaUi.RelatedGap)) {
                    AppSectionHeading(stringResource(R.string.today_recent_entries), style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.testTag("today_recent_entries"))
                    if (state is TodayUiState.Data || state == TodayUiState.Empty) {
                        Text(entryLogCounts((state as? TodayUiState.Data)?.events?.size ?: 0, habitLogCount),
                            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("today_summary"))
                    }
                }
            }
            when (state) {
                TodayUiState.Loading -> item(key = "loading") {
                    Column(Modifier.testTag("today_loading"), verticalArrangement = Arrangement.spacedBy(LumaUi.ContentGap)) {
                        CircularProgressIndicator()
                        Text(stringResource(R.string.today_loading))
                    }
                }
                TodayUiState.Empty -> item(key = "empty") {
                    Text(stringResource(R.string.today_no_entries), style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.testTag("today_empty"))
                }
                TodayUiState.Error -> item(key = "error") {
                    Column(Modifier.testTag("today_error"), verticalArrangement = Arrangement.spacedBy(LumaUi.ContentGap)) {
                        AccessibleFeedback(stringResource(R.string.today_error), Modifier.testTag("today_error_message"))
                        LumaTextButton(onClick = onRetry, modifier = Modifier.testTag("today_retry")) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                }
                is TodayUiState.Data -> {
                    items(state.events, key = { it.id.toString() }) { event ->
                        val record = state.records[event.id] ?: LifeEventRecord(event, state.moods[event.id],
                            state.journals[event.id], state.memories[event.id], state.people[event.id].orEmpty(), state.places[event.id])
                        val openActionLabel = when {
                            record.canEditContent && event.type == EventType.MOOD -> R.string.mood_edit_action
                            record.canEditContent && event.type == EventType.MEMORY -> R.string.memory_edit
                            else -> R.string.event_open
                        }
                        EventCard(record, zone, onOpen = {
                            when {
                                record.canEditContent && event.type == EventType.MOOD -> onMoodClick(event.id)
                                record.canEditContent && event.type == EventType.MEMORY -> onMemoryClick(event.id)
                                else -> onEventClick(event.id)
                            }
                        }, openActionLabel = openActionLabel, onMemory = { onMemoryClick(event.id) })
                    }
                }
            }
            summaryState?.let { summary -> item(key = "daily_summary") {
                DetailsDisclosure(R.string.summary_heading, "today_daily_summary") {
                    DailySummaryCard(summary, onSummaryRetry, habitLogCount, integrationAvailability, onIntegrations,
                        onCheckIn = { requestCapture(EventType.MOOD, it) })
                }
            } }
        }
    }
    val selectedCaptureType = choosingDateFor
    val selectedCaptureDate = choosingCaptureDate?.let { LocalDate.parse(it) }
    if (selectedCaptureType != null && selectedCaptureDate != null) {
        fun dismissCaptureDateChoice() {
            choosingDateFor = null
            choosingCaptureDate = null
        }
        CaptureDateChoice(
            date = selectedCaptureDate,
            onSelectedDate = {
                dismissCaptureDateChoice()
                onCapture(selectedCaptureType, selectedCaptureDate)
            },
            onNow = {
                dismissCaptureDateChoice()
                onCapture(selectedCaptureType, null)
            },
            onDismiss = ::dismissCaptureDateChoice,
        )
    }
}
