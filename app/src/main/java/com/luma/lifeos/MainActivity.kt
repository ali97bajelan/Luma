package com.luma.lifeos

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luma.lifeos.ui.LifeOsApp
import com.luma.lifeos.ui.theme.LifeOsTheme
import com.luma.lifeos.ui.theme.readAppTheme
import com.luma.lifeos.ui.theme.resolveDarkTheme
import com.luma.lifeos.widget.WidgetIntents
import com.luma.lifeos.widget.WidgetLaunchViewModel
import com.luma.lifeos.widget.WidgetRefreshCoordinator
import com.luma.lifeos.widget.WidgetActionRequest
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.luma.lifeos.reminders.ReminderOpenRequest
import com.luma.lifeos.reminders.ReminderPreferences
import com.luma.lifeos.reminders.reminderOpenRequest
import com.luma.lifeos.reminders.ReminderActionRequest
import com.luma.lifeos.reminders.FocusInvitationOpenRequest
import com.luma.lifeos.reminders.focusInvitationOpenRequest
import com.luma.lifeos.reminders.reminderActionRequest
import com.luma.lifeos.reminders.enqueueReminderReconciliation
import com.luma.lifeos.tour.AppTourLaunchViewModel
import com.luma.lifeos.ui.tour.AppTourOverlay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var widgetLaunches: WidgetLaunchViewModel
    private lateinit var appTourLaunch: AppTourLaunchViewModel
    private var reminderLaunch by mutableStateOf<ReminderOpenRequest?>(null)
    private var reminderAction by mutableStateOf<ReminderActionRequest?>(null)
    private var focusInvitationLaunch by mutableStateOf<FocusInvitationOpenRequest?>(null)
    private var widgetAction by mutableStateOf<WidgetActionRequest?>(null)

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.luma.lifeos.language.AppLanguages.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val darkTheme = readAppTheme(getSharedPreferences("app_theme", MODE_PRIVATE))
            .resolveDarkTheme(
                systemIsDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES,
            )
        setTheme(if (darkTheme) R.style.Theme_PersonalLifeOS_Dark else R.style.Theme_PersonalLifeOS_Light)
        super.onCreate(savedInstanceState)
        widgetLaunches = ViewModelProvider(this)[WidgetLaunchViewModel::class.java]
        appTourLaunch = ViewModelProvider(this)[AppTourLaunchViewModel::class.java]
        if (savedInstanceState == null) {
            var hasExplicitRequest = enqueueWidgetLaunch(intent)
            reminderAction = reminderActionRequest(intent)
            reminderLaunch = if (reminderAction == null) reminderOpenRequest(intent) else null
            focusInvitationLaunch = focusInvitationOpenRequest(intent)
            widgetAction = WidgetIntents.decodePendingMutation(intent)
            hasExplicitRequest = hasExplicitRequest ||
                reminderAction != null || reminderLaunch != null ||
                focusInvitationLaunch != null || widgetAction != null

            if (intent.isOrdinaryLauncherEntry() && !hasExplicitRequest) {
                appTourLaunch.onOrdinaryLauncherStart()
            } else {
                appTourLaunch.onExplicitLaunch()
            }
        } else if (intent.isOrdinaryLauncherEntry()) {
            appTourLaunch.onOrdinaryLauncherStart(restoredTask = true)
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(
                0xE6FFFFFF.toInt(),
                0x801B1B1B.toInt(),
            ) { darkTheme },
        )
        val luma = application as LumaApplication
        val storage = luma.storage
        setContent {
            val widgetLaunch = widgetLaunches.pending.collectAsStateWithLifecycle().value
            val automaticTourEntry = appTourLaunch.automaticEntry.collectAsStateWithLifecycle().value
            LifeOsTheme {
                LifeOsApp(
                    luma.protectedLifeEvents,
                    luma.protectedMoods,
                    luma.protectedJournals,
                    luma.protectedMemories,
                    luma.protectedPeople,
                    luma.protectedPlaces,
                    luma.protectedPhotos,
                    luma.protectedTimeline,
                    luma.protectedUsage,
                    luma.protectedSummaries,
                    luma.health,
                    luma.protectedSearch,
                    luma.protectedReviews,
                    storage.backup,
                    luma.appDataReset,
                    luma.protectedHabits,
                    luma.protectedTodos,
                    widgetStore = storage.widgets,
                    moodDraftStore = luma.moodDraftStore,
                    calendar = luma.protectedCalendar,
                    habitReminders = storage.habitReminders,
                    reminderPreferences = ReminderPreferences(this@MainActivity),
                    focusInvitationRepository = storage.focusInvitations,
                    focusInvitationLaunch = focusInvitationLaunch,
                    onFocusInvitationLaunchConsumed = { focusInvitationLaunch = null },
                    focusRuntime = luma.focusRuntime,
                    focusRepository = luma.protectedFocusRepository,
                    focusProductRepository = luma.protectedFocusProductRepository,
                    focusPreferences = luma.focusPreferences,
                    allowedFocusApps = luma.allowedFocusApps,
                    appLockCoordinator = luma.appLockCoordinator,
                    protectedContentGateway = luma.protectedContentGateway,
                    photoDraftAccessRegistry = luma.photoDraftAccessRegistry,
                    restrictedCaptureService = luma.restrictedCaptureService,
                    lockCredentialService = luma.lockCredentialService,
                    lockSensitiveOperationGuard = luma.lockSensitiveOperationGuard,
                    onForgottenLockResetConfirmed = {
                        lifecycleScope.launch {
                            runCatching {
                                luma.lockSensitiveOperationGuard.invalidateAll()
                                luma.appDataReset.requestReset()
                            }
                        }
                    },
                    widgetLaunch = widgetLaunch,
                    onWidgetLaunchConsumed = widgetLaunches::acknowledge,
                    widgetAction = widgetAction,
                    onWidgetActionConsumed = { widgetAction = null },
                    reminderLaunch = reminderLaunch,
                    onReminderLaunchConsumed = { reminderLaunch = null },
                    reminderAction = reminderAction,
                    onReminderActionConsumed = { reminderAction = null },
                    automaticTourEntry = automaticTourEntry,
                    onAutomaticTourEntryConsumed = appTourLaunch::consumeAutomaticEntry,
                    onPrepareAutomaticTourEntry = appTourLaunch::prepareAutomaticEntry,
                    onAdvanceAutomaticTour = appTourLaunch::advanceAutomaticTour,
                    onSkipAutomaticTour = appTourLaunch::skipAutomaticTour,
                    onCompleteAutomaticTour = appTourLaunch::completeAutomaticTour,
                    appTourOverlayContent = { origin, stepId, capabilities, actions, anchorBounds ->
                        AppTourOverlay(origin, stepId, capabilities, actions, anchorBounds)
                    },
                )
            }
        }
    }

    public override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        var hasExplicitRequest = enqueueWidgetLaunch(intent)
        reminderAction = reminderActionRequest(intent)
        reminderLaunch = if (reminderAction == null) reminderOpenRequest(intent) else null
        focusInvitationLaunch = focusInvitationOpenRequest(intent)
        widgetAction = WidgetIntents.decodePendingMutation(intent)
        hasExplicitRequest = hasExplicitRequest ||
            reminderAction != null || reminderLaunch != null ||
            focusInvitationLaunch != null || widgetAction != null

        if (intent.isOrdinaryLauncherEntry() && !hasExplicitRequest) {
            appTourLaunch.onOrdinaryLauncherStart()
        } else {
            appTourLaunch.onExplicitLaunch()
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        if (::appTourLaunch.isInitialized) appTourLaunch.onUserInteraction()
    }

    override fun onStart() {
        super.onStart()
        WidgetRefreshCoordinator.request(this)
        WidgetRefreshCoordinator.refreshQuickCapture(this)
        enqueueReminderReconciliation(this)
    }

    override fun onPause() {
        val app = application as? LumaApplication
        val lockSnapshot = app?.appLockCoordinator?.snapshot?.value
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU &&
            (lockSnapshot == null || lockSnapshot.loadStatus != com.luma.lifeos.domain.lock.LockLoadStatus.READY ||
                lockSnapshot.policy?.enabled == true)
        ) {
            // API 28–32 have no Recents-only screenshot switch. Protect the task snapshot on pause.
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
        super.onPause()
    }

    private fun enqueueWidgetLaunch(intent: Intent): Boolean {
        val destination = WidgetIntents.decode(intent) ?: return false
        widgetLaunches.enqueue(destination)
        return true
    }

    private fun Intent.isOrdinaryLauncherEntry(): Boolean =
        action == Intent.ACTION_MAIN && hasCategory(Intent.CATEGORY_LAUNCHER)
}
