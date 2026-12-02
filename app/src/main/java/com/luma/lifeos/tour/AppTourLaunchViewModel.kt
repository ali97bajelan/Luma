package com.luma.lifeos.tour

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Resolves only explicit launcher entries. The 250 ms waiter is independent from the local storage
 * worker, so a slow read falls back to normal navigation and can never publish a late tour offer.
 */
internal class AppTourLaunchViewModel(application: Application) : AndroidViewModel(application) {
    val stateRepository = AppTourStateRepository(AndroidAppTourStateStorage(application))

    private val mutableAutomaticEntry = MutableStateFlow<AppTourAutomaticEntry?>(null)
    val automaticEntry: StateFlow<AppTourAutomaticEntry?> = mutableAutomaticEntry.asStateFlow()

    @Volatile
    private var launchGeneration = 0L

    fun onOrdinaryLauncherStart(restoredTask: Boolean = false) {
        val generation = synchronized(this) {
            launchGeneration += 1L
            launchGeneration
        }
        mutableAutomaticEntry.value = if (restoredTask) {
            AppTourAutomaticEntry(
                requestId = generation,
                stepId = AppTourStepId.PLAN,
                restoreValidationPending = true,
                holdRestoredSessionUntilConsumed = true,
            )
        } else {
            null
        }

        viewModelScope.launch {
            val result = CompletableDeferred<AppTourLaunchDecision>()
            viewModelScope.launch(Dispatchers.IO) {
                val history = packageInstallHistory()
                val decision = try {
                    stateRepository.resolveLauncherEligibility(history)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    AppTourLaunchDecision.StorageUnavailable
                }
                result.complete(decision)
            }

            val decision = withTimeoutOrNull(ELIGIBILITY_DEADLINE_MILLIS) { result.await() }
            if (launchGeneration != generation) return@launch
            if (decision == null) {
                if (restoredTask) {
                    mutableAutomaticEntry.value = AppTourAutomaticEntry(
                        requestId = generation,
                        stepId = AppTourStepId.PLAN,
                        shouldPresent = false,
                        holdRestoredSessionUntilConsumed = true,
                    )
                }
                return@launch
            }
            val automatic = decision as? AppTourLaunchDecision.Automatic
            if (automatic == null) {
                if (restoredTask) {
                    mutableAutomaticEntry.value = AppTourAutomaticEntry(
                        requestId = generation,
                        stepId = AppTourStepId.PLAN,
                        shouldPresent = false,
                        holdRestoredSessionUntilConsumed = true,
                    )
                }
                return@launch
            }
            mutableAutomaticEntry.value = AppTourAutomaticEntry(
                requestId = generation,
                stepId = automatic.stepId,
                holdRestoredSessionUntilConsumed = restoredTask,
            )
        }
    }

    /** Explicit widget, reminder, Focus, or other Activity launches displace a pending offer. */
    fun onExplicitLaunch() {
        synchronized(this) { launchGeneration += 1L }
        mutableAutomaticEntry.value = null
    }

    /** A user action on Today wins over an eligibility result that has not reached the shell yet. */
    fun onUserInteraction() = onExplicitLaunch()

    suspend fun prepareAutomaticEntry(
        requestId: Long,
        requestedStep: AppTourStepId,
    ): AppTourStepId? {
        if (mutableAutomaticEntry.value?.requestId != requestId) return null
        val saved = stateRepository.state.value ?: return null
        if (saved.eligibility != AppTourInstallEligibility.AUTOMATIC) return null

        val step = when (val progress = saved.progress) {
            AppTourProgress.NotStarted -> {
                if (requestedStep != AppTourStepId.PLAN) return null
                val result = stateRepository.startAutomaticTour()
                if (result !is AppTourTransitionResult.Applied) return null
                AppTourStepId.PLAN
            }
            is AppTourProgress.InProgress -> progress.stepId
            AppTourProgress.Skipped,
            AppTourProgress.Completed -> return null
        }
        return step.takeIf { mutableAutomaticEntry.value?.requestId == requestId }
    }

    suspend fun advanceAutomaticTour(backwards: Boolean): AppTourStepId? {
        val transition = if (backwards) {
            stateRepository.backAutomaticTour()
        } else {
            stateRepository.continueAutomaticTour()
        }
        val applied = transition as? AppTourTransitionResult.Applied ?: return null
        return (applied.state.progress as? AppTourProgress.InProgress)?.stepId
    }

    suspend fun skipAutomaticTour(): Boolean =
        stateRepository.skipAutomaticTour() is AppTourTransitionResult.Applied

    suspend fun completeAutomaticTour(): Boolean =
        stateRepository.completeAutomaticTour() is AppTourTransitionResult.Applied

    fun consumeAutomaticEntry(requestId: Long) {
        if (mutableAutomaticEntry.value?.requestId == requestId) {
            mutableAutomaticEntry.value = null
        }
    }

    @Suppress("DEPRECATION")
    private fun packageInstallHistory(): PackageInstallHistory {
        val context = getApplication<Application>()
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            PackageInstallHistory(
                firstInstallTimeMillis = packageInfo.firstInstallTime,
                lastUpdateTimeMillis = packageInfo.lastUpdateTime,
            )
        } catch (_: Exception) {
            PackageInstallHistory(firstInstallTimeMillis = null, lastUpdateTimeMillis = null)
        }
    }

    private companion object {
        const val ELIGIBILITY_DEADLINE_MILLIS = 250L
    }
}
