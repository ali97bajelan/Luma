package com.luma.lifeos.ui

import com.luma.lifeos.ui.common.LumaAlertDialog
import com.luma.lifeos.ui.common.LumaUi

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import com.luma.lifeos.domain.review.*
import com.luma.lifeos.ui.review.*
import com.luma.lifeos.ui.timeline.TimelineRoute
import com.luma.lifeos.ui.timeline.EventDetailRoute
import com.luma.lifeos.domain.repository.TimelineRepository
import com.luma.lifeos.domain.model.LifeEventRecord
import com.luma.lifeos.domain.usage.UsageIntegration
import com.luma.lifeos.ui.settings.SettingsRoute
import com.luma.lifeos.ui.settings.SettingsSectionPage
import com.luma.lifeos.ui.settings.IntegrationsSettingsRoute
import com.luma.lifeos.ui.usage.UsageForegroundRefresh
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import com.luma.lifeos.domain.repository.PhotoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.widthIn
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.luma.lifeos.domain.repository.PersonRepository
import com.luma.lifeos.ui.people.PeopleRoute
import com.luma.lifeos.ui.people.PersonDetailRoute
import com.luma.lifeos.ui.people.PersonEditorRoute
import com.luma.lifeos.domain.model.EventType
import java.util.UUID
import com.luma.lifeos.domain.repository.PlaceRepository
import com.luma.lifeos.ui.places.PlacesRoute
import com.luma.lifeos.ui.places.PlaceDetailRoute
import com.luma.lifeos.ui.places.PlaceEditorRoute
import com.luma.lifeos.R
import com.luma.lifeos.domain.repository.LifeEventRepository
import com.luma.lifeos.domain.repository.MemoryRepository
import com.luma.lifeos.ui.memory.MemoryEditorRoute
import com.luma.lifeos.ui.memory.MemoryReviewRoute
import com.luma.lifeos.ui.memory.MemoryLibraryRoute
import com.luma.lifeos.domain.repository.JournalRepository
import com.luma.lifeos.domain.repository.MoodRepository
import com.luma.lifeos.domain.habit.HabitRepository
import com.luma.lifeos.domain.calendar.CalendarRepository
import com.luma.lifeos.domain.todo.TodoRepository
import com.luma.lifeos.domain.widget.WidgetStore
import com.luma.lifeos.ui.habits.HabitsRoute
import com.luma.lifeos.ui.calendar.CalendarRoute
import com.luma.lifeos.ui.habits.HabitEditorRoute
import com.luma.lifeos.ui.habits.HabitDetailRoute
import com.luma.lifeos.ui.navigation.AppRoutes
import com.luma.lifeos.ui.navigation.PrimaryDestination
import com.luma.lifeos.tour.AppTourAutomaticEntry
import com.luma.lifeos.tour.AppTourCapabilities
import com.luma.lifeos.tour.APP_TOUR_SESSION_KEY
import com.luma.lifeos.tour.AppTourOverlayContent
import com.luma.lifeos.tour.AppTourSession
import com.luma.lifeos.tour.AppTourEntryOrigin
import com.luma.lifeos.tour.AppTourRouteActions
import com.luma.lifeos.tour.AppTourStepId
import com.luma.lifeos.ui.tour.AppTourAnchor
import com.luma.lifeos.ui.tour.TourAnchorMeasurement
import com.luma.lifeos.ui.tour.TourAnchorModifier
import com.luma.lifeos.ui.tour.reportTourAnchor
import com.luma.lifeos.ui.navigation.PrimaryNavigationBar
import com.luma.lifeos.ui.navigation.CatalogEditorResult
import com.luma.lifeos.ui.navigation.CatalogEntity
import com.luma.lifeos.ui.navigation.beginCatalogRequest
import com.luma.lifeos.ui.navigation.cancelCatalogRequest
import com.luma.lifeos.ui.navigation.pendingCatalogRequest
import com.luma.lifeos.ui.navigation.recordCatalogEditorResult
import com.luma.lifeos.ui.navigation.EntryEditorResult
import com.luma.lifeos.ui.navigation.consumeEntryEditorResult
import com.luma.lifeos.ui.navigation.entryEditorResultIdFlow
import com.luma.lifeos.ui.navigation.recordEntryEditorResult
import com.luma.lifeos.ui.more.MoreRoute
import com.luma.lifeos.ui.common.acknowledgeSavedEntry
import com.luma.lifeos.ui.todo.TODO_ACTION_RESULT_KEY
import com.luma.lifeos.ui.todo.TodoActionFeedbackHost
import com.luma.lifeos.ui.todo.TodoEditorRoute
import com.luma.lifeos.ui.todo.TodoListRoute
import com.luma.lifeos.ui.todo.encodeActionResult
import com.luma.lifeos.ui.backup.BACKUP_DEPARTURE_FEEDBACK_KEY
import com.luma.lifeos.ui.backup.BackupDepartureFeedbackHost
import com.luma.lifeos.ui.backup.BackupDepartureSession
import com.luma.lifeos.ui.backup.BackupSettingsCard
import com.luma.lifeos.domain.model.EventId
import com.luma.lifeos.ui.mood.MoodEditorRoute
import com.luma.lifeos.ui.mood.FileMoodDraftStore
import com.luma.lifeos.ui.mood.MoodDraftStore
import com.luma.lifeos.widget.CaptureKind
import com.luma.lifeos.widget.WidgetDestination
import com.luma.lifeos.widget.WidgetLaunchRequest
import com.luma.lifeos.widget.WidgetActionRequest
import com.luma.lifeos.widget.WidgetRefreshCoordinator
import com.luma.lifeos.widget.enqueueWidgetAction
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.luma.lifeos.ui.today.TodayRoute
import com.luma.lifeos.ui.today.rememberCurrentDay
import com.luma.lifeos.calendar.rememberWeekStartPreferences
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.luma.lifeos.ui.integrations.IntegrationAvailabilityRefresh
import com.luma.lifeos.ui.integrations.IntegrationAvailabilityViewModel
import com.luma.lifeos.domain.habit.HabitReminderRepository
import com.luma.lifeos.reminders.ReminderOpenRequest
import com.luma.lifeos.reminders.ReminderActionRequest
import com.luma.lifeos.reminders.KIND_TASK
import com.luma.lifeos.reminders.FocusInvitationOpenRequest
import com.luma.lifeos.domain.focus.FocusInvitationRepository
import com.luma.lifeos.reminders.ReminderPreferences
import com.luma.lifeos.reminders.enqueueReminderAction
import com.luma.lifeos.reminders.enqueueReminderReconciliation
import com.luma.lifeos.ui.settings.ReminderSettingsRoute
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import com.luma.lifeos.focus.AllowedFocusApps
import com.luma.lifeos.focus.FocusNavigationGuard
import com.luma.lifeos.focus.FocusPendingDestination
import com.luma.lifeos.focus.FocusPreferences
import com.luma.lifeos.focus.FocusRuntime
import com.luma.lifeos.domain.focus.FocusRepository
import com.luma.lifeos.domain.time.TimeRange
import com.luma.lifeos.focus.FocusRuntimeState
import com.luma.lifeos.focus.FocusScreenState
import com.luma.lifeos.focus.FocusViewModel
import com.luma.lifeos.ui.focus.FocusRoute
import com.luma.lifeos.ui.focus.FocusTaskPickerRoute
import com.luma.lifeos.ui.focus.FocusHistoryRoute
import com.luma.lifeos.ui.focus.FocusPrivateSurface
import com.luma.lifeos.ui.focus.visibleFocusPrivateSurfaces
import com.luma.lifeos.domain.lock.AccessDecision
import com.luma.lifeos.domain.lock.LockBrowseContext
import com.luma.lifeos.domain.lock.LockContentClassification
import com.luma.lifeos.domain.lock.LockOperation
import com.luma.lifeos.domain.lock.LockRequest
import com.luma.lifeos.domain.lock.LockSection
import com.luma.lifeos.domain.lock.LockCoverage
import com.luma.lifeos.domain.lock.LockLoadStatus
import com.luma.lifeos.lock.AppLockCoordinator
import com.luma.lifeos.lock.RestrictedCaptureService
import com.luma.lifeos.lock.CaptureKind as RestrictedCaptureKind
import com.luma.lifeos.lock.LockCredentialService
import com.luma.lifeos.lock.LockSensitiveOperationGuard
import com.luma.lifeos.lock.LockWindowPrivacy
import com.luma.lifeos.lock.ProtectedActionDispatcher
import com.luma.lifeos.lock.ProtectedActionConfirmation
import com.luma.lifeos.lock.ProtectedPreviewPolicy
import com.luma.lifeos.lock.OperationProof
import com.luma.lifeos.lock.EventEditorKind
import com.luma.lifeos.lock.LockPendingDestination
import com.luma.lifeos.ui.privacy.AppLockGate
import com.luma.lifeos.ui.privacy.AppLockInitializationSurface
import com.luma.lifeos.ui.privacy.RestrictedCaptureRoute
import com.luma.lifeos.ui.privacy.AppLockSettingsRoute
import com.luma.lifeos.ui.privacy.AppLockRecoveryRoute
import com.luma.lifeos.ui.privacy.AppLockUnlockDialog

private const val HABITS_SELECTED_DATE_KEY = "habits_selected_date"
private const val TODO_EDITOR_REQUEST_DELETE_KEY = "todo_editor_request_delete"
private const val MEMORY_LIBRARY_CAPTURE_ORIGIN_KEY = "memory_library_capture_origin"
private const val MEMORY_LIBRARY_RESTRICTED_CAPTURE_SAVED_ID_KEY = "memory_library_restricted_capture_saved_id"
private const val RESTRICTED_CAPTURE_INITIAL_KIND_KEY = "restricted_capture_initial_kind"
private const val RESTRICTED_CAPTURE_INITIAL_TIME_KEY = "restricted_capture_initial_time"
private const val RESTRICTED_CAPTURE_INITIAL_REQUEST_CONSUMED_KEY = "restricted_capture_initial_request_consumed"

private enum class AppTourLaunchReadiness {
    Waiting,
    Ready,
    Abandoned,
}

private const val APP_TOUR_GATE_TIMEOUT_MILLIS = 250L

private data class PendingWidgetActionConfirmation(
    val request: WidgetActionRequest,
    val ticket: ProtectedActionConfirmation,
)

private data class PendingReminderActionConfirmation(
    val request: ReminderActionRequest,
    val ticket: ProtectedActionConfirmation,
)

private fun NavBackStackEntry.matchesEntryDetailFor(id: EventId): Boolean {
    val isDetailRoute = destination.route == "event_detail/{eventId}" || destination.route == "journal_detail/{eventId}"
    return isDetailRoute && arguments?.getString("eventId") == id.toString()
}

@Composable
fun LifeOsApp(
    repository: LifeEventRepository,
    moods: MoodRepository,
    journals: JournalRepository,
    memories: MemoryRepository,
    people: PersonRepository,
    places: PlaceRepository,
    photos: PhotoRepository,
    timeline: TimelineRepository,
    usage: UsageIntegration? = null,
    summaries: com.luma.lifeos.domain.repository.DailySummaryRepository? = null,
    health: com.luma.lifeos.domain.health.HealthIntegration? = null,
    search: com.luma.lifeos.domain.repository.SearchRepository? = null,
    reviews: com.luma.lifeos.domain.repository.WeeklyReviewRepository? = null,
    backup: com.luma.lifeos.domain.backup.BackupService? = null,
    reset: com.luma.lifeos.ui.privacy.AppDataReset? = null,
    habits: HabitRepository,
    todos: TodoRepository? = null,
    widgetLaunch: WidgetLaunchRequest? = null,
    onWidgetLaunchConsumed: (UUID) -> Unit = {},
    widgetAction: WidgetActionRequest? = null,
    onWidgetActionConsumed: () -> Unit = {},
    widgetStore: WidgetStore? = null,
    moodDraftStore: MoodDraftStore? = null,
    calendar: CalendarRepository? = null,
    habitReminders: HabitReminderRepository? = null,
    reminderPreferences: ReminderPreferences? = null,
    reminderLaunch: ReminderOpenRequest? = null,
    onReminderLaunchConsumed: () -> Unit = {},
    reminderAction: ReminderActionRequest? = null,
    onReminderActionConsumed: () -> Unit = {},
    focusInvitationRepository: FocusInvitationRepository? = null,
    focusInvitationLaunch: FocusInvitationOpenRequest? = null,
    onFocusInvitationLaunchConsumed: () -> Unit = {},
    focusRuntime: FocusRuntime? = null,
    focusPreferences: FocusPreferences? = null,
    allowedFocusApps: AllowedFocusApps? = null,
    focusRepository: FocusRepository? = null,
    focusProductRepository: com.luma.lifeos.domain.focus.FocusProductRepository? = null,
    appLockCoordinator: AppLockCoordinator? = null,
    protectedContentGateway: com.luma.lifeos.lock.ProtectedContentGateway? = null,
    restrictedCaptureService: RestrictedCaptureService? = null,
    lockCredentialService: LockCredentialService? = null,
    onForgottenLockResetConfirmed: (() -> Unit)? = null,
    onLockUnlockRequested: () -> Unit = {},
    lockSensitiveOperationGuard: LockSensitiveOperationGuard? = null,
    photoDraftAccessRegistry: com.luma.lifeos.lock.PhotoDraftAccessRegistry? = null,
    automaticTourEntry: AppTourAutomaticEntry? = null,
    onAutomaticTourEntryConsumed: (Long) -> Unit = {},
    onPrepareAutomaticTourEntry: suspend (Long, AppTourStepId) -> AppTourStepId? = { _, _ -> null },
    onAdvanceAutomaticTour: suspend (Boolean) -> AppTourStepId? = { null },
    onSkipAutomaticTour: suspend () -> Boolean = { false },
    onCompleteAutomaticTour: suspend () -> Boolean = { false },
    appTourOverlayContent: AppTourOverlayContent? = null,
) {
    if (usage != null) UsageForegroundRefresh(usage)
    if (health != null) com.luma.lifeos.ui.health.HealthForegroundRefresh(health)
    val integrationFactory = androidx.compose.runtime.remember(usage, health) {
        viewModelFactory { initializer { IntegrationAvailabilityViewModel(usage, health) } }
    }
    val integrationViewModel: IntegrationAvailabilityViewModel = viewModel(factory = integrationFactory)
    val integrationAvailability by integrationViewModel.state.collectAsStateWithLifecycle()
    IntegrationAvailabilityRefresh(integrationViewModel)
    val photoScope = rememberCoroutineScope()
    fun cleanPhotos() { photoScope.launch {
        try { photos.cleanup() } catch (failure: Exception) { if (failure is CancellationException) throw failure }
    } }
    LaunchedEffect(photos) {
        try { photos.cleanup() } catch (failure: Exception) { if (failure is CancellationException) throw failure }
    }
    val localContext = LocalContext.current
    val applicationContext = localContext.applicationContext
    val weekStartPreferences = rememberWeekStartPreferences()
    val firstDayOfWeek by weekStartPreferences.selection.collectAsStateWithLifecycle()
    com.luma.lifeos.calendar.CalendarPolicyWidgetRefreshObserver()
    val hostActivity = remember(localContext) { localContext.findActivity() }
    val resolvedMoodDraftStore = remember(applicationContext, moodDraftStore) {
        moodDraftStore ?: FileMoodDraftStore(applicationContext)
    }
    val navController = rememberNavController()
    val todayTabFocusRequester = remember { FocusRequester() }
    val settingsAppTourFocusRequester = remember { FocusRequester() }
    val tourRootCoordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val tourAnchorMeasurements = remember { mutableStateMapOf<AppTourAnchor, TourAnchorMeasurement>() }
    val tourTransitionScope = rememberCoroutineScope()
    val focusViewModel = if (focusRuntime == null) null else {
        val focusFactory = remember(focusRuntime, focusRepository, todos, focusProductRepository) {
            viewModelFactory {
                initializer {
                    FocusViewModel(
                        focusRuntime,
                        focusRepository,
                        createSavedStateHandle(),
                        todos,
                        focusProductRepository,
                    )
                }
            }
        }
        viewModel<FocusViewModel>(factory = focusFactory)
    }
    val focusStateHolder = focusViewModel?.shellState?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(FocusScreenState(FocusRuntimeState(initialized = true, loading = false))) }
    val focusState by focusStateHolder
    var focusNavigationGuard by rememberSaveable { mutableStateOf(FocusNavigationGuard()) }
    fun isFocusGuarded(): Boolean = focusNavigationGuard.isGuarded(focusState.runtime)
    val backStackEntry by navController.currentBackStackEntryAsState()
    val tourSessionFlow = remember(backStackEntry) {
        backStackEntry?.savedStateHandle?.getStateFlow<String?>(APP_TOUR_SESSION_KEY, null)
    }
    val activeTourSession = AppTourSession.decode(tourSessionFlow?.collectAsStateWithLifecycle()?.value)
    val tourTransitionBusy = remember(backStackEntry) { mutableStateOf(false) }
    var pendingTourFocusRestore by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val entrySavedMessage = stringResource(R.string.entry_saved_feedback)
    val memorySavedMessage = stringResource(R.string.memory_library_saved)
    val memorySavedViewLabel = stringResource(R.string.memory_library_view)
    val primaryScreen = PrimaryDestination.entries.any { it.route == backStackEntry?.destination?.route }

    fun cancelActiveTourForInterruption() {
        val owner = navController.currentBackStackEntry ?: return
        val session = AppTourSession.decode(owner.savedStateHandle.get<String>(APP_TOUR_SESSION_KEY)) ?: return
        pendingTourFocusRestore = null
        owner.savedStateHandle[APP_TOUR_SESSION_KEY] = null
        tourTransitionBusy.value = false
        if (session.origin == AppTourEntryOrigin.SETTINGS &&
            owner.destination.route == AppRoutes.TODAY &&
            navController.currentBackStackEntry?.id == owner.id
        ) {
            if (!navController.popBackStack()) {
                navController.navigate(AppRoutes.SETTINGS) { launchSingleTop = true }
            }
        }
    }

    fun editEvent(record: LifeEventRecord) {
        if (!record.canEditContent) return
        navController.navigate(when (record.event.type) {
            EventType.MOOD -> "mood?eventId=${record.event.id}"
            else -> "memory?eventId=${record.event.id}"
        })
    }
    fun openEvent(record: LifeEventRecord) {
        navController.navigate("event_detail/${record.event.id}")
    }
    val currentDay by rememberCurrentDay()
    // Null follows the current day; a chosen date survives tab switches and recreation.
    var selectedDate by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(backStackEntry, entrySavedMessage) {
        val editorEntry = backStackEntry ?: return@LaunchedEffect
        editorEntry.savedStateHandle.entryEditorResultIdFlow().collect { resultId ->
            if (resultId == null) return@collect
            val result = editorEntry.savedStateHandle.consumeEntryEditorResult() ?: return@collect
            val fromMemoryLibraryCapture =
                editorEntry.savedStateHandle.remove<Boolean>(MEMORY_LIBRARY_CAPTURE_ORIGIN_KEY) == true
            val caller = navController.previousBackStackEntry
            val removeMatchingDetail = result is EntryEditorResult.Deleted && caller?.matchesEntryDetailFor(result.id) == true
            val removedDetail = removeMatchingDetail && caller != null &&
                navController.popBackStack(caller.destination.id, inclusive = true)
            if (!removedDetail) navController.popBackStack()
            if (result is EntryEditorResult.Saved) {
                photoScope.launch {
                    if (fromMemoryLibraryCapture) {
                        val outcome = snackbarHostState.showSnackbar(
                            message = memorySavedMessage,
                            actionLabel = memorySavedViewLabel,
                            duration = androidx.compose.material3.SnackbarDuration.Long,
                        )
                        if (outcome == SnackbarResult.ActionPerformed) {
                            val request = LockRequest(LockOperation.READ, setOf(LockSection.MEMORIES))
                            if (appLockCoordinator == null ||
                                appLockCoordinator.snapshot.value.decide(request) == AccessDecision.Allow
                            ) {
                                val savedRecord = try {
                                    timeline.get(result.id)
                                } catch (failure: Exception) {
                                    if (failure is CancellationException) throw failure
                                    null
                                }
                                if (savedRecord != null) {
                                    openEvent(savedRecord)
                                } else if (appLockCoordinator == null ||
                                    appLockCoordinator.snapshot.value.decide(request) == AccessDecision.Allow
                                ) {
                                    navController.navigate("event_detail/${result.id}")
                                }
                            }
                        }
                    } else {
                        acknowledgeSavedEntry(result, snackbarHostState, entrySavedMessage)
                    }
                }
            }
            if (result !is EntryEditorResult.Deleted && !fromMemoryLibraryCapture) {
                photoScope.launch {
                    val occurredAt = try {
                        repository.get(result.id)?.occurredAt
                    } catch (failure: Exception) {
                        if (failure is CancellationException) throw failure
                        null
                    }
                    occurredAt?.let {
                        selectedDate = it.atZone(currentDay.zone).toLocalDate()
                            .takeUnless { day -> day == currentDay.date }?.toString()
                    }
                }
            }
        }
    }
    var capturing by rememberSaveable { mutableStateOf(false) }
    var widgetQuickCapture by rememberSaveable { mutableStateOf(false) }
    var calendarCaptureDueDate by rememberSaveable { mutableStateOf<String?>(null) }
    var todoRestoreGeneration by rememberSaveable { mutableStateOf(0) }
    var lastCaptureRestoreGeneration by rememberSaveable { mutableStateOf(todoRestoreGeneration) }
    val currentRoute = backStackEntry?.destination?.route
    val tourOverlayVisible = activeTourSession != null &&
        !(activeTourSession.origin == AppTourEntryOrigin.AUTOMATIC &&
            automaticTourEntry?.holdRestoredSessionUntilConsumed == true) &&
        currentRoute == AppRoutes.TODAY &&
        appTourOverlayContent != null
    val currentTourRootCoordinates = tourRootCoordinates.value

    fun tourAnchorModifierForEntry(ownerEntryId: String): TourAnchorModifier = { anchor ->
        Modifier.reportTourAnchor(
            ownerEntryId = ownerEntryId,
            anchor = anchor,
            rootCoordinates = { currentTourRootCoordinates },
            currentOwnerEntryId = { navController.currentBackStackEntry?.id },
            onMeasurement = { reportedAnchor, measurement ->
                if (measurement == null) {
                    if (tourAnchorMeasurements[reportedAnchor]?.ownerEntryId == ownerEntryId) {
                        tourAnchorMeasurements.remove(reportedAnchor)
                    }
                } else if (measurement.ownerEntryId == navController.currentBackStackEntry?.id) {
                    tourAnchorMeasurements[reportedAnchor] = measurement
                }
            },
        )
    }

    LaunchedEffect(pendingTourFocusRestore, currentRoute) {
        val restoreTarget = pendingTourFocusRestore ?: return@LaunchedEffect
        val requester = when {
            restoreTarget == "today" && currentRoute == AppRoutes.TODAY -> todayTabFocusRequester
            restoreTarget == "settings" && currentRoute == AppRoutes.SETTINGS -> settingsAppTourFocusRequester
            else -> return@LaunchedEffect
        }
        androidx.compose.runtime.withFrameNanos { }
        if (runCatching { requester.requestFocus() }.getOrDefault(false)) {
            pendingTourFocusRestore = null
        }
    }
    val lockEventId = backStackEntry?.arguments?.getString("eventId")
    val eventScopedRoute = currentRoute in setOf(
        "event_detail/{eventId}", "journal_detail/{eventId}",
        "memory?eventId={eventId}&initialTime={initialTime}",
        "journal?eventId={eventId}&initialTime={initialTime}",
        "mood?eventId={eventId}&initialTime={initialTime}",
        "entry_share/{eventId}/{kind}",
    )
    val classifiedEventSections = remember(currentRoute, lockEventId) {
        mutableStateOf<Set<LockSection>?>(null)
    }
    val lockSnapshotHolder = appLockCoordinator?.snapshot?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(com.luma.lifeos.domain.lock.LockSnapshot()) }
    val lockSnapshot by lockSnapshotHolder
    val protectedActionDispatcher = remember(appLockCoordinator) {
        appLockCoordinator?.let(::ProtectedActionDispatcher)
    }
    var appLockUnlockVisible by remember { mutableStateOf(false) }
    var pendingCaptureResume by remember { mutableStateOf<((OperationProof) -> Unit)?>(null) }
    var pendingWidgetLaunchForUnlock by remember { mutableStateOf<UUID?>(null) }
    var pendingReminderLaunchForUnlock by remember { mutableStateOf<String?>(null) }
    var focusInvitationOpenToHandle by remember { mutableStateOf<FocusInvitationOpenRequest?>(null) }
    var pendingWidgetAction by remember { mutableStateOf<PendingWidgetActionConfirmation?>(null) }
    var showWidgetActionConfirmation by remember { mutableStateOf(false) }
    var pendingReminderAction by remember { mutableStateOf<PendingReminderActionConfirmation?>(null) }
    var showReminderActionConfirmation by remember { mutableStateOf(false) }
    var widgetActionError by remember { mutableStateOf(false) }
    fun showAppLockUnlock() {
        appLockUnlockVisible = true
        onLockUnlockRequested()
    }
    fun requestProtectedFocusUnlock() {
        val request = LockRequest(
            LockOperation.READ,
            setOf(LockSection.FOCUS, LockSection.TASKS),
            LockContentClassification.CLASSIFIED,
        )
        val decision = appLockCoordinator?.requestBrowse(request, null)
        if (decision is AccessDecision.NeedUnlock ||
            (decision is AccessDecision.Deny &&
                decision.reason == com.luma.lifeos.domain.lock.AccessDenial.FRESH_AUTHENTICATION_REQUIRED)
        ) showAppLockUnlock()
    }
    val protectedSummaryReadable = appLockCoordinator == null || lockSnapshot.decide(
        LockRequest(
            operation = LockOperation.READ,
            requiredSections = LockSection.entries.toSet(),
            contentClassification = LockContentClassification.CLASSIFIED,
        ),
    ) == AccessDecision.Allow
    val focusReadRequest = remember {
        LockRequest(
            operation = LockOperation.READ,
            requiredSections = setOf(LockSection.FOCUS),
            contentClassification = LockContentClassification.CLASSIFIED,
        )
    }
    val protectedFocusReadable = appLockCoordinator == null ||
        lockSnapshot.decide(focusReadRequest) == AccessDecision.Allow
    val focusPrivateAccessFlow = remember(appLockCoordinator, focusReadRequest) {
        appLockCoordinator?.snapshot?.map { it.decide(focusReadRequest) == AccessDecision.Allow }
            ?: flowOf(true)
    }
    val focusTaskReadRequest = remember {
        LockRequest(
            LockOperation.READ,
            setOf(LockSection.TASKS),
            LockContentClassification.CLASSIFIED,
        )
    }
    val focusTaskAccessFlow = remember(appLockCoordinator, focusTaskReadRequest) {
        appLockCoordinator?.snapshot?.map { it.decide(focusTaskReadRequest) == AccessDecision.Allow }
            ?: flowOf(true)
    }
    val focusDatabaseGenerationFlow = remember(focusViewModel) {
        focusViewModel?.shellState?.map { it.runtime.databaseGeneration }?.distinctUntilChanged() ?: flowOf(null)
    }
    val visibleFocusSurfaces = visibleFocusPrivateSurfaces(protectedFocusReadable)
    LaunchedEffect(focusViewModel, protectedFocusReadable) {
        focusViewModel?.setPrivateContentAccessAllowed(protectedFocusReadable)
    }
    val protectedTasksReadable = appLockCoordinator == null ||
        lockSnapshot.decide(focusTaskReadRequest) == AccessDecision.Allow
    LaunchedEffect(focusViewModel, protectedTasksReadable) {
        focusViewModel?.setTaskContentAccessAllowed(protectedTasksReadable)
    }
    val protectedFocusTaskActionsAllowed = appLockCoordinator == null || lockSnapshot.decide(
        LockRequest(
            LockOperation.UPDATE,
            setOf(LockSection.FOCUS, LockSection.TASKS),
            LockContentClassification.CLASSIFIED,
        ),
    ) == AccessDecision.Allow
    LaunchedEffect(focusViewModel, protectedFocusTaskActionsAllowed) {
        focusViewModel?.setTaskActionAccessAllowed(protectedFocusTaskActionsAllowed)
    }
    val protectedHabitsReadable = appLockCoordinator == null || lockSnapshot.decide(
        LockRequest(LockOperation.READ, setOf(LockSection.HABITS), LockContentClassification.CLASSIFIED),
    ) == AccessDecision.Allow
    LaunchedEffect(protectedContentGateway, eventScopedRoute, lockEventId, lockSnapshot.policy?.enabled) {
        classifiedEventSections.value = if (lockSnapshot.policy?.enabled == true && eventScopedRoute && lockEventId != null) {
            try {
                protectedContentGateway?.classifyRecord(EventId.parse(lockEventId))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        } else null
    }
    val previousBackStackEntry = navController.previousBackStackEntry
    val lockContext = remember(currentRoute, backStackEntry, previousBackStackEntry,
        lockSnapshot.activeBrowseContext, classifiedEventSections.value, capturing, widgetQuickCapture,
        focusState.taskOriginSelected) {
        appLockBrowseContext(
            currentRoute,
            backStackEntry,
            previousBackStackEntry?.destination?.route,
            lockSnapshot.activeBrowseContext,
            classifiedEventSections.value,
            capturing || widgetQuickCapture,
            focusState.taskOriginSelected,
        )
    }
    val lockRequest = remember(lockContext) {
        LockRequest(
            operation = appLockOperation(currentRoute),
            requiredSections = lockContext.requiredSections,
            contentClassification = if (lockContext.requiredSections.isEmpty()) {
                LockContentClassification.KNOWN_UNPROTECTED
            } else LockContentClassification.CLASSIFIED,
        )
    }
    LaunchedEffect(appLockCoordinator, lockContext) {
        appLockCoordinator?.onNavigationChanged(lockContext)
    }
    val lockPolicyInitializing = appLockCoordinator != null &&
        lockSnapshot.loadStatus == LockLoadStatus.UNKNOWN
    val appLockGateVisible = appLockCoordinator != null && when {
        currentRoute in setOf(AppRoutes.RESTRICTED_CAPTURE, AppRoutes.APP_LOCK_SETTINGS, AppRoutes.APP_LOCK_RECOVERY) -> false
        currentRoute == "privacy" && lockSnapshot.loadStatus == com.luma.lifeos.domain.lock.LockLoadStatus.READY -> false
        currentRoute == AppRoutes.FOCUS && focusState.runtime.session?.state in setOf(
            com.luma.lifeos.domain.focus.FocusState.RUNNING,
            com.luma.lifeos.domain.focus.FocusState.PAUSED,
        ) -> false
        lockSnapshot.loadStatus != com.luma.lifeos.domain.lock.LockLoadStatus.READY -> true
        lockSnapshot.policy?.enabled != true -> false
        else -> lockSnapshot.decide(lockRequest) != AccessDecision.Allow
    }
    LaunchedEffect(backStackEntry, appLockGateVisible, memorySavedMessage, memorySavedViewLabel) {
        val libraryEntry = backStackEntry ?: return@LaunchedEffect
        if (libraryEntry.destination.route != AppRoutes.MEMORIES || appLockGateVisible) return@LaunchedEffect
        val request = LockRequest(LockOperation.READ, setOf(LockSection.MEMORIES))
        if (appLockCoordinator != null &&
            appLockCoordinator.snapshot.value.decide(request) != AccessDecision.Allow
        ) return@LaunchedEffect
        val savedIdValue = libraryEntry.savedStateHandle.get<String>(
            MEMORY_LIBRARY_RESTRICTED_CAPTURE_SAVED_ID_KEY,
        ) ?: return@LaunchedEffect
        val savedId = runCatching { EventId.parse(savedIdValue) }.getOrNull()
        if (savedId == null) {
            libraryEntry.savedStateHandle.remove<String>(MEMORY_LIBRARY_RESTRICTED_CAPTURE_SAVED_ID_KEY)
            return@LaunchedEffect
        }
        val outcome = snackbarHostState.showSnackbar(
            message = memorySavedMessage,
            actionLabel = memorySavedViewLabel,
            duration = androidx.compose.material3.SnackbarDuration.Long,
        )
        if (libraryEntry.savedStateHandle.get<String>(MEMORY_LIBRARY_RESTRICTED_CAPTURE_SAVED_ID_KEY) == savedIdValue) {
            libraryEntry.savedStateHandle.remove<String>(MEMORY_LIBRARY_RESTRICTED_CAPTURE_SAVED_ID_KEY)
        }
        if (outcome == SnackbarResult.ActionPerformed &&
            (appLockCoordinator == null || appLockCoordinator.snapshot.value.decide(request) == AccessDecision.Allow)
        ) {
            val savedRecord = try {
                timeline.get(savedId)
            } catch (failure: Exception) {
                if (failure is CancellationException) throw failure
                null
            }
            if (savedRecord != null) {
                openEvent(savedRecord)
            } else if (appLockCoordinator == null ||
                appLockCoordinator.snapshot.value.decide(request) == AccessDecision.Allow
            ) {
                navController.navigate("event_detail/$savedId")
            }
        }
    }
    val policyProtectedSections = lockSnapshot.policy?.takeIf { it.enabled }?.let { policy ->
        if (policy.coverage == LockCoverage.WHOLE_APP) LockSection.entries.toSet() else policy.sections
    }.orEmpty()
    val readableProtectedSections = policyProtectedSections.filterTo(linkedSetOf()) { section ->
        lockSnapshot.decide(lockBrowseRequest(setOf(section))) == AccessDecision.Allow
    }
    val aggregateContentRoute = currentRoute in setOf(
        PrimaryDestination.TODAY.route,
        PrimaryDestination.TIMELINE.route,
        PrimaryDestination.CALENDAR.route,
        PrimaryDestination.REVIEW.route,
        PrimaryDestination.MORE.route,
        AppRoutes.MEMORIES,
        AppRoutes.PEOPLE,
        "search",
    ) || currentRoute?.startsWith("review_sources") == true ||
        currentRoute?.startsWith("review_usage") == true
    val screenshotProtectedSections = when {
        currentRoute == AppRoutes.RESTRICTED_CAPTURE -> policyProtectedSections
        aggregateContentRoute -> readableProtectedSections
        else -> lockContext.requiredSections.intersect(readableProtectedSections)
    }
    val alwaysSecureWindow = appLockUnlockVisible || appLockGateVisible || lockPolicyInitializing ||
        currentRoute in setOf(
            AppRoutes.APP_LOCK_SETTINGS,
            AppRoutes.APP_LOCK_RECOVERY,
        )
    val lifecycleOwner = LocalLifecycleOwner.current
    SideEffect {
        hostActivity?.let { activity ->
            LockWindowPrivacy.apply(
                activity = activity,
                snapshot = lockSnapshot,
                visibleSections = screenshotProtectedSections,
                alwaysSecure = alwaysSecureWindow,
            )
        }
    }
    DisposableEffect(hostActivity, lifecycleOwner, lockSnapshot, screenshotProtectedSections, alwaysSecureWindow) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) hostActivity?.let { activity ->
                LockWindowPrivacy.apply(activity, lockSnapshot, screenshotProtectedSections, alwaysSecureWindow)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(widgetAction?.widgetId, widgetAction?.token, lockSnapshot.loadStatus, lockSnapshot.policy?.generation) {
        val request = widgetAction ?: return@LaunchedEffect
        cancelActiveTourForInterruption()
        if (appLockCoordinator != null && lockSnapshot.loadStatus == LockLoadStatus.UNKNOWN) return@LaunchedEffect
        if (lockSnapshot.loadStatus == LockLoadStatus.ERROR) {
            widgetActionError = true
            onWidgetActionConsumed()
            return@LaunchedEffect
        }
        if (pendingWidgetAction != null || pendingReminderAction != null) return@LaunchedEffect
        val kind = WidgetRefreshCoordinator.kindForWidgetId(applicationContext, request.widgetId)
        val section = when (kind) {
            com.luma.lifeos.domain.widget.WidgetKind.HABITS -> LockSection.HABITS
            com.luma.lifeos.domain.widget.WidgetKind.TASKS -> LockSection.TASKS
            null -> {
                onWidgetActionConsumed()
                return@LaunchedEffect
            }
        }
        val policy = lockSnapshot.policy
        val protected = policy?.enabled == true && (policy.coverage == LockCoverage.WHOLE_APP || section in policy.sections)
        if (!protected) {
            enqueueWidgetAction(applicationContext, request)
            onWidgetActionConsumed()
            return@LaunchedEffect
        }
        val dispatcher = protectedActionDispatcher ?: run {
            widgetActionError = true
            onWidgetActionConsumed()
            return@LaunchedEffect
        }
        val ticket = dispatcher.begin(section) ?: run {
            widgetActionError = true
            onWidgetActionConsumed()
            return@LaunchedEffect
        }
        pendingWidgetAction = PendingWidgetActionConfirmation(request, ticket)
        when (appLockCoordinator?.requestBrowse(lockBrowseRequest(setOf(section)), null)) {
            is AccessDecision.NeedUnlock -> showAppLockUnlock()
            AccessDecision.Allow -> showWidgetActionConfirmation = true
            else -> {
                pendingWidgetAction = null
                widgetActionError = true
                onWidgetActionConsumed()
            }
        }
    }
    suspend fun routeTaskReminderFamilyConfirmation(request: ReminderActionRequest): Boolean {
        if (request.kind != KIND_TASK || request.action != "COMPLETE") return false
        val todoRepository = todos ?: return false
        val preview = try {
            todoRepository.prepareCompletion(request.id, completed = true)
        } catch (failure: Exception) {
            if (failure is CancellationException) throw failure
            return false
        }
        try {
            if (!preview.confirmationRequired) return false
            navController.navigate("task_editor?taskId=\${request.id}&dueDate=&parentId=")
            return true
        } finally {
            runCatching { todoRepository.releaseCommandHandle(preview.planId) }
        }
    }

    LaunchedEffect(reminderAction?.kind, reminderAction?.id, reminderAction?.action, reminderAction?.token,
        lockSnapshot.loadStatus, lockSnapshot.policy?.generation) {
        val request = reminderAction ?: return@LaunchedEffect
        cancelActiveTourForInterruption()
        if (appLockCoordinator != null && lockSnapshot.loadStatus == LockLoadStatus.UNKNOWN) return@LaunchedEffect
        if (lockSnapshot.loadStatus == LockLoadStatus.ERROR) {
            widgetActionError = true
            onReminderActionConsumed()
            return@LaunchedEffect
        }
        if (pendingWidgetAction != null || pendingReminderAction != null) return@LaunchedEffect
        val section = ProtectedPreviewPolicy.reminderSection(request.kind) ?: run {
            onReminderActionConsumed()
            return@LaunchedEffect
        }
        val policy = lockSnapshot.policy
        val protected = policy?.enabled == true &&
            (policy.coverage == LockCoverage.WHOLE_APP || section in policy.sections)
        if (!protected) {
            if (routeTaskReminderFamilyConfirmation(request)) {
                onReminderActionConsumed()
                return@LaunchedEffect
            }
            enqueueReminderAction(applicationContext, request)
            onReminderActionConsumed()
            return@LaunchedEffect
        }
        val dispatcher = protectedActionDispatcher ?: run {
            widgetActionError = true
            onReminderActionConsumed()
            return@LaunchedEffect
        }
        val ticket = dispatcher.begin(section) ?: run {
            widgetActionError = true
            onReminderActionConsumed()
            return@LaunchedEffect
        }
        pendingReminderAction = PendingReminderActionConfirmation(request, ticket)
        when (appLockCoordinator?.requestBrowse(lockBrowseRequest(setOf(section)), null)) {
            is AccessDecision.NeedUnlock -> showAppLockUnlock()
            AccessDecision.Allow -> showReminderActionConfirmation = true
            else -> {
                pendingReminderAction = null
                widgetActionError = true
                onReminderActionConsumed()
            }
        }
    }
    val focusGateVisible = focusRuntime != null && currentRoute != AppRoutes.FOCUS && (
        (focusState.runtime.loading && !focusState.runtime.emergencyExitConfirmed) ||
            (focusState.runtime.loadFailed && !focusState.runtime.emergencyExitConfirmed) ||
            focusState.runtime.recoveryRequired || focusState.runtime.navigationGuarded
        )
    val latestTourInterrupted = rememberUpdatedState(
        appLockUnlockVisible ||
            (appLockGateVisible && !lockPolicyInitializing) ||
            focusState.runtime.recoveryRequired ||
            focusState.runtime.navigationGuarded ||
            (focusState.runtime.loadFailed && !focusState.runtime.emergencyExitConfirmed) ||
            isFocusGuarded() ||
            focusNavigationGuard.pendingDestination != null ||
            appLockCoordinator?.pendingBrowseRequest() != null ||
            capturing || widgetQuickCapture || pendingCaptureResume != null ||
            pendingWidgetLaunchForUnlock != null || pendingReminderLaunchForUnlock != null ||
            pendingWidgetAction != null || pendingReminderAction != null ||
            focusInvitationOpenToHandle != null || widgetActionError ||
            widgetLaunch != null || widgetAction != null ||
            reminderLaunch != null || reminderAction != null || focusInvitationLaunch != null,
    )
    LaunchedEffect(backStackEntry?.id, activeTourSession?.sessionId, latestTourInterrupted.value) {
        if (activeTourSession != null && latestTourInterrupted.value) {
            cancelActiveTourForInterruption()
        }
    }
    LaunchedEffect(focusRuntime, focusState.runtime.navigationGuarded, focusState.runtime.initialized) {
        if (focusRuntime != null && focusState.runtime.navigationGuarded) {
            cancelActiveTourForInterruption()
            navController.currentBackStackEntryFlow.first()
            if (navController.currentDestination?.route != AppRoutes.FOCUS) {
                navController.navigate(AppRoutes.FOCUS) { launchSingleTop = true }
            }
        }
    }
    LaunchedEffect(focusState.runtime.emergencyExitConfirmed, currentRoute) {
        if (focusState.runtime.emergencyExitConfirmed && currentRoute == AppRoutes.FOCUS) {
            if (!navController.popBackStack()) navController.navigate(PrimaryDestination.TODAY.route) {
                launchSingleTop = true
            }
        }
    }
    LaunchedEffect(todoRestoreGeneration) {
        if (lastCaptureRestoreGeneration != todoRestoreGeneration) {
            lastCaptureRestoreGeneration = todoRestoreGeneration
            capturing = false
            widgetQuickCapture = false
            calendarCaptureDueDate = null
        }
    }
    val showCaptureFab = primaryScreen && !isFocusGuarded() &&
        (currentRoute == PrimaryDestination.TIMELINE.route || currentRoute == PrimaryDestination.REVIEW.route)
    val captureBottomClearance = if (showCaptureFab) {
        with(LocalDensity.current) {
            maxOf(
                LumaUi.PrimaryActionHeight,
                MaterialTheme.typography.labelLarge.lineHeight.toDp() * 2 + LumaUi.SectionPadding * 2,
            ) + LumaUi.SectionGap
        }
    } else 0.dp
    fun appLockEnabled(): Boolean = lockSnapshot.policy?.enabled == true
    fun wholeAppLockEnabled(): Boolean = appLockEnabled() &&
        lockSnapshot.policy?.coverage == com.luma.lifeos.domain.lock.LockCoverage.WHOLE_APP
    fun memoryCoverageLocked(): Boolean = appLockEnabled() &&
        lockSnapshot.policy?.coverage == com.luma.lifeos.domain.lock.LockCoverage.MEMORY_SECTION &&
        protectedContentGateway?.filterSection(true, LockSection.MEMORIES, lockSnapshot) != true
    fun requiresRestrictedCapture(kind: RestrictedCaptureKind?): Boolean = wholeAppLockEnabled() ||
        (kind == RestrictedCaptureKind.MEMORY && memoryCoverageLocked())
    fun openRestrictedCapture(
        initialKind: RestrictedCaptureKind? = null,
        initialDate: LocalDate? = null,
    ) {
        cancelActiveTourForInterruption()
        capturing = false
        widgetQuickCapture = false
        calendarCaptureDueDate = null
        navController.navigate(AppRoutes.RESTRICTED_CAPTURE) { launchSingleTop = true }
        navController.currentBackStackEntry?.savedStateHandle?.let { state ->
            state.remove<String>(RESTRICTED_CAPTURE_INITIAL_KIND_KEY)
            state.remove<Long>(RESTRICTED_CAPTURE_INITIAL_TIME_KEY)
            state[RESTRICTED_CAPTURE_INITIAL_REQUEST_CONSUMED_KEY] = false
            initialKind?.let { kind -> state[RESTRICTED_CAPTURE_INITIAL_KIND_KEY] = kind.name }
            initialDate?.let { date ->
                state[RESTRICTED_CAPTURE_INITIAL_TIME_KEY] = captureInitialTimeMillis(date, currentDay.zone)
            }
        }
    }
    fun openCapture(route: String, date: LocalDate?) {
        cancelActiveTourForInterruption()
        val targetRoute = if (route == "journal") "memory" else route
        val captureKind = if (route == "journal" || route == "memory") {
            RestrictedCaptureKind.MEMORY
        } else null
        if (requiresRestrictedCapture(captureKind)) {
            openRestrictedCapture(captureKind, date)
            return
        }
        capturing = false
        widgetQuickCapture = false
        calendarCaptureDueDate = null
        val target = date?.let { captureInitialTimeMillis(it, currentDay.zone) }
        navController.navigate(if (target == null) targetRoute else "$targetRoute?initialTime=$target")
    }
    fun isTourSessionCurrent(owner: NavBackStackEntry, session: AppTourSession): Boolean {
        val current = navController.currentBackStackEntry ?: return false
        val saved = AppTourSession.decode(owner.savedStateHandle.get<String>(APP_TOUR_SESSION_KEY))
        return current.id == owner.id &&
            current.destination.route == AppRoutes.TODAY &&
            saved == session &&
            !latestTourInterrupted.value
    }

    fun startSettingsReplay() {
        if (appTourOverlayContent == null) return
        navController.navigate(AppRoutes.TODAY)
        val owner = navController.currentBackStackEntry ?: return
        if (owner.destination.route != AppRoutes.TODAY) return
        owner.savedStateHandle[APP_TOUR_SESSION_KEY] = AppTourSession(
            sessionId = UUID.randomUUID().toString(),
            origin = AppTourEntryOrigin.SETTINGS,
            stepId = AppTourStepId.PLAN,
        ).encode()
    }

    fun dismissTourSession(owner: NavBackStackEntry, session: AppTourSession) {
        if (!isTourSessionCurrent(owner, session)) return
        pendingTourFocusRestore = if (session.origin == AppTourEntryOrigin.SETTINGS) "settings" else "today"
        owner.savedStateHandle[APP_TOUR_SESSION_KEY] = null
        tourTransitionBusy.value = false
        if (session.origin == AppTourEntryOrigin.SETTINGS) {
            if (!navController.popBackStack()) {
                navController.navigate(AppRoutes.SETTINGS) { launchSingleTop = true }
            }
        }
    }

    fun transitionTourStep(session: AppTourSession, backwards: Boolean) {
        val owner = navController.currentBackStackEntry ?: return
        if (tourTransitionBusy.value || !isTourSessionCurrent(owner, session)) return
        val nextStep = (if (backwards) session.stepId.previous() else session.stepId.next()) ?: return
        if (session.origin == AppTourEntryOrigin.SETTINGS) {
            owner.savedStateHandle[APP_TOUR_SESSION_KEY] = session.copy(stepId = nextStep).encode()
            return
        }
        tourTransitionBusy.value = true
        tourTransitionScope.launch {
            try {
                val savedStep = onAdvanceAutomaticTour(backwards)
                if (savedStep == nextStep && isTourSessionCurrent(owner, session)) {
                    owner.savedStateHandle[APP_TOUR_SESSION_KEY] = session.copy(stepId = nextStep).encode()
                }
            } catch (failure: Exception) {
                if (failure is CancellationException) throw failure
            } finally {
                tourTransitionBusy.value = false
            }
        }
    }

    fun closeTourSession(session: AppTourSession) {
        val owner = navController.currentBackStackEntry ?: return
        if (tourTransitionBusy.value || !isTourSessionCurrent(owner, session)) return
        if (session.origin == AppTourEntryOrigin.SETTINGS) {
            dismissTourSession(owner, session)
            return
        }
        tourTransitionBusy.value = true
        tourTransitionScope.launch {
            var skipped = false
            try {
                skipped = onSkipAutomaticTour()
            } catch (failure: Exception) {
                if (failure is CancellationException) throw failure
            } finally {
                if (skipped && isTourSessionCurrent(owner, session)) {
                    dismissTourSession(owner, session)
                } else if (AppTourSession.decode(
                        owner.savedStateHandle.get<String>(APP_TOUR_SESSION_KEY),
                    ) == session
                ) {
                    tourTransitionBusy.value = false
                }
            }
        }
    }

    fun finishTourSession(session: AppTourSession, openMood: Boolean) {
        if (session.origin != AppTourEntryOrigin.AUTOMATIC) {
            closeTourSession(session)
            return
        }
        val owner = navController.currentBackStackEntry ?: return
        if (tourTransitionBusy.value || !isTourSessionCurrent(owner, session)) return
        tourTransitionBusy.value = true
        tourTransitionScope.launch {
            var completed = false
            try {
                completed = onCompleteAutomaticTour()
                val canOpenMood = completed && openMood && isTourSessionCurrent(owner, session)
                if (completed && isTourSessionCurrent(owner, session)) {
                    if (!canOpenMood) pendingTourFocusRestore = "today"
                    owner.savedStateHandle[APP_TOUR_SESSION_KEY] = null
                    tourTransitionBusy.value = false
                    if (canOpenMood && !latestTourInterrupted.value) {
                        tourTransitionBusy.value = false
                        openCapture("mood", null)
                    }
                }
            } catch (failure: Exception) {
                if (failure is CancellationException) throw failure
            } finally {
                if (AppTourSession.decode(
                        owner.savedStateHandle.get<String>(APP_TOUR_SESSION_KEY),
                    ) == session
                ) {
                    tourTransitionBusy.value = false
                }
            }
        }
    }

    fun renderTourActions(session: AppTourSession): AppTourRouteActions {
        val close = { closeTourSession(session) }
        return AppTourRouteActions(
            busy = tourTransitionBusy.value,
            onContinue = { transitionTourStep(session, backwards = false) },
            onBack = {
                if (session.stepId.previous() == null) closeTourSession(session)
                else transitionTourStep(session, backwards = true)
            },
            onSkip = close,
            onClose = close,
            onDone = close,
            onGoToday = { finishTourSession(session, openMood = false) },
            onTryMood = { finishTourSession(session, openMood = true) },
        )
    }

    fun openMemoryLibrary() {
        capturing = false
        widgetQuickCapture = false
        calendarCaptureDueDate = null
        navController.navigate(AppRoutes.MEMORIES) { launchSingleTop = true }
    }
    fun openMemoryCaptureFromLibrary(date: LocalDate) {
        if (requiresRestrictedCapture(RestrictedCaptureKind.MEMORY)) {
            openRestrictedCapture(RestrictedCaptureKind.MEMORY, date)
            return
        }
        openCapture("memory", date)
        navController.currentBackStackEntry?.savedStateHandle?.set(MEMORY_LIBRARY_CAPTURE_ORIGIN_KEY, true)
    }
    fun openTodoEditor(
        taskId: UUID? = null,
        dueDate: LocalDate? = null,
        parentId: UUID? = null,
        requestDelete: Boolean = false,
    ) {
        if (parentId != null && (!protectedTasksReadable || appLockGateVisible)) {
            requestProtectedFocusUnlock()
            return
        }
        if (taskId == null && parentId == null && wholeAppLockEnabled()) {
            openRestrictedCapture()
            return
        }
        navController.navigate(
            "task_editor?taskId=${taskId?.toString().orEmpty()}&dueDate=${dueDate?.toString().orEmpty()}&parentId=${parentId?.toString().orEmpty()}",
        )
        if (requestDelete) {
            navController.currentBackStackEntry?.savedStateHandle?.set(TODO_EDITOR_REQUEST_DELETE_KEY, true)
        }
    }
    fun openTodoParent(parentId: UUID) {
        if (!protectedTasksReadable || appLockGateVisible) {
            requestProtectedFocusUnlock()
            return
        }
        val current = navController.currentBackStackEntry
        if (current?.destination?.route == AppRoutes.TASK_EDITOR) {
            val previous = navController.previousBackStackEntry
            val previousTaskId = previous?.arguments?.getString("taskId").orEmpty()
            if (previous?.destination?.route == AppRoutes.TASK_EDITOR &&
                (previousTaskId.isEmpty() || previousTaskId == parentId.toString())
            ) {
                navController.popBackStack()
                return
            }
            navController.popBackStack()
        }
        openTodoEditor(taskId = parentId)
    }
    fun openHabitEditor(habitId: UUID? = null) {
        if (habitId == null && wholeAppLockEnabled()) {
            openRestrictedCapture()
            return
        }
        navController.navigate("habit_editor" + (habitId?.let { "?habitId=$it" } ?: ""))
    }
    fun openFocusHistory(
        start: LocalDate,
        through: LocalDate,
        zone: ZoneId,
        requestedSessionId: UUID? = null,
    ) {
        val sessionArgument = requestedSessionId?.let { "&session=$it" }.orEmpty()
        navController.navigate(
            "${AppRoutes.FOCUS_HISTORY.substringBefore('?')}?start=$start&through=$through&zone=${Uri.encode(zone.id)}$sessionArgument",
        )
    }
    fun openHabitsDate(date: LocalDate?) {
        navController.navigate(AppRoutes.HABITS)
        navController.currentBackStackEntry?.takeIf { it.destination.route == AppRoutes.HABITS }?.let { entry ->
            entry.savedStateHandle[HABITS_SELECTED_DATE_KEY] = date?.toString().orEmpty()
        }
    }
    fun routeWidgetDestination(destination: WidgetDestination) {
        val restrictedKind = when ((destination as? WidgetDestination.Capture)?.kind) {
            CaptureKind.MEMORY, CaptureKind.JOURNAL -> RestrictedCaptureKind.MEMORY
            CaptureKind.MOOD -> null
            null -> null
        }
        val isRestrictedCreate = when (destination) {
            WidgetDestination.QuickCapture -> wholeAppLockEnabled()
            is WidgetDestination.Capture -> requiresRestrictedCapture(restrictedKind)
            WidgetDestination.NewTask, WidgetDestination.NewHabit -> wholeAppLockEnabled()
            else -> false
        }
        if (isRestrictedCreate) {
            openRestrictedCapture()
            return
        }
        val top = navController.currentBackStackEntry
        if (destination != WidgetDestination.QuickCapture) {
            capturing = false
            widgetQuickCapture = false
            calendarCaptureDueDate = null
        }
        when (destination) {
            WidgetDestination.Today -> if (top?.destination?.route != PrimaryDestination.TODAY.route) {
                navController.navigate(PrimaryDestination.TODAY.route)
            }
            WidgetDestination.QuickCapture -> {
                widgetQuickCapture = true
                capturing = true
                calendarCaptureDueDate = null
            }
            is WidgetDestination.Capture -> {
                val route = when (destination.kind) {
                    CaptureKind.MOOD -> "mood"
                    CaptureKind.MEMORY, CaptureKind.JOURNAL -> "memory"
                }
                val pattern = when (destination.kind) {
                    CaptureKind.MOOD -> "mood?eventId={eventId}&initialTime={initialTime}"
                    CaptureKind.MEMORY, CaptureKind.JOURNAL -> "memory?eventId={eventId}&initialTime={initialTime}"
                }
                val isSameNewEditor = top?.destination?.route == pattern && top.arguments?.getString("eventId") == null
                if (!isSameNewEditor) navController.navigate(route)
            }
            WidgetDestination.Habits -> openHabitsDate(null)
            is WidgetDestination.HabitDetail -> navController.navigate("habit_detail/${destination.id}/${destination.date}")
            WidgetDestination.Tasks -> if (todos != null) navController.navigate(AppRoutes.TASKS)
            is WidgetDestination.Task -> if (todos != null) openTodoEditor(taskId = destination.id)
            WidgetDestination.NewHabit -> openHabitEditor()
            WidgetDestination.NewTask -> if (todos != null) {
                openTodoEditor(dueDate = LocalDate.now(ZoneId.systemDefault()))
            }
        }
    }
    fun openPendingFocusDestination() {
        val (pending, nextGuard) = focusNavigationGuard.consumePending()
        focusNavigationGuard = nextGuard
        when (pending) {
            is FocusPendingDestination.Widget -> routeWidgetDestination(pending.destination)
            is FocusPendingDestination.Reminder -> when (pending.kind) {
                "habit" -> navController.navigate("habit_detail/${pending.id}/${pending.date}")
                "task" -> if (todos != null) openTodoEditor(UUID.fromString(pending.id))
            }
            is FocusPendingDestination.Route -> navController.navigate(pending.route) {
                launchSingleTop = true
                restoreState = true
            }
            null -> Unit
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                if (tourRootCoordinates.value !== coordinates) tourRootCoordinates.value = coordinates
            }
            .then(if (tourOverlayVisible) Modifier.testTag("app_tour_underlay_today") else Modifier),
    ) {
    Scaffold(
        modifier = when {
            tourOverlayVisible -> Modifier.clearAndSetSemantics { }.focusProperties { canFocus = false }
            appLockGateVisible || lockPolicyInitializing -> Modifier.clearAndSetSemantics { }
            else -> Modifier
        },
        snackbarHost = {
            SnackbarHost(
                snackbarHostState,
                modifier = Modifier.padding(
                    bottom = if (primaryScreen) 0.dp else
                        LumaUi.PrimaryActionHeight + LumaUi.EditorFooterVerticalPadding * 2,
                ),
            )
        },
        bottomBar = {
            if (primaryScreen && !isFocusGuarded()) {
                PrimaryNavigationBar(
                    selectedRoute = currentRoute,
                    tourAnchorModifier = if (tourOverlayVisible) {
                        backStackEntry?.id?.let(::tourAnchorModifierForEntry) ?: { Modifier }
                    } else {
                        { Modifier }
                    },
                    todayFocusRequester = todayTabFocusRequester,
                    onNavigate = { route ->
                        cancelActiveTourForInterruption()
                        if (isFocusGuarded()) {
                            focusNavigationGuard = focusNavigationGuard.intercept(
                                focusState.runtime,
                                FocusPendingDestination.Route(route),
                            )
                        } else {
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            }
        },
        floatingActionButton = {
            if (showCaptureFab) {
                ExtendedFloatingActionButton(
                    onClick = { if (wholeAppLockEnabled()) openRestrictedCapture() else capturing = true },
                    shape = RoundedCornerShape(percent = 50),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.widthIn(max = 240.dp).testTag("quick_capture"),
                ) {
                    Text(stringResource(R.string.quick_capture), maxLines = 2)
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = PrimaryDestination.TODAY.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(
                route = AppRoutes.APP_TOUR,
                arguments = listOf(
                    navArgument("origin") { type = NavType.StringType },
                    navArgument("step") { type = NavType.StringType },
                ),
            ) { entry ->
                LaunchedEffect(entry) {
                    if (!navController.popBackStack()) {
                        navController.navigate(AppRoutes.TODAY) {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            }
            if (restrictedCaptureService != null) composable(AppRoutes.RESTRICTED_CAPTURE) { entry ->
                val initialKind = remember(entry) {
                    entry.savedStateHandle.get<String>(RESTRICTED_CAPTURE_INITIAL_KIND_KEY)
                        ?.let { kind -> runCatching { RestrictedCaptureKind.valueOf(kind) }.getOrNull() }
                        ?.let { kind -> if (kind == RestrictedCaptureKind.JOURNAL) RestrictedCaptureKind.MEMORY else kind }
                }
                val initialTimeMillis = remember(entry) {
                    entry.savedStateHandle.get<Long>(RESTRICTED_CAPTURE_INITIAL_TIME_KEY)
                }
                val initialRequestConsumed by entry.savedStateHandle
                    .getStateFlow(RESTRICTED_CAPTURE_INITIAL_REQUEST_CONSUMED_KEY, false)
                    .collectAsStateWithLifecycle()
                RestrictedCaptureRoute(
                    service = restrictedCaptureService,
                    onBack = {
                        entry.savedStateHandle.remove<String>(RESTRICTED_CAPTURE_INITIAL_KIND_KEY)
                        entry.savedStateHandle.remove<Long>(RESTRICTED_CAPTURE_INITIAL_TIME_KEY)
                        entry.savedStateHandle.remove<Boolean>(RESTRICTED_CAPTURE_INITIAL_REQUEST_CONSUMED_KEY)
                        navController.popBackStack()
                    },
                    initialKind = initialKind,
                    initialTimeMillis = initialTimeMillis,
                    initialRequestConsumed = initialRequestConsumed,
                    onConsumeInitialRequest = {
                        entry.savedStateHandle[RESTRICTED_CAPTURE_INITIAL_REQUEST_CONSUMED_KEY] = true
                    },
                    onMemorySaved = { eventId ->
                        if (initialKind == RestrictedCaptureKind.MEMORY) {
                            navController.previousBackStackEntry
                                ?.takeIf { it.destination.route == AppRoutes.MEMORIES }
                                ?.savedStateHandle
                                ?.set(MEMORY_LIBRARY_RESTRICTED_CAPTURE_SAVED_ID_KEY, eventId.toString())
                        }
                    },
                    onRequestDraftUnlock = { _, resumeWithProof ->
                        pendingCaptureResume = resumeWithProof
                        showAppLockUnlock()
                    },
                )
            }
            if (lockCredentialService != null && appLockCoordinator != null) composable(AppRoutes.APP_LOCK_SETTINGS) {
                AppLockSettingsRoute(
                    lockCredentialService, appLockCoordinator,
                    onBack = { navController.popBackStack() },
                    onForgotPassword = {
                        appLockCoordinator.cancelPendingNavigation()
                        navController.navigate(AppRoutes.APP_LOCK_RECOVERY) { launchSingleTop = true }
                    },
                )
            }
            if (lockCredentialService != null && appLockCoordinator != null) composable(AppRoutes.APP_LOCK_RECOVERY) {
                fun returnToLockShell() {
                    appLockCoordinator.cancelPendingNavigation()
                    navController.navigate(PrimaryDestination.TODAY.route) {
                        popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
                        launchSingleTop = true
                    }
                }
                AppLockRecoveryRoute(
                    credentials = lockCredentialService,
                    coordinator = appLockCoordinator,
                    onBack = ::returnToLockShell,
                    onCompleted = ::returnToLockShell,
                    onForgottenResetConfirmed = onForgottenLockResetConfirmed,
                )
            }
            PrimaryDestination.entries.forEach { destination ->
                composable(destination.route) { destinationEntry ->
                    when (destination) {
                        PrimaryDestination.CALENDAR -> {
                            if (calendar != null && todos != null) {
                                CalendarRoute(
                                    repository = calendar,
                                    todos = todos,
                                    today = currentDay.date,
                                    zone = currentDay.zone,
                                    restoreGeneration = todoRestoreGeneration,
                                    onTask = { id -> openTodoEditor(taskId = id) },
                                    onDeleteTask = { id -> openTodoEditor(taskId = id, requestDelete = true) },
                                    onAddTask = { date -> openTodoEditor(dueDate = date) },
                                    onSchedule = { date -> openTodoEditor(dueDate = date) },
                                    onMemory = { id -> navController.navigate("memory?eventId=$id") },
                                    onAddMemory = { date -> openCapture("memory", date) },
                                    onAllTasks = { navController.navigate(AppRoutes.TASKS) },
                                    onTaskActionResult = { result ->
                                        destinationEntry.savedStateHandle.set(
                                            TODO_ACTION_RESULT_KEY,
                                            result.encodeActionResult(),
                                        )
                                    },
                                )
                            } else {
                                com.luma.lifeos.ui.common.AppPageScaffold(
                                    title = stringResource(R.string.calendar_heading),
                                    navigation = com.luma.lifeos.ui.common.PageNavigation.NONE,
                                ) { pagePadding ->
                                    Text(
                                        stringResource(R.string.calendar_unavailable),
                                        modifier = Modifier.padding(pagePadding),
                                    )
                                }
                            }
                        }
                        PrimaryDestination.TIMELINE -> TimelineRoute(
                            timeline,
                            selectedDate?.let(LocalDate::parse) ?: currentDay.date,
                            currentDay.zone,
                            onSelectDate = { selectedDate = it.toString() },
                            onToday = { selectedDate = null },
                            onEvent = ::openEvent,
                            onMemory = { navController.navigate("memory?eventId=$it") },
                            onSearch = search?.let { { navController.navigate("search") { launchSingleTop = true } } },
                            onHabit = { id, habitDate, logId ->
                                navController.navigate("habit_detail/$id/$habitDate" + (logId?.let { "?logId=$it" } ?: ""))
                            },
                            captureBottomClearance = captureBottomClearance,
                        )
                        PrimaryDestination.TODAY -> TodayRoute(
                            repository,
                            date = selectedDate?.let(LocalDate::parse) ?: currentDay.date,
                            zone = currentDay.zone,
                            onSelectDate = { selectedDate = it.toString() },
                            onToday = { selectedDate = null },
                            onSearch = search?.let { { navController.navigate("search") { launchSingleTop = true } } },
                            onMoodClick = { navController.navigate("mood?eventId=$it") },
                            onJournalClick = { navController.navigate("memory?eventId=$it") },
                            onMemoryClick = { navController.navigate("memory?eventId=$it") },
                            heading = destination.label,
                            screenTag = "screen_${destination.route}",
                            onEventClick = { navController.navigate("event_detail/$it") },
                            summaries = summaries,
                            showProtectedSummary = protectedSummaryReadable,
                            showStreak = protectedSummaryReadable && protectedHabitsReadable && protectedTasksReadable && FocusPrivateSurface.TODAY in visibleFocusSurfaces,
                            showProtectedFocus = FocusPrivateSurface.TODAY in visibleFocusSurfaces,
                            canReadTaskOrigin = protectedTasksReadable,
                            integrationAvailability = integrationAvailability,
                            onIntegrations = { navController.navigate("settings_integrations") },
                            habits = habits.takeIf { protectedHabitsReadable },
                            habitsDate = selectedDate?.let(LocalDate::parse),
                            deviceDate = currentDay.date,
                            onHabits = { openHabitsDate(selectedDate?.let(LocalDate::parse)) },
                            onCreateHabit = { openHabitEditor() },
                            onHabit = { id, habitDate -> navController.navigate("habit_detail/$id/$habitDate") },
                            onHabitOpenDate = ::openHabitsDate,
                            onCapture = { type, date -> openCapture(when (type) {
                                EventType.MOOD -> "mood"
                                EventType.JOURNAL -> "memory"
                                EventType.MEMORY -> "memory"
                                else -> error("Unsupported capture type: $type")
                            }, date) },
                            todos = todos.takeIf { protectedTasksReadable },
                            restoreGeneration = todoRestoreGeneration,
                            onTask = { id -> openTodoEditor(taskId = id) },
                            onAllTasks = { navController.navigate(AppRoutes.TASKS) },
                            onAddTask = { dueDate -> openTodoEditor(dueDate = dueDate) },
                            onTaskActionResult = { result ->
                                destinationEntry.savedStateHandle.set(
                                    TODO_ACTION_RESULT_KEY,
                                    result.encodeActionResult(),
                                )
                            },
                            snackbarHostState = snackbarHostState,
                            onFocus = if (focusRuntime != null) ({
                                navController.navigate(AppRoutes.FOCUS) { launchSingleTop = true }
                            }) else null,
                            focusPaused = focusState.runtime.session?.state == com.luma.lifeos.domain.focus.FocusState.PAUSED,
                            focusRepository = focusRepository,
                            focusInProgressMillis = focusState.runtime.session?.let {
                                focusState.runtime.displayedMillis.takeIf { _ ->
                                    it.state in setOf(
                                        com.luma.lifeos.domain.focus.FocusState.RUNNING,
                                        com.luma.lifeos.domain.focus.FocusState.PAUSED,
                                    )
                                }
                            },
                            focusInProgressMillisFlow = focusViewModel?.displayedMillisFlow,
                            authorizationEpoch = (lockSnapshot.policy?.generation ?: 0L) to
                                lockSnapshot.sessionGeneration,
                            focusInProgressState = focusState.runtime.session?.state?.takeIf {
                                it in setOf(
                                    com.luma.lifeos.domain.focus.FocusState.RUNNING,
                                    com.luma.lifeos.domain.focus.FocusState.PAUSED,
                                )
                            },
                            onFocusHistory = ::openFocusHistory,
                            onRequestProtectedFocusUnlock = ::requestProtectedFocusUnlock,
                            tourAnchorModifier = if (tourOverlayVisible) {
                                tourAnchorModifierForEntry(destinationEntry.id)
                            } else {
                                { Modifier }
                            },
                        )
                        PrimaryDestination.REVIEW -> {
                            if (reviews != null) WeeklyReviewRoute(reviews, currentDay.date, currentDay.zone,
                                firstDayOfWeek = firstDayOfWeek,
                                integrationAvailability = integrationAvailability,
                                onIntegrations = { navController.navigate("settings_integrations") },
                                onCheckIn = { openCapture("mood", null) },
                                onCaptureMemory = { date -> openCapture("memory", date) },
                                onOpenTasks = if (todos != null) {
                                    { navController.navigate(AppRoutes.TASKS) }
                                } else {
                                    null
                                },
                                onOpenHabits = if (habits != null) ::openHabitsDate else null,
                                canReadSummary = protectedSummaryReadable,
                                focusRepository = focusRepository,
                                focusProductRepository = focusProductRepository,
                                focusInProgressMillis = focusState.runtime.session?.let { session ->
                                    focusState.runtime.displayedMillis.takeIf {
                                        session.state in setOf(
                                            com.luma.lifeos.domain.focus.FocusState.RUNNING,
                                            com.luma.lifeos.domain.focus.FocusState.PAUSED,
                                        )
                                    }
                                },
                                focusInProgressMillisFlow = focusViewModel?.displayedMillisFlow,
                                focusInProgressPaused = focusState.runtime.session?.state ==
                                    com.luma.lifeos.domain.focus.FocusState.PAUSED,
                                showProtectedFocus = FocusPrivateSurface.REVIEW in visibleFocusSurfaces,
                                canReadTaskOrigin = protectedTasksReadable,
                                onFocusHistory = ::openFocusHistory,
                                onFocusSessionDetail = { sessionId, start, through, zone ->
                                    openFocusHistory(start, through, zone, sessionId)
                                },
                                focusContentAccessFlow = focusPrivateAccessFlow,
                                taskContentAccessFlow = focusTaskAccessFlow,
                                databaseGenerationFlow = focusDatabaseGenerationFlow,
                                onRequestProtectedFocusUnlock = ::requestProtectedFocusUnlock,
                                onPlanAnotherSession = if (
                                    focusRuntime != null && protectedFocusReadable &&
                                    focusState.runtime.initialized && !focusState.runtime.loading &&
                                    !focusState.runtime.loadFailed
                                ) ({
                                    val session = focusState.runtime.session
                                    val sessionState = session?.state
                                    val sessionIsOpen =
                                        sessionState == com.luma.lifeos.domain.focus.FocusState.RUNNING ||
                                            sessionState == com.luma.lifeos.domain.focus.FocusState.PAUSED
                                    if (!sessionIsOpen && !focusState.busy &&
                                        focusState.runtime.initialized && !focusState.runtime.loading &&
                                        !focusState.runtime.loadFailed
                                    ) {
                                        focusViewModel?.startAnother()
                                    }
                                    navController.navigate(AppRoutes.FOCUS) { launchSingleTop = true }
                                }) else null,
                                onSources = { dates, metric ->
                                    val activity = metric.activity
                                    navController.navigate("review_sources/${dates.start}/${dates.through}/${metric.kind.name}" +
                                        "?id=${metric.id ?: ""}&activity=${Uri.encode(activity?.type.orEmpty())}" +
                                        "&unit=${Uri.encode(activity?.unit.orEmpty())}&source=${activity?.source?.name.orEmpty()}")
                                },
                                onEvent = ::openEvent,
                                onPerson = { navController.navigate("person_detail/$it") },
                                onPlace = { navController.navigate("place_detail/$it") },
                                onUsage = { navController.navigate("review_usage/$it") },
                                onMemory = { navController.navigate("memory?eventId=${it.event.id}") },
                                habits = habits,
                                onHabit = { id, habitDate -> navController.navigate("habit_detail/$id/$habitDate") },
                                captureBottomClearance = captureBottomClearance,
                            ) else MemoryReviewRoute(memories, currentDay.date, currentDay.zone,
                                onMemory = { navController.navigate("memory?eventId=$it") },
                                onJournal = { navController.navigate("memory?eventId=$it") },
                                captureBottomClearance = captureBottomClearance)
                        }
                        PrimaryDestination.MORE -> MoreRoute(
                            onPeoplePlaces = { navController.navigate(AppRoutes.PEOPLE) },
                            onSettings = { navController.navigate(AppRoutes.SETTINGS) },
                            onTasks = if (todos != null) ({ navController.navigate(AppRoutes.TASKS) }) else null,
                            onHabits = { openHabitsDate(selectedDate?.let(LocalDate::parse)) },
                            onFocus = if (focusRuntime != null) ({
                                navController.navigate(AppRoutes.FOCUS) { launchSingleTop = true }
                            }) else null,
                            focusPaused = protectedFocusReadable &&
                                focusState.runtime.session?.state == com.luma.lifeos.domain.focus.FocusState.PAUSED,
                            onMemory = ::openMemoryLibrary,
                        )
                    }
                }
            }
            composable(AppRoutes.MEMORIES) {
                if (!appLockGateVisible) {
                    MemoryLibraryRoute(
                        repository = memories,
                        today = currentDay.date,
                        zone = currentDay.zone,
                        authorizationEpoch = (lockSnapshot.policy?.generation ?: 0L) to lockSnapshot.sessionGeneration,
                        onBack = {
                            if (!navController.popBackStack()) {
                                navController.navigate(AppRoutes.MORE) { launchSingleTop = true }
                            }
                        },
                        onRecordMemory = ::openMemoryCaptureFromLibrary,
                        onEvent = ::openEvent,
                        onSearch = search?.let { { navController.navigate("search") { launchSingleTop = true } } },
                    )
                } else {
                    Box(Modifier.fillMaxSize())
                }
            }
            composable(AppRoutes.FOCUS) {
                if (focusViewModel != null) {
                    FocusRoute(
                        viewModel = focusViewModel,
                        focusRepository = focusRepository,
                        focusProductRepository = focusProductRepository,
                        preferences = focusPreferences,
                        allowedFocusApps = allowedFocusApps,
                        onOpenHistory = {
                            navController.navigate(AppRoutes.FOCUS_HISTORY.substringBefore('?'))
                        },
                        onOpenSettings = {
                            navController.navigate("settings_focus") { launchSingleTop = true }
                        },
                        hasPendingDestination = focusNavigationGuard.pendingDestination != null,
                        onBack = {
                            if (!navController.popBackStack()) {
                                navController.navigate(PrimaryDestination.TODAY.route) { launchSingleTop = true }
                            }
                        },
                        onOpenPendingDestination = ::openPendingFocusDestination,
                        invitationRepository = focusInvitationRepository,
                        invitationOpenRequest = focusInvitationOpenToHandle,
                        onInvitationOpenHandled = { focusInvitationOpenToHandle = null },
                        onOpenTaskPicker = if (todos != null) ({
                            navController.navigate(AppRoutes.FOCUS_TASK_PICKER)
                        }) else null,
                        onRequestProtectedFocusUnlock = ::requestProtectedFocusUnlock,
                        protectedFocusReadable = protectedFocusReadable,
                        protectedTasksReadable = protectedTasksReadable,
                    )
                }
            }
            composable(AppRoutes.HABITS) { entry ->
                val legacyDate = remember(selectedDate) {
                    selectedDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.toString().orEmpty()
                }
                val savedDate by entry.savedStateHandle
                    .getStateFlow(HABITS_SELECTED_DATE_KEY, legacyDate)
                    .collectAsStateWithLifecycle()
                val habitsDate = remember(savedDate) {
                    savedDate.takeIf { it.isNotBlank() }
                        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                }
                LaunchedEffect(entry, savedDate) {
                    if (entry.savedStateHandle.get<String>(HABITS_SELECTED_DATE_KEY) == null) {
                        entry.savedStateHandle[HABITS_SELECTED_DATE_KEY] = savedDate
                    }
                }
                HabitsRoute(
                    repository = habits,
                    date = habitsDate,
                    onSelectDate = { entry.savedStateHandle[HABITS_SELECTED_DATE_KEY] = it.toString() },
                    onToday = { entry.savedStateHandle[HABITS_SELECTED_DATE_KEY] = "" },
                    onCreate = { openHabitEditor() },
                    onHabit = { id, habitDate -> navController.navigate("habit_detail/$id/$habitDate") },
                    deviceDate = currentDay.date,
                    deviceZone = currentDay.zone,
                    onBack = { navController.popBackStack() },
                    snackbarHostState = snackbarHostState,
                )
            }
            if (todos != null) {
                composable(AppRoutes.TASKS) {
                    TodoListRoute(
                        repository = todos,
                        today = currentDay.date,
                        restoreGeneration = todoRestoreGeneration,
                        snackbarHostState = snackbarHostState,
                        onBack = { navController.popBackStack() },
                        onAddTask = { openTodoEditor() },
                        onOpenTask = { taskId -> openTodoEditor(taskId) },
                    )
                }
                composable(
                    AppRoutes.TASK_EDITOR,
                    arguments = listOf(
                        navArgument("taskId") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("dueDate") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("parentId") { type = NavType.StringType; nullable = true; defaultValue = null },
                    ),
                ) { entry ->
                    val taskId = entry.arguments?.getString("taskId")?.takeIf(String::isNotEmpty)?.let(UUID::fromString)
                    val dueDate = entry.arguments?.getString("dueDate")?.takeIf(String::isNotEmpty)?.let(LocalDate::parse)
                    val parentId = entry.arguments?.getString("parentId")
                        ?.takeIf(String::isNotEmpty)?.let(UUID::fromString)
                    val requestDelete by entry.savedStateHandle
                        .getStateFlow(TODO_EDITOR_REQUEST_DELETE_KEY, false)
                        .collectAsStateWithLifecycle()
                    TodoEditorRoute(
                        repository = todos,
                        taskId = taskId,
                        initialDueDate = dueDate,
                        parentId = parentId,
                        onAddSubtask = { rootId -> openTodoEditor(parentId = rootId) },
                        onOpenTask = { childId -> openTodoEditor(taskId = childId) },
                        onOpenParent = ::openTodoParent,
                        onClose = { result ->
                            if (navController.currentDestination?.route == AppRoutes.TASK_EDITOR) {
                                if (result != null) {
                                    navController.previousBackStackEntry?.savedStateHandle?.set(
                                        TODO_ACTION_RESULT_KEY,
                                        result.encodeActionResult(),
                                    )
                                }
                                navController.popBackStack()
                            }
                        },
                        restoreGeneration = todoRestoreGeneration,
                        focusProductRepository = focusProductRepository.takeIf {
                            protectedFocusReadable && protectedTasksReadable
                        },
                        onFocusTask = if (
                            focusViewModel != null && protectedFocusReadable && protectedTasksReadable
                        ) { selectedTaskId, result ->
                            if (navController.currentDestination?.route == AppRoutes.TASK_EDITOR) {
                                if (result != null) {
                                    navController.previousBackStackEntry?.savedStateHandle?.set(
                                        TODO_ACTION_RESULT_KEY,
                                        result.encodeActionResult(),
                                    )
                                }
                                focusViewModel.focusOnTask(selectedTaskId)
                                navController.navigate(AppRoutes.FOCUS) {
                                    popUpTo(AppRoutes.TASK_EDITOR) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        } else null,
                        requestDelete = requestDelete,
                        canDeleteTaskOrigin = protectedFocusReadable && protectedTasksReadable,
                        onRequestDeleteUnlock = ::requestProtectedFocusUnlock,
                    )
                }
                composable(AppRoutes.FOCUS_TASK_PICKER) {
                    FocusTaskPickerRoute(
                        repository = todos,
                        isAuthorized = protectedTasksReadable && protectedFocusReadable && !appLockGateVisible,
                        onBack = { navController.popBackStack() },
                        onSelectTask = { taskId ->
                            focusViewModel?.focusOnTask(taskId)
                            navController.popBackStack()
                        },
                    )
                }
            }
            composable(AppRoutes.PEOPLE) {
                PeopleRoute(
                    people,
                    places,
                    onCreatePerson = { navController.navigate("person") },
                    onPerson = { navController.navigate("person_detail/$it") },
                    onCreatePlace = { navController.navigate("place") },
                    onPlace = { navController.navigate("place_detail/$it") },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.SETTINGS) {
                SettingsRoute(
                    backupAvailable = backup != null,
                    privacyAvailable = reset != null,
                    integrationsAvailable = usage != null || health != null,
                    onLanguage = { navController.navigate("settings_language") },
                    onBackup = { navController.navigate("settings_backup") },
                    onPrivacy = { navController.navigate("privacy") },
                    onIntegrations = { navController.navigate("settings_integrations") },
                    onBack = { navController.popBackStack() },
                    widgetsAvailable = widgetStore != null,
                    onWidgets = { navController.navigate("settings_widgets") },
                    remindersAvailable = reminderPreferences != null,
                    onReminders = { navController.navigate("settings_reminders") },
                    focusAvailable = focusRuntime != null,
                    onFocus = { navController.navigate("settings_focus") },
                    appLockAvailable = lockCredentialService != null && appLockCoordinator != null,
                    onAppLock = { navController.navigate(AppRoutes.APP_LOCK_SETTINGS) { launchSingleTop = true } },
                    onAppTour = { startSettingsReplay() },
                    appTourFocusRequester = settingsAppTourFocusRequester,
                )
            }
            if (focusRuntime != null) composable("settings_focus") {
                val settingsPreferences = remember(applicationContext, focusPreferences) {
                    focusPreferences ?: FocusPreferences(applicationContext)
                }
                val settingsAllowedApps = remember(applicationContext, allowedFocusApps) {
                    allowedFocusApps ?: AllowedFocusApps(applicationContext)
                }
                com.luma.lifeos.ui.focus.FocusSettingsRoute(
                    preferences = settingsPreferences,
                    allowedFocusApps = settingsAllowedApps,
                    isRunning = focusState.runtime.session?.state == com.luma.lifeos.domain.focus.FocusState.RUNNING,
                    goalRepository = focusProductRepository,
                    invitationRepository = focusInvitationRepository,
                    reminderPreferences = reminderPreferences,
                    canReadTaskOrigin = protectedTasksReadable,
                    onRequestProtectedFocusUnlock = ::requestProtectedFocusUnlock,
                    onBack = { navController.popBackStack() },
                )
            }
            if (focusRepository != null) composable(
                AppRoutes.FOCUS_HISTORY,
                arguments = listOf("start", "through", "zone", "session").map { name ->
                    navArgument(name) { type = NavType.StringType; defaultValue = "" }
                },
            ) { entry ->
                val args = requireNotNull(entry.arguments)
                val rangeStart = args.getString("start")?.takeIf(String::isNotBlank)?.let(LocalDate::parse)
                val rangeThrough = args.getString("through")?.takeIf(String::isNotBlank)?.let(LocalDate::parse)
                val historyZone = args.getString("zone")?.takeIf(String::isNotBlank)
                    ?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: currentDay.zone
                val range = if (rangeStart != null && rangeThrough != null) {
                    TimeRange(
                        rangeStart.atStartOfDay(historyZone).toInstant(),
                        rangeThrough.plusDays(1).atStartOfDay(historyZone).toInstant(),
                    )
                } else null
                val requestedSessionId = args.getString("session")?.takeIf(String::isNotBlank)
                    ?.let { runCatching { UUID.fromString(it) }.getOrNull() }
                FocusHistoryRoute(
                    repository = focusRepository,
                    productRepository = focusProductRepository,
                    focusViewModel = focusViewModel,
                    canAccessTaskActions = protectedFocusReadable && protectedTasksReadable &&
                        protectedFocusTaskActionsAllowed,
                    range = range,
                    zone = historyZone,
                    isFocusReadable = FocusPrivateSurface.HISTORY in visibleFocusSurfaces,
                    privateContentAccessFlow = focusPrivateAccessFlow,
                    taskContentAccessAllowed = protectedTasksReadable,
                    taskContentAccessFlow = focusTaskAccessFlow,
                    databaseGenerationFlow = focusDatabaseGenerationFlow,
                    onBack = { navController.popBackStack() },
                    requestedSessionId = requestedSessionId,
                    onRequestProtectedFocusUnlock = ::requestProtectedFocusUnlock,
                    onRepeatSession = { sessionId ->
                        focusViewModel?.repeatSession(sessionId)
                        if (!navController.popBackStack(AppRoutes.FOCUS, inclusive = false)) {
                            navController.navigate(AppRoutes.FOCUS) { launchSingleTop = true }
                        }
                    },
                )
            }
            if (reminderPreferences != null) composable("settings_reminders") {
                ReminderSettingsRoute(reminderPreferences, onBack = { navController.popBackStack() })
            }
            if (widgetStore != null) composable("settings_widgets") {
                com.luma.lifeos.ui.widgets.WidgetSettingsRoute(
                    widgetStore = widgetStore,
                    onBack = { navController.popBackStack() },
                )
            }
            composable("review_sources/{start}/{through}/{kind}?id={id}&activity={activity}&unit={unit}&source={source}",
                arguments = listOf("start", "through", "kind", "id", "activity", "unit", "source").map { name ->
                    navArgument(name) { type = NavType.StringType; if (name in setOf("id", "activity", "unit", "source")) defaultValue = "" }
                }) { entry ->
                val args = requireNotNull(entry.arguments)
                val kind = ReviewMetricKind.valueOf(requireNotNull(args.getString("kind")))
                val metric = ReviewMetric(kind, args.getString("id")?.takeIf { it.isNotEmpty() }?.let(UUID::fromString),
                    if (kind == ReviewMetricKind.ACTIVITY) ReviewActivityKey(requireNotNull(args.getString("activity")),
                        requireNotNull(args.getString("unit")), com.luma.lifeos.domain.model.EventSource.valueOf(requireNotNull(args.getString("source")))) else null)
                ReviewSourcesDestination(reviews,
                    ReviewDates(LocalDate.parse(args.getString("start")), LocalDate.parse(args.getString("through"))),
                    currentDay.zone, metric, onBack = { navController.popBackStack() }, onEvent = ::openEvent,
                    onMemory = { navController.navigate("memory?eventId=${it.event.id}") })
            }
            composable("review_usage/{date}", arguments = listOf(navArgument("date") { type = NavType.StringType })) { entry ->
                ReviewUsageDestination(usage, LocalDate.parse(entry.arguments?.getString("date")), currentDay.zone,
                    onBack = { navController.popBackStack() })
            }
            composable("search") {
                search?.let { com.luma.lifeos.ui.search.SearchRoute(it, currentDay.zone,
                    onBack = { navController.popBackStack() },
                    onEvent = ::openEvent,
                    onTasks = if (todos != null && protectedTasksReadable) {
                        { navController.navigate(AppRoutes.TASKS) { launchSingleTop = true } }
                    } else null) }
            }
            composable("settings_language") {
                SettingsSectionPage(R.string.settings_appearance_language_title, onBack = { navController.popBackStack() },
                    screenTag = "screen_settings_language") {
                    com.luma.lifeos.ui.theme.ThemeSettingsCard()
                    com.luma.lifeos.language.LanguageSettingsCard()
                    com.luma.lifeos.ui.settings.CalendarSettingsCard()
                    com.luma.lifeos.ui.settings.WeekStartSettingsCard()
                }
            }
            if (backup != null) composable("settings_backup") {
                BackupSettingsCard(
                    service = backup,
                    focusRuntime = focusRuntime,
                    lockGuard = lockSensitiveOperationGuard,
                    onAppLockSetup = { navController.navigate(AppRoutes.APP_LOCK_SETTINGS) { launchSingleTop = true } },
                    onRestored = {
                        appLockCoordinator?.lockNow()
                        lockSensitiveOperationGuard?.invalidateAll()
                        todoRestoreGeneration += 1
                        enqueueReminderReconciliation(applicationContext)
                        snackbarHostState.currentSnackbarData?.dismiss()
                    },
                    onBack = { departure ->
                        if (navController.currentDestination?.route == "settings_backup") {
                            val settingsEntry = navController.previousBackStackEntry
                                ?.takeIf { it.destination.route == AppRoutes.SETTINGS }
                            departure?.let {
                                settingsEntry?.savedStateHandle?.set(
                                    BACKUP_DEPARTURE_FEEDBACK_KEY,
                                    "${BackupDepartureSession.id}:${it.encode()}",
                                )
                            }
                            navController.popBackStack()
                        }
                    },
                )
            }
            if (reset != null) composable("privacy") {
                com.luma.lifeos.ui.privacy.PrivacySettingsRoute(
                    reset,
                    onBack = { navController.popBackStack() },
                    appLockEnabled = appLockEnabled(),
                    lockGuard = lockSensitiveOperationGuard,
                )
            }
            if (usage != null || health != null) composable("settings_integrations") {
                IntegrationsSettingsRoute(usage, health, currentDay.zone,
                    onBack = { navController.popBackStack() }, availability = integrationAvailability,
                    onRefreshAccess = integrationViewModel::refreshAccess,
                )
            }
            composable("places") {
                PlacesRoute(places, onBack = { navController.popBackStack() },
                    onCreate = { navController.navigate("place") },
                    onPlace = { navController.navigate("place_detail/$it") })
            }
            composable("habit_editor?habitId={habitId}", arguments = listOf(navArgument("habitId") {
                type = NavType.StringType; nullable = true; defaultValue = null
            })) { entry ->
                HabitEditorRoute(habits, entry.arguments?.getString("habitId")?.let(UUID::fromString),
                    onDone = { navController.popBackStack() }, onBack = { navController.popBackStack() },
                    deviceZone = currentDay.zone)
            }
            composable("habit_detail/{habitId}/{date}?logId={logId}", arguments = listOf(
                navArgument("habitId") { type = NavType.StringType },
                navArgument("date") { type = NavType.StringType },
                navArgument("logId") { type = NavType.StringType; nullable = true; defaultValue = null },
            )) { entry ->
                val habitId = UUID.fromString(requireNotNull(entry.arguments?.getString("habitId")))
                val habitDate = LocalDate.parse(requireNotNull(entry.arguments?.getString("date")))
                val logId = entry.arguments?.getString("logId")?.let(UUID::fromString)
                HabitDetailRoute(habits, habitId, habitDate, logId, reminderRepository = habitReminders,
                    snackbarHostState = snackbarHostState,
                    onEdit = { id -> navController.navigate("habit_editor?habitId=$id") },
                    onBack = { navController.popBackStack() }, onOpenDate = ::openHabitsDate, deviceZone = currentDay.zone)
            }
            composable("place?placeId={placeId}", arguments = listOf(navArgument("placeId") {
                type = NavType.StringType; nullable = true; defaultValue = null
            })) { entry ->
                val requestId = navController.previousBackStackEntry?.savedStateHandle
                    ?.pendingCatalogRequest(CatalogEntity.PLACE)
                PlaceEditorRoute(places, entry.arguments?.getString("placeId")?.let(UUID::fromString),
                    onCancel = {
                        navController.previousBackStackEntry?.savedStateHandle?.cancelCatalogRequest(CatalogEntity.PLACE, requestId)
                        navController.popBackStack()
                    }, onFinished = { result ->
                        navController.previousBackStackEntry?.savedStateHandle
                            ?.recordCatalogEditorResult(CatalogEntity.PLACE, requestId, result)
                        navController.popBackStack()
                        if (result is CatalogEditorResult.Deleted && navController.currentDestination?.route == "place_detail/{placeId}") {
                            navController.popBackStack()
                        }
                    }, requestId = requestId)
            }
            composable("place_detail/{placeId}", arguments = listOf(navArgument("placeId") { type = NavType.StringType })) { entry ->
                val id = UUID.fromString(requireNotNull(entry.arguments?.getString("placeId")))
                PlaceDetailRoute(places, id, onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate("place?placeId=$id") }, onEvent = ::openEvent)
            }
            composable("person?personId={personId}", arguments = listOf(navArgument("personId") {
                type = NavType.StringType; nullable = true; defaultValue = null
            })) { entry ->
                val requestId = navController.previousBackStackEntry?.savedStateHandle
                    ?.pendingCatalogRequest(CatalogEntity.PERSON)
                PersonEditorRoute(people, entry.arguments?.getString("personId")?.let(UUID::fromString),
                    onCancel = {
                        navController.previousBackStackEntry?.savedStateHandle?.cancelCatalogRequest(CatalogEntity.PERSON, requestId)
                        navController.popBackStack()
                    }, onFinished = { result ->
                        navController.previousBackStackEntry?.savedStateHandle
                            ?.recordCatalogEditorResult(CatalogEntity.PERSON, requestId, result)
                        navController.popBackStack()
                        if (result is CatalogEditorResult.Deleted && navController.currentDestination?.route == "person_detail/{personId}") {
                            navController.popBackStack()
                        }
                    }, requestId = requestId)
            }
            composable("person_detail/{personId}", arguments = listOf(navArgument("personId") { type = NavType.StringType })) { entry ->
                val id = UUID.fromString(requireNotNull(entry.arguments?.getString("personId")))
                PersonDetailRoute(people, id, onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate("person?personId=$id") }, onEvent = ::openEvent)

            }
            composable("entry_share/{eventId}/{kind}", arguments = listOf(
                navArgument("eventId") { type = NavType.StringType },
                navArgument("kind") { type = NavType.StringType },
            )) { entry ->
                val request = remember(entry) { runCatching {
                    com.luma.lifeos.sharing.EntryShareRequest(
                        EventId.parse(requireNotNull(entry.arguments?.getString("eventId"))),
                        com.luma.lifeos.sharing.EntryShareKind.valueOf(requireNotNull(entry.arguments?.getString("kind")))
                    )
                }.getOrNull() }
                if (request != null) com.luma.lifeos.sharing.EntryShareRoute(
                    timeline, request, currentDay.zone,
                    onBack = { navController.popBackStack() },
                    lockGuard = lockSensitiveOperationGuard,
                )
                else androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(com.luma.lifeos.R.string.share_unavailable))
            }
            composable("event_detail/{eventId}", arguments = listOf(navArgument("eventId") { type = NavType.StringType })) { entry ->
                val id = EventId.parse(requireNotNull(entry.arguments?.getString("eventId")))
                EventDetailRoute(timeline, photos, id, currentDay.zone, onBack = { navController.popBackStack() },
                    onEdit = ::editEvent, onMemory = { navController.navigate("memory?eventId=$id") },
                    onShare = { kind -> navController.navigate("entry_share/$id/${kind.name}") },
                    photoDraftAccessRegistry = photoDraftAccessRegistry,
                    photoAccessEpoch = com.luma.lifeos.ui.photos.PhotoViewerAccessEpoch(
                        lockSnapshot.policy?.generation,
                        lockSnapshot.sessionGeneration,
                        lockSnapshot.loadStatus,
                    ))
            }
            composable("memory?eventId={eventId}&initialTime={initialTime}", arguments = listOf(
                navArgument("eventId") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("initialTime") { type = NavType.StringType; nullable = true; defaultValue = null },
            )) { entry ->
                MemoryEditorRoute(memories, entry.arguments?.getString("eventId")?.let(EventId::parse),
                    onCancel = { navController.popBackStack() },
                    onFinished = { result ->
                        cleanPhotos()
                        entry.savedStateHandle.recordEntryEditorResult(result)
                    }, people = people, onCreatePerson = {
                        entry.savedStateHandle.beginCatalogRequest(CatalogEntity.PERSON)
                        navController.navigate("person")
                    },
                        initialTimeMillis = entry.arguments?.getString("initialTime")?.toLongOrNull(),
                        places = places, onCreatePlace = {
                            entry.savedStateHandle.beginCatalogRequest(CatalogEntity.PLACE)
                            navController.navigate("place")
                        }, photos = photos, catalogResultHandle = entry.savedStateHandle,
                        photoDraftAccessRegistry = photoDraftAccessRegistry,
                        photoAccessEpoch = lockSnapshot.policy?.generation?.let { it to lockSnapshot.sessionGeneration },
                        onShare = entry.arguments?.getString("eventId")?.let { id -> { navController.navigate("entry_share/$id/MEMORY") } })
            }
            composable("journal_detail/{eventId}", arguments = listOf(navArgument("eventId") { type = NavType.StringType })) { entry ->
                val id = EventId.parse(requireNotNull(entry.arguments?.getString("eventId")))
                LaunchedEffect(id) {
                    navController.navigate("memory?eventId=$id") {
                        popUpTo(entry.destination.id) { inclusive = true }
                    }
                }
            }
            composable("journal?eventId={eventId}&initialTime={initialTime}", arguments = listOf(
                navArgument("eventId") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("initialTime") { type = NavType.StringType; nullable = true; defaultValue = null },
            )) { entry ->
                val eventId = entry.arguments?.getString("eventId")
                val initialTime = entry.arguments?.getString("initialTime")
                LaunchedEffect(eventId, initialTime) {
                    val target = if (eventId != null) "memory?eventId=$eventId"
                        else "memory" + (initialTime?.let { "?initialTime=$it" } ?: "")
                    navController.navigate(target) {
                        popUpTo(entry.destination.id) { inclusive = true }
                    }
                }
            }
            composable("mood?eventId={eventId}&initialTime={initialTime}", arguments = listOf(
                navArgument("eventId") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("initialTime") { type = NavType.StringType; nullable = true; defaultValue = null },
            )) { entry ->
                MoodEditorRoute(moods, entry.arguments?.getString("eventId")?.let(EventId::parse),
                    onCancel = { navController.popBackStack() },
                    onFinished = { result ->
                        cleanPhotos()
                        entry.savedStateHandle.recordEntryEditorResult(result)
                    }, people = people, onCreatePerson = {
                        entry.savedStateHandle.beginCatalogRequest(CatalogEntity.PERSON)
                        navController.navigate("person")
                    },
                        initialTimeMillis = entry.arguments?.getString("initialTime")?.toLongOrNull(),
                        places = places, onCreatePlace = {
                            entry.savedStateHandle.beginCatalogRequest(CatalogEntity.PLACE)
                            navController.navigate("place")
                        }, draftStore = resolvedMoodDraftStore, catalogResultHandle = entry.savedStateHandle,
                        onShare = entry.arguments?.getString("eventId")?.let { id -> { navController.navigate("entry_share/$id/MOOD") } })
            }
        }
        LaunchedEffect(widgetLaunch?.id, navController, focusState.runtime.loading,
            focusState.runtime.loadFailed, focusState.runtime.navigationGuarded,
            lockSnapshot.loadStatus, lockSnapshot.policy?.generation, lockSnapshot.grant) {
            val request = widgetLaunch ?: return@LaunchedEffect
            cancelActiveTourForInterruption()
            if (focusRuntime != null && (focusState.runtime.loading ||
                    (focusState.runtime.loadFailed && !focusState.runtime.emergencyExitConfirmed))) return@LaunchedEffect
            if (appLockCoordinator != null && lockSnapshot.loadStatus == LockLoadStatus.UNKNOWN) return@LaunchedEffect
            if (lockSnapshot.loadStatus == LockLoadStatus.ERROR) {
                widgetActionError = true
                pendingWidgetLaunchForUnlock = null
                onWidgetLaunchConsumed(request.id)
                return@LaunchedEffect
            }
            // The cold-start request waits here until NavHost has installed its graph.
            navController.currentBackStackEntryFlow.first()
            val pending = FocusPendingDestination.Widget(request.destination)
            val nextGuard = focusNavigationGuard.interceptIfGuarded(focusState.runtime, pending)
            if (nextGuard != null) {
                focusNavigationGuard = nextGuard
                onWidgetLaunchConsumed(request.id)
                return@LaunchedEffect
            }
            val isCreate = request.destination == WidgetDestination.QuickCapture ||
                request.destination is WidgetDestination.Capture ||
                request.destination == WidgetDestination.NewTask ||
                request.destination == WidgetDestination.NewHabit
            if (!isCreate) {
                val (browseRequest, destination) = lockRequestForWidget(request.destination)
                when (val decision = appLockCoordinator?.requestBrowse(browseRequest, destination)
                    ?: AccessDecision.Allow
                ) {
                    is AccessDecision.NeedUnlock -> {
                        pendingWidgetLaunchForUnlock = request.id
                        showAppLockUnlock()
                        return@LaunchedEffect
                    }
                    is AccessDecision.Deny -> {
                        pendingWidgetLaunchForUnlock = null
                        widgetActionError = true
                        onWidgetLaunchConsumed(request.id)
                        return@LaunchedEffect
                    }
                    AccessDecision.Allow -> pendingWidgetLaunchForUnlock = null
                }
            }
            routeWidgetDestination(request.destination)
            onWidgetLaunchConsumed(request.id)
        }
        LaunchedEffect(reminderLaunch?.token, navController, focusState.runtime.loading,
            focusState.runtime.loadFailed, focusState.runtime.navigationGuarded,
            lockSnapshot.loadStatus, lockSnapshot.policy?.generation, lockSnapshot.grant) {
            val request = reminderLaunch ?: return@LaunchedEffect
            cancelActiveTourForInterruption()
            if (focusRuntime != null && (focusState.runtime.loading ||
                    (focusState.runtime.loadFailed && !focusState.runtime.emergencyExitConfirmed))) return@LaunchedEffect
            if (appLockCoordinator != null && lockSnapshot.loadStatus == LockLoadStatus.UNKNOWN) return@LaunchedEffect
            if (lockSnapshot.loadStatus == LockLoadStatus.ERROR) {
                widgetActionError = true
                pendingReminderLaunchForUnlock = null
                onReminderLaunchConsumed()
                return@LaunchedEffect
            }
            navController.currentBackStackEntryFlow.first()
            val nextGuard = focusNavigationGuard.interceptIfGuarded(
                focusState.runtime,
                FocusPendingDestination.Reminder(request.kind, request.id.toString(), request.date.toString()),
            )
            if (nextGuard != null) {
                focusNavigationGuard = nextGuard
                onReminderLaunchConsumed()
                return@LaunchedEffect
            }
            val browse = lockRequestForReminder(request)
            if (browse != null) {
                when (val decision = appLockCoordinator?.requestBrowse(browse.first, browse.second)
                    ?: AccessDecision.Allow
                ) {
                    is AccessDecision.NeedUnlock -> {
                        pendingReminderLaunchForUnlock = request.token
                        showAppLockUnlock()
                        return@LaunchedEffect
                    }
                    is AccessDecision.Deny -> {
                        pendingReminderLaunchForUnlock = null
                        widgetActionError = true
                        onReminderLaunchConsumed()
                        return@LaunchedEffect
                    }
                    AccessDecision.Allow -> pendingReminderLaunchForUnlock = null
                }
            } else {
                onReminderLaunchConsumed()
                return@LaunchedEffect
            }
            when (request.kind) {
                "habit" -> navController.navigate("habit_detail/${request.id}/${request.date}")
                "task" -> if (todos != null) openTodoEditor(request.id)
            }
            onReminderLaunchConsumed()
        }
        LaunchedEffect(
            focusInvitationLaunch?.token,
            focusInvitationRepository,
            focusState.runtime.loading,
            focusState.runtime.loadFailed,
            lockSnapshot.loadStatus,
        ) {
            val request = focusInvitationLaunch ?: return@LaunchedEffect
            cancelActiveTourForInterruption()
            if (focusRuntime != null && (focusState.runtime.loading ||
                    (focusState.runtime.loadFailed && !focusState.runtime.emergencyExitConfirmed))) return@LaunchedEffect
            if (appLockCoordinator != null && lockSnapshot.loadStatus == LockLoadStatus.UNKNOWN) return@LaunchedEffect
            if (lockSnapshot.loadStatus == LockLoadStatus.ERROR) {
                onFocusInvitationLaunchConsumed()
                return@LaunchedEffect
            }
            val storedToken = focusInvitationRepository?.actionToken(request.slot)
            if (storedToken != request.token) {
                onFocusInvitationLaunchConsumed()
                return@LaunchedEffect
            }
            focusInvitationOpenToHandle = request
            navController.navigate(AppRoutes.FOCUS) { launchSingleTop = true }
            onFocusInvitationLaunchConsumed()
        }
        val explicitLaunchPending = widgetLaunch != null ||
            widgetAction != null || reminderLaunch != null || reminderAction != null ||
            focusInvitationLaunch != null || pendingWidgetAction != null ||
            pendingReminderAction != null || focusInvitationOpenToHandle != null
        val automaticTourLaunchReadiness = when {
            currentRoute == null || currentRoute == AppRoutes.APP_TOUR -> AppTourLaunchReadiness.Waiting
            currentRoute != AppRoutes.TODAY || explicitLaunchPending ||
                appLockUnlockVisible || focusNavigationGuard.pendingDestination != null ||
                appLockCoordinator?.pendingBrowseRequest() != null ||
                capturing || widgetQuickCapture || pendingCaptureResume != null ||
                pendingWidgetLaunchForUnlock != null || pendingReminderLaunchForUnlock != null ||
                widgetActionError -> AppTourLaunchReadiness.Abandoned
            lockPolicyInitializing ||
                (focusRuntime != null &&
                    (!focusState.runtime.initialized || focusState.runtime.loading) &&
                    !focusState.runtime.emergencyExitConfirmed) -> AppTourLaunchReadiness.Waiting
            appLockGateVisible || focusGateVisible || isFocusGuarded() ->
                AppTourLaunchReadiness.Abandoned
            else -> AppTourLaunchReadiness.Ready
        }
        val latestAutomaticTourLaunchReadiness =
            rememberUpdatedState(automaticTourLaunchReadiness)
        LaunchedEffect(
            automaticTourEntry?.requestId,
            automaticTourEntry?.shouldPresent,
            automaticTourEntry?.restoreValidationPending,
            appTourOverlayContent,
        ) {
            val offer = automaticTourEntry ?: return@LaunchedEffect
            if (appTourOverlayContent == null || offer.restoreValidationPending) return@LaunchedEffect
            if (!offer.shouldPresent) {
                val current = navController.currentBackStackEntry
                val owner = when (current?.destination?.route) {
                    AppRoutes.TODAY -> current
                    AppRoutes.APP_TOUR -> navController.previousBackStackEntry
                    else -> null
                }
                val restoredSession =
                    AppTourSession.decode(owner?.savedStateHandle?.get<String>(APP_TOUR_SESSION_KEY))
                if (owner?.destination?.route == AppRoutes.TODAY &&
                    restoredSession?.origin == AppTourEntryOrigin.AUTOMATIC
                ) {
                    owner.savedStateHandle[APP_TOUR_SESSION_KEY] = null
                }
                onAutomaticTourEntryConsumed(offer.requestId)
                return@LaunchedEffect
            }
            val readiness = withTimeoutOrNull(APP_TOUR_GATE_TIMEOUT_MILLIS) {
                snapshotFlow { latestAutomaticTourLaunchReadiness.value }
                    .first { it != AppTourLaunchReadiness.Waiting }
            }
            if (readiness != AppTourLaunchReadiness.Ready) {
                onAutomaticTourEntryConsumed(offer.requestId)
                return@LaunchedEffect
            }
            val owner = navController.currentBackStackEntry
            if (owner?.destination?.route != AppRoutes.TODAY) {
                onAutomaticTourEntryConsumed(offer.requestId)
                return@LaunchedEffect
            }
            val existingSession =
                AppTourSession.decode(owner.savedStateHandle.get<String>(APP_TOUR_SESSION_KEY))
            if (existingSession?.origin == AppTourEntryOrigin.SETTINGS) {
                onAutomaticTourEntryConsumed(offer.requestId)
                return@LaunchedEffect
            }
            val stepId = onPrepareAutomaticTourEntry(offer.requestId, offer.stepId)
            if (stepId == null) {
                if (existingSession?.origin == AppTourEntryOrigin.AUTOMATIC) {
                    owner.savedStateHandle[APP_TOUR_SESSION_KEY] = null
                }
                onAutomaticTourEntryConsumed(offer.requestId)
                return@LaunchedEffect
            }
            if (latestAutomaticTourLaunchReadiness.value != AppTourLaunchReadiness.Ready ||
                latestTourInterrupted.value ||
                navController.currentBackStackEntry?.id != owner.id ||
                owner.destination.route != AppRoutes.TODAY
            ) {
                onAutomaticTourEntryConsumed(offer.requestId)
                return@LaunchedEffect
            }
            owner.savedStateHandle[APP_TOUR_SESSION_KEY] = if (
                existingSession?.origin == AppTourEntryOrigin.AUTOMATIC
            ) {
                existingSession.copy(stepId = stepId).encode()
            } else {
                AppTourSession(
                    sessionId = UUID.randomUUID().toString(),
                    origin = AppTourEntryOrigin.AUTOMATIC,
                    stepId = stepId,
                ).encode()
            }
            onAutomaticTourEntryConsumed(offer.requestId)
        }
        TodoActionFeedbackHost(backStackEntry, todos, snackbarHostState, todoRestoreGeneration)
        BackupDepartureFeedbackHost(backStackEntry, snackbarHostState, BackupDepartureSession.id)
    }
    val tourOwnerEntryId = backStackEntry?.id
    if (tourOverlayVisible && activeTourSession != null && tourOwnerEntryId != null) {
        val capabilities = remember(todos, focusRuntime, calendar, reviews) {
            AppTourCapabilities(
                tasks = todos != null,
                habits = true,
                focus = focusRuntime != null,
                calendar = calendar != null && todos != null,
                moodCapture = true,
                memoryCapture = true,
                quickCapture = true,
                weeklyReview = reviews != null,
            )
        }
        val anchor = when (activeTourSession.stepId) {
            AppTourStepId.PLAN -> AppTourAnchor.TODAY_TAB
            AppTourStepId.CAPTURE -> when {
                capabilities.moodCapture -> AppTourAnchor.MOOD_CAPTURE
                capabilities.memoryCapture -> AppTourAnchor.MEMORY_CAPTURE
                else -> null
            }
            AppTourStepId.REVIEW -> AppTourAnchor.TIMELINE_TAB
        }
        val anchorMeasurement = anchor?.let(tourAnchorMeasurements::get)
            ?.takeIf { it.ownerEntryId == tourOwnerEntryId && it.coordinates.isAttached }
        appTourOverlayContent(
            activeTourSession.origin,
            activeTourSession.stepId,
            capabilities,
            renderTourActions(activeTourSession),
            anchorMeasurement?.bounds,
        )
    }
    val captureRecordDate = if (calendarCaptureDueDate != null) {
        LocalDate.parse(calendarCaptureDueDate).takeIf { it != currentDay.date }
    } else {
        selectedDate?.let(LocalDate::parse)?.takeIf { it != currentDay.date }
    }
    val browsedDate = captureRecordDate.takeUnless { widgetQuickCapture }
    if (capturing && !focusGateVisible) {
        QuickCaptureSheet(
            browsedDate = browsedDate,
            onDismiss = {
                capturing = false
                widgetQuickCapture = false
                calendarCaptureDueDate = null
            },
            onMood = { date -> openCapture("mood", date) },
            onJournal = { date -> openCapture("memory", date) },
            onMemory = { date -> openCapture("memory", date) },
            onTask = if (todos != null && calendarCaptureDueDate == null) ({
                capturing = false
                widgetQuickCapture = false
                calendarCaptureDueDate = null
                openTodoEditor()
            }) else null,
            onHabit = { date ->
                capturing = false
                widgetQuickCapture = false
                calendarCaptureDueDate = null
                if (wholeAppLockEnabled()) openRestrictedCapture() else openHabitsDate(date)
            },
            taskDueDate = calendarCaptureDueDate?.let(LocalDate::parse),
            onScheduledTask = if (todos != null && calendarCaptureDueDate != null) ({ date ->
                capturing = false
                widgetQuickCapture = false
                calendarCaptureDueDate = null
                openTodoEditor(dueDate = date)
            }) else null,
        )
    }
    if (focusGateVisible && focusViewModel != null) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            FocusRoute(
                viewModel = focusViewModel,
                focusRepository = focusRepository,
                focusProductRepository = focusProductRepository,
                preferences = focusPreferences,
                allowedFocusApps = allowedFocusApps,
                onOpenHistory = {
                    navController.navigate(AppRoutes.FOCUS_HISTORY.substringBefore('?'))
                },
                onOpenSettings = {
                    navController.navigate("settings_focus") { launchSingleTop = true }
                },
                hasPendingDestination = focusNavigationGuard.pendingDestination != null,
                onBack = {},
                onOpenPendingDestination = ::openPendingFocusDestination,
                invitationRepository = focusInvitationRepository,
                invitationOpenRequest = focusInvitationOpenToHandle,
                onInvitationOpenHandled = { focusInvitationOpenToHandle = null },
                onOpenTaskPicker = if (todos != null) ({
                    navController.navigate(AppRoutes.FOCUS_TASK_PICKER)
                }) else null,
                onRequestProtectedFocusUnlock = ::requestProtectedFocusUnlock,
                protectedFocusReadable = protectedFocusReadable,
                protectedTasksReadable = protectedTasksReadable,
            )
        }
    }
    if (appLockUnlockVisible && appLockCoordinator != null && lockCredentialService != null) {
        AppLockUnlockDialog(
            credentials = lockCredentialService,
            coordinator = appLockCoordinator,
            proofOnly = pendingCaptureResume != null,
            onSuccess = { proof ->
                appLockUnlockVisible = false
                val resume = pendingCaptureResume
                pendingCaptureResume = null
                resume?.invoke(proof)
                pendingWidgetAction?.let { pending ->
                    val unlocked = protectedActionDispatcher?.requiresUnlock(pending.ticket.section) == false
                    if (unlocked) showWidgetActionConfirmation = true else {
                        pendingWidgetAction = null
                        widgetActionError = true
                        onWidgetActionConsumed()
                    }
                }
                pendingReminderAction?.let { pending ->
                    val unlocked = protectedActionDispatcher?.requiresUnlock(pending.ticket.section) == false
                    if (unlocked) showReminderActionConfirmation = true else {
                        pendingReminderAction = null
                        widgetActionError = true
                        onReminderActionConsumed()
                    }
                }
            },
            onCancel = {
                appLockUnlockVisible = false
                if (pendingCaptureResume == null) {
                    appLockCoordinator.cancelPendingNavigation()
                    if (currentRoute == AppRoutes.MEMORIES && appLockGateVisible) {
                        if (!navController.popBackStack(AppRoutes.MORE, inclusive = false)) {
                            navController.navigate(AppRoutes.MORE) { launchSingleTop = true }
                        }
                    }
                }
                pendingCaptureResume = null
                pendingWidgetLaunchForUnlock?.let { id ->
                    if (widgetLaunch?.id == id) onWidgetLaunchConsumed(id)
                }
                pendingWidgetLaunchForUnlock = null
                pendingReminderLaunchForUnlock?.let { token ->
                    if (reminderLaunch?.token == token) onReminderLaunchConsumed()
                }
                pendingReminderLaunchForUnlock = null
                if (pendingWidgetAction != null) {
                    pendingWidgetAction = null
                    showWidgetActionConfirmation = false
                    onWidgetActionConsumed()
                }
                if (pendingReminderAction != null) {
                    pendingReminderAction = null
                    showReminderActionConfirmation = false
                    onReminderActionConsumed()
                }
            },
            onForgotPassword = {
                appLockUnlockVisible = false
                pendingCaptureResume = null
                appLockCoordinator.cancelPendingNavigation()
                pendingWidgetLaunchForUnlock?.let { id ->
                    if (widgetLaunch?.id == id) onWidgetLaunchConsumed(id)
                }
                pendingWidgetLaunchForUnlock = null
                pendingReminderLaunchForUnlock?.let { token ->
                    if (reminderLaunch?.token == token) onReminderLaunchConsumed()
                }
                pendingReminderLaunchForUnlock = null
                if (pendingWidgetAction != null) {
                    pendingWidgetAction = null
                    showWidgetActionConfirmation = false
                    onWidgetActionConsumed()
                }
                if (pendingReminderAction != null) {
                    pendingReminderAction = null
                    showReminderActionConfirmation = false
                    onReminderActionConsumed()
                }
                navController.navigate(AppRoutes.APP_LOCK_RECOVERY) { launchSingleTop = true }
            },
        )
    }
    val actionToConfirm = pendingWidgetAction
    if (showWidgetActionConfirmation && actionToConfirm != null) {
        LumaAlertDialog(
            onDismissRequest = {
                pendingWidgetAction = null
                showWidgetActionConfirmation = false
                appLockCoordinator?.cancelPendingNavigation()
                onWidgetActionConsumed()
            },
            title = { Text(stringResource(R.string.app_lock_action_confirm_title)) },
            text = { Text(stringResource(R.string.app_lock_action_confirm_body)) },
            confirmButton = {
                com.luma.lifeos.ui.common.LumaTextButton(onClick = {
                    val dispatcher = protectedActionDispatcher
                    val accepted = dispatcher != null && dispatcher.confirm(actionToConfirm.ticket) &&
                        dispatcher.consumeForDispatch(actionToConfirm.ticket)
                    if (accepted) enqueueWidgetAction(applicationContext, actionToConfirm.request)
                    else widgetActionError = true
                    pendingWidgetAction = null
                    showWidgetActionConfirmation = false
                    onWidgetActionConsumed()
                }) { Text(stringResource(R.string.app_lock_action_confirm)) }
            },
            dismissButton = {
                com.luma.lifeos.ui.common.LumaTextButton(onClick = {
                    pendingWidgetAction = null
                    showWidgetActionConfirmation = false
                    appLockCoordinator?.cancelPendingNavigation()
                    onWidgetActionConsumed()
                }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    val reminderActionToConfirm = pendingReminderAction
    if (showReminderActionConfirmation && reminderActionToConfirm != null) {
        LumaAlertDialog(
            onDismissRequest = {
                pendingReminderAction = null
                showReminderActionConfirmation = false
                appLockCoordinator?.cancelPendingNavigation()
                onReminderActionConsumed()
            },
            title = { Text(stringResource(R.string.app_lock_action_confirm_title)) },
            text = { Text(stringResource(R.string.app_lock_action_confirm_body)) },
            confirmButton = {
                com.luma.lifeos.ui.common.LumaTextButton(onClick = {
                    val dispatcher = protectedActionDispatcher
                    val accepted = dispatcher != null && dispatcher.confirm(reminderActionToConfirm.ticket) &&
                        dispatcher.consumeForDispatch(reminderActionToConfirm.ticket)
                    if (accepted) {
                        photoScope.launch {
                            if (!routeTaskReminderFamilyConfirmation(reminderActionToConfirm.request)) {
                                enqueueReminderAction(applicationContext, reminderActionToConfirm.request)
                            }
                        }
                    } else widgetActionError = true
                    pendingReminderAction = null
                    showReminderActionConfirmation = false
                    onReminderActionConsumed()
                }) { Text(stringResource(R.string.app_lock_action_confirm)) }
            },
            dismissButton = {
                com.luma.lifeos.ui.common.LumaTextButton(onClick = {
                    pendingReminderAction = null
                    showReminderActionConfirmation = false
                    appLockCoordinator?.cancelPendingNavigation()
                    onReminderActionConsumed()
                }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (widgetActionError) LumaAlertDialog(
        onDismissRequest = { widgetActionError = false },
        title = { Text(stringResource(R.string.app_lock_error_unavailable)) },
        text = { Text(stringResource(R.string.app_lock_error_unavailable)) },
        confirmButton = { com.luma.lifeos.ui.common.LumaTextButton(onClick = { widgetActionError = false }) {
            Text(stringResource(R.string.cancel))
        } },
    )
    }
    if (lockPolicyInitializing) {
        AppLockInitializationSurface()
    } else if (appLockGateVisible) {
        AppLockGate(
            canRequestUnlock = lockSnapshot.loadStatus == com.luma.lifeos.domain.lock.LockLoadStatus.READY,
            addNewEntryAvailable = restrictedCaptureService != null,
            appLockSettingsAvailable = lockCredentialService != null,
            focusEmergencyAvailable = currentRoute == AppRoutes.FOCUS && focusViewModel != null,
            focusEmergencyExitReady = focusState.emergencyPromptVisible,
            onUnlock = {
                val existingRequest = appLockCoordinator?.pendingBrowseRequest()
                val decision = if (existingRequest != null) AccessDecision.NeedUnlock(
                    existingRequest.requiredSections,
                    lockSnapshot.policy?.coverage == com.luma.lifeos.domain.lock.LockCoverage.WHOLE_APP,
                ) else appLockCoordinator?.requestBrowse(lockRequest, lockPendingDestination(currentRoute, backStackEntry))
                if (decision is AccessDecision.NeedUnlock ||
                    (decision is AccessDecision.Deny && decision.reason == com.luma.lifeos.domain.lock.AccessDenial.FRESH_AUTHENTICATION_REQUIRED)
                ) showAppLockUnlock()
            },
            onAddNewEntry = { openRestrictedCapture() },
            onAppLockSettings = {
                cancelActiveTourForInterruption()
                navController.navigate(AppRoutes.APP_LOCK_SETTINGS) { launchSingleTop = true }
            },
            onRequestFocusEmergencyExit = { focusViewModel?.requestEmergencyExit() },
            onConfirmFocusEmergencyExit = {
                focusViewModel?.confirmEmergencyExit()
                appLockCoordinator?.cancelPendingNavigation()
                navController.navigate(AppRoutes.MORE) {
                    popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
                    launchSingleTop = true
                }
            },
            onCancelFocusEmergencyExit = { focusViewModel?.dismissEmergencyExit() },
        )
    }
}

private fun appLockBrowseContext(
    route: String?,
    entry: NavBackStackEntry?,
    previousRoute: String?,
    previousContext: LockBrowseContext?,
    classifiedEventSections: Set<LockSection>?,
    restrictedCapture: Boolean,
    focusTaskOrigin: Boolean = false,
): LockBrowseContext {
    val destination = route ?: AppRoutes.TODAY
    val eventId = entry?.arguments?.getString("eventId")
    val taskId = entry?.arguments?.getString("taskId")
    val habitId = entry?.arguments?.getString("habitId")
    val sections = when (destination) {
        AppRoutes.CALENDAR -> emptySet()
        AppRoutes.HABITS, "habit_editor?habitId={habitId}", "habit_detail/{habitId}/{date}?logId={logId}" ->
            setOf(LockSection.HABITS)
        AppRoutes.TASKS, AppRoutes.TASK_EDITOR -> setOf(LockSection.TASKS)
        AppRoutes.MEMORIES -> setOf(LockSection.MEMORIES)
        AppRoutes.FOCUS_TASK_PICKER -> setOf(LockSection.TASKS, LockSection.FOCUS)
        AppRoutes.FOCUS -> if (focusTaskOrigin) setOf(LockSection.TASKS, LockSection.FOCUS)
            else setOf(LockSection.FOCUS)
        AppRoutes.FOCUS_HISTORY, "settings_focus" -> setOf(LockSection.FOCUS)
        AppRoutes.PEOPLE, "places" -> emptySet()
        "person?personId={personId}", "person_detail/{personId}" -> setOf(LockSection.PEOPLE)
        "place?placeId={placeId}" -> emptySet()
        "place_detail/{placeId}" -> emptySet()
        "event_detail/{eventId}", "journal_detail/{eventId}",
        "memory?eventId={eventId}&initialTime={initialTime}",
        "journal?eventId={eventId}&initialTime={initialTime}",
        "mood?eventId={eventId}&initialTime={initialTime}", "entry_share/{eventId}/{kind}" -> LockSection.entries.toSet()
        else -> if (destination.startsWith("review_sources") || destination.startsWith("review_usage") ||
            destination == "settings_backup" || destination == "privacy"
        ) if (destination.startsWith("review_usage")) setOf(LockSection.HEALTH_USAGE) else emptySet() else emptySet()
    }.let { routeSections ->
        when {
            destination in setOf(
                "event_detail/{eventId}", "journal_detail/{eventId}",
                "memory?eventId={eventId}&initialTime={initialTime}",
                "journal?eventId={eventId}&initialTime={initialTime}",
                "mood?eventId={eventId}&initialTime={initialTime}",
            ) -> classifiedEventSections ?: LockSection.entries.toSet()
            destination in setOf(AppRoutes.TODAY, AppRoutes.TIMELINE) -> emptySet()
            destination == AppRoutes.MORE -> emptySet()
            else -> routeSections
        }
    }
    val nestedContent = destination in setOf(
        "memory?eventId={eventId}&initialTime={initialTime}", "journal_detail/{eventId}",
        "journal?eventId={eventId}&initialTime={initialTime}", "event_detail/{eventId}",
        "mood?eventId={eventId}&initialTime={initialTime}", AppRoutes.TASK_EDITOR, AppRoutes.FOCUS_TASK_PICKER,
        "habit_editor?habitId={habitId}", "habit_detail/{habitId}/{date}?logId={logId}",
        "person?personId={personId}", "person_detail/{personId}",
        "place?placeId={placeId}", "place_detail/{placeId}", AppRoutes.FOCUS_HISTORY,
        "entry_share/{eventId}/{kind}",
    )
    val isReviewSubroute = destination.startsWith("review_sources") || destination.startsWith("review_usage")
    val inheritedTopLevel = when (previousRoute) {
        AppRoutes.TODAY, AppRoutes.TIMELINE, AppRoutes.CALENDAR, AppRoutes.REVIEW, AppRoutes.MORE,
        AppRoutes.PEOPLE, AppRoutes.MEMORIES -> previousRoute
        else -> if (previousRoute?.startsWith("review_sources") == true || previousRoute?.startsWith("review_usage") == true) {
            AppRoutes.REVIEW
        } else previousContext?.topLevelDestination
    }
    val topLevel = if ((nestedContent || isReviewSubroute) && inheritedTopLevel != null) inheritedTopLevel else when (destination) {
        "memory?eventId={eventId}&initialTime={initialTime}", "journal_detail/{eventId}",
        "journal?eventId={eventId}&initialTime={initialTime}", "event_detail/{eventId}",
        "mood?eventId={eventId}&initialTime={initialTime}", "entry_share/{eventId}/{kind}" -> "entries"
        "habit_editor?habitId={habitId}", "habit_detail/{habitId}/{date}?logId={logId}" -> AppRoutes.HABITS
        AppRoutes.TASK_EDITOR -> AppRoutes.TASKS
        AppRoutes.FOCUS_HISTORY, AppRoutes.FOCUS_TASK_PICKER -> AppRoutes.FOCUS
        "person?personId={personId}", "person_detail/{personId}" -> AppRoutes.PEOPLE
        else -> destination
    }
    val scope = when (topLevel) {
        "entries" -> "entry:${eventId ?: "new"}"
        AppRoutes.TASKS -> "task:${taskId ?: "list"}"
        AppRoutes.HABITS -> "habit:${habitId ?: "list"}"
        AppRoutes.PEOPLE -> "people:${entry?.arguments?.getString("personId") ?: "list"}"
        AppRoutes.MEMORIES -> "memories"
        else -> topLevel
    }
    return LockBrowseContext(
        topLevelDestination = topLevel,
        authorizationScopeId = scope,
        requiredSections = sections,
        isSettings = destination.startsWith("settings") || destination in setOf(
            "privacy", AppRoutes.APP_LOCK_SETTINGS, AppRoutes.APP_LOCK_RECOVERY,
        ),
        isRestrictedCapture = restrictedCapture || destination == AppRoutes.RESTRICTED_CAPTURE || (destination in setOf(
            "memory?eventId={eventId}&initialTime={initialTime}",
            "journal?eventId={eventId}&initialTime={initialTime}",
            "mood?eventId={eventId}&initialTime={initialTime}",
        ) && eventId == null),
    )
}

private fun lockPendingDestination(route: String?, entry: NavBackStackEntry?): LockPendingDestination? = when (route) {
    AppRoutes.TODAY, AppRoutes.TIMELINE, AppRoutes.CALENDAR, AppRoutes.REVIEW, AppRoutes.MORE ->
        LockPendingDestination.Primary(requireNotNull(route))
    AppRoutes.MEMORIES -> LockPendingDestination.MemoryLibrary
    "search" -> LockPendingDestination.Search
    AppRoutes.PEOPLE -> LockPendingDestination.People
    "person_detail/{personId}" -> entry?.arguments?.getString("personId")
        ?.let { LockPendingDestination.PersonDetail(it) }
    "person?personId={personId}" -> LockPendingDestination.People
    "place_detail/{placeId}" -> entry?.arguments?.getString("placeId")
        ?.let { LockPendingDestination.PlaceDetail(it) }
    "places", "place?placeId={placeId}" -> null
    AppRoutes.HABITS -> LockPendingDestination.Habits
    AppRoutes.TASKS -> LockPendingDestination.Tasks
    "event_detail/{eventId}", "journal_detail/{eventId}" ->
        entry?.arguments?.getString("eventId")?.let { LockPendingDestination.EventDetail(it) }
    "memory?eventId={eventId}&initialTime={initialTime}" -> LockPendingDestination.EventEditor(
        entry?.arguments?.getString("eventId"), EventEditorKind.MEMORY,
    )
    "journal?eventId={eventId}&initialTime={initialTime}" -> LockPendingDestination.EventEditor(
        entry?.arguments?.getString("eventId"), EventEditorKind.MEMORY,
    )
    "mood?eventId={eventId}&initialTime={initialTime}" -> LockPendingDestination.EventEditor(
        entry?.arguments?.getString("eventId"), EventEditorKind.MOOD,
    )
    AppRoutes.TASK_EDITOR -> LockPendingDestination.TaskEditor(entry?.arguments?.getString("taskId"))
    "habit_detail/{habitId}/{date}?logId={logId}" -> {
        val args = entry?.arguments
        val habitId = args?.getString("habitId")
        val date = args?.getString("date")
        if (habitId != null && date != null) LockPendingDestination.HabitDetail(habitId, date) else null
    }
    AppRoutes.FOCUS_HISTORY -> LockPendingDestination.FocusHistory(requireNotNull(route))
    else -> null
}

private fun appLockOperation(route: String?): LockOperation = LockOperation.READ

private fun lockRequestForWidget(
    destination: WidgetDestination,
): Pair<LockRequest, LockPendingDestination> {
    val pending = when (destination) {
        WidgetDestination.Today -> LockPendingDestination.Primary(AppRoutes.TODAY)
        WidgetDestination.QuickCapture -> LockPendingDestination.CaptureMenu
        is WidgetDestination.Capture -> LockPendingDestination.EventEditor(
            eventId = null,
            kind = when (destination.kind) {
                CaptureKind.MEMORY -> EventEditorKind.MEMORY
                CaptureKind.JOURNAL -> EventEditorKind.MEMORY
                CaptureKind.MOOD -> EventEditorKind.MOOD
            },
        )
        WidgetDestination.Habits -> LockPendingDestination.Habits
        is WidgetDestination.HabitDetail -> LockPendingDestination.HabitDetail(
            destination.id.toString(), destination.date.toString(),
        )
        WidgetDestination.Tasks -> LockPendingDestination.Tasks
        is WidgetDestination.Task -> LockPendingDestination.TaskEditor(destination.id.toString())
        WidgetDestination.NewHabit -> LockPendingDestination.NewHabit
        WidgetDestination.NewTask -> LockPendingDestination.NewTask
    }
    val sections = when (destination) {
        WidgetDestination.Today -> emptySet()
        WidgetDestination.QuickCapture, is WidgetDestination.Capture -> LockSection.entries.toSet()
        WidgetDestination.Habits, is WidgetDestination.HabitDetail, WidgetDestination.NewHabit -> setOf(LockSection.HABITS)
        WidgetDestination.Tasks, is WidgetDestination.Task, WidgetDestination.NewTask -> setOf(LockSection.TASKS)
    }
    return lockBrowseRequest(sections) to pending
}

private fun lockRequestForReminder(request: ReminderOpenRequest): Pair<LockRequest, LockPendingDestination>? {
    val (section, destination) = when (request.kind) {
        "habit" -> LockSection.HABITS to LockPendingDestination.HabitDetail(
            request.id.toString(), request.date.toString(),
        )
        "task" -> LockSection.TASKS to LockPendingDestination.TaskEditor(request.id.toString())
        else -> return null
    }
    return lockBrowseRequest(setOf(section)) to destination
}

private fun lockBrowseRequest(sections: Set<LockSection>) = LockRequest(
    operation = LockOperation.READ,
    requiredSections = sections,
    contentClassification = if (sections.isEmpty()) LockContentClassification.KNOWN_UNPROTECTED
    else LockContentClassification.CLASSIFIED,
)

private fun captureInitialTimeMillis(date: LocalDate, zone: ZoneId): Long {
    val now = Instant.now()
    return date.atTime(now.atZone(zone).toLocalTime()).atZone(zone).toInstant().toEpochMilli()
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
