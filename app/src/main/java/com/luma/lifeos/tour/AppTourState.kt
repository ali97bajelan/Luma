package com.luma.lifeos.tour

import android.annotation.SuppressLint
import android.content.Context
import androidx.annotation.WorkerThread
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.concurrent.Executors
import kotlin.coroutines.CoroutineContext

enum class AppTourStepId(val storageId: String) {
    PLAN("plan"),
    CAPTURE("capture"),
    REVIEW("review");

    internal fun next(): AppTourStepId? = when (this) {
        PLAN -> CAPTURE
        CAPTURE -> REVIEW
        REVIEW -> null
    }

    internal fun previous(): AppTourStepId? = when (this) {
        PLAN -> null
        CAPTURE -> PLAN
        REVIEW -> CAPTURE
    }

    internal companion object {
        fun fromStorageId(value: String): AppTourStepId? =
            entries.firstOrNull { it.storageId == value }
    }
}

internal enum class AppTourInstallEligibility(val storageId: String) {
    UNDECIDED("undecided"),
    AUTOMATIC("automatic"),
    SETTINGS_ONLY("settings_only");

    internal companion object {
        fun fromStorageId(value: String): AppTourInstallEligibility? =
            entries.firstOrNull { it.storageId == value }
    }
}

internal sealed interface AppTourProgress {
    data object NotStarted : AppTourProgress
    data class InProgress(val stepId: AppTourStepId) : AppTourProgress
    data object Skipped : AppTourProgress
    data object Completed : AppTourProgress
}

/** Durable automatic-entry state. Settings replay never changes this record. */
internal data class AppTourState(
    val eligibility: AppTourInstallEligibility = AppTourInstallEligibility.UNDECIDED,
    val progress: AppTourProgress = AppTourProgress.NotStarted,
) {
    init {
        require(
            (eligibility == AppTourInstallEligibility.AUTOMATIC) ||
                (progress == AppTourProgress.NotStarted),
        ) { "Only an automatically eligible installation can have automatic progress." }
    }
}

internal data class PackageInstallHistory(
    val firstInstallTimeMillis: Long?,
    val lastUpdateTimeMillis: Long?,
) {
    /** Conservative signal: missing, zero, or changed timestamps are never treated as fresh. */
    fun indicatesFreshInstall(): Boolean =
        firstInstallTimeMillis != null &&
            lastUpdateTimeMillis != null &&
            firstInstallTimeMillis > 0L &&
            firstInstallTimeMillis == lastUpdateTimeMillis
}

internal sealed interface AppTourLaunchDecision {
    data class Automatic(val stepId: AppTourStepId) : AppTourLaunchDecision
    data object SettingsReplayOnly : AppTourLaunchDecision
    data object NormalNavigation : AppTourLaunchDecision
    data object StorageUnavailable : AppTourLaunchDecision
}

internal enum class AppTourTransitionAction {
    StartAutomatic,
    Continue,
    Back,
    Skip,
    Complete,
}

internal enum class AppTourDurability {
    Persisted,
    MemoryOnly,
}

internal sealed interface AppTourTransitionResult {
    data class Applied(
        val state: AppTourState,
        val durability: AppTourDurability,
    ) : AppTourTransitionResult

    data class Rejected(val state: AppTourState) : AppTourTransitionResult
    data object StorageUnavailable : AppTourTransitionResult
}

internal interface AppTourStateStorage {
    /** Synchronous storage calls are invoked on the repository's worker dispatcher. */
    @WorkerThread
    fun read(): String?

    /** Atomically replaces the complete versioned state record or throws on failure. */
    @WorkerThread
    fun write(encodedState: String)
}

/**
 * Persists the install's tour decision separately from exported Luma records.
 *
 * The app disables Android cloud backup and device transfer, and its portable backup uses a
 * fixed database/photo allowlist, so this preference follows the destination installation.
 */
@SuppressLint("ApplySharedPref")
internal class AndroidAppTourStateStorage(context: Context) : AppTourStateStorage {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    @WorkerThread
    override fun read(): String? = preferences.getString(STATE_KEY, null)

    @WorkerThread
    override fun write(encodedState: String) {
        val saved = preferences.edit().putString(STATE_KEY, encodedState).commit()
        if (!saved) throw IOException("The app tour state could not be committed.")
    }

    private companion object {
        const val PREFERENCES_NAME = "app_tour_state"
        const val STATE_KEY = "state_v1"
    }
}

internal object AppTourStateCodec {
    private const val VERSION = "v1"

    fun encode(state: AppTourState): String {
        val progressId = when (val progress = state.progress) {
            AppTourProgress.NotStarted -> "not_started"
            is AppTourProgress.InProgress -> progress.stepId.storageId
            AppTourProgress.Skipped -> "skipped"
            AppTourProgress.Completed -> "completed"
        }
        return "$VERSION:${state.eligibility.storageId}:$progressId"
    }

    /** Unknown versions, tokens, and inconsistent combinations fail closed to Settings replay. */
    fun decode(value: String): AppTourState? {
        val tokens = value.split(':')
        if (tokens.size != 3 || tokens[0] != VERSION) return null
        val eligibility = AppTourInstallEligibility.fromStorageId(tokens[1]) ?: return null
        val progress = when (tokens[2]) {
            "not_started" -> AppTourProgress.NotStarted
            "skipped" -> AppTourProgress.Skipped
            "completed" -> AppTourProgress.Completed
            else -> AppTourStepId.fromStorageId(tokens[2])
                ?.let { AppTourProgress.InProgress(it) }
                ?: return null
        }
        return runCatching { AppTourState(eligibility, progress) }.getOrNull()
    }
}

/**
 * Application-scoped local eligibility and ordered automatic-tour state.
 *
 * Memory changes are published before persistence starts. Writes are serialized and always select
 * the latest state, so an older delayed step write cannot be the final write after Skip/Complete.
 * Callers should create one repository for the application process and invoke its suspend methods
 * from any dispatcher. Reads use [ioDispatcher]; a single worker serializes durable writes.
 */
internal class AppTourStateRepository(
    private val storage: AppTourStateStorage,
    private val ioDispatcher: CoroutineContext = Dispatchers.IO,
    private val writeTimeoutMillis: Long = DEFAULT_WRITE_TIMEOUT_MILLIS,
) {
    init {
        require(writeTimeoutMillis > 0L)
    }

    private val loadMutex = Mutex()
    private val writeMutex = Mutex()
    private val writeExecutor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "luma-tour-state-writer").apply { isDaemon = true }
    }
    private val memoryLock = Any()
    private val mutableState = MutableStateFlow<AppTourState?>(null)

    val state: StateFlow<AppTourState?> = mutableState.asStateFlow()

    @Volatile
    private var loaded = false

    private var currentState: AppTourState? = null
    private var currentRevision = 0L
    private var persistedRevision = 0L

    /**
     * Resolves once from the saved per-install decision, then from PackageInfo install history.
     * A read failure is deliberately distinct from an absent record: callers should continue with
     * normal startup and retain Settings replay.
     */
    suspend fun resolveLauncherEligibility(
        history: PackageInstallHistory,
    ): AppTourLaunchDecision {
        if (!ensureLoaded()) return AppTourLaunchDecision.StorageUnavailable

        var decision: AppTourLaunchDecision? = null
        var revisionToPersist: Long? = null
        synchronized(memoryLock) {
            val saved = currentState ?: return AppTourLaunchDecision.StorageUnavailable
            when (saved.eligibility) {
                AppTourInstallEligibility.AUTOMATIC -> {
                    decision = automaticDecision(saved.progress)
                }

                AppTourInstallEligibility.SETTINGS_ONLY -> {
                    decision = AppTourLaunchDecision.SettingsReplayOnly
                }

                AppTourInstallEligibility.UNDECIDED -> {
                    val eligible = history.indicatesFreshInstall()
                    val classified = saved.copy(
                        eligibility = if (eligible) {
                            AppTourInstallEligibility.AUTOMATIC
                        } else {
                            AppTourInstallEligibility.SETTINGS_ONLY
                        },
                    )
                    currentState = classified
                    currentRevision += 1L
                    mutableState.value = classified
                    revisionToPersist = currentRevision
                    decision = if (eligible) {
                        AppTourLaunchDecision.Automatic(AppTourStepId.PLAN)
                    } else {
                        AppTourLaunchDecision.SettingsReplayOnly
                    }
                }
            }
        }
        revisionToPersist?.let { persistThrough(it) }
        return requireNotNull(decision)
    }

    /** Starts automatic progress after the shell has accepted the launch decision. */
    suspend fun startAutomaticTour(): AppTourTransitionResult =
        transition(AppTourTransitionAction.StartAutomatic)

    /** Persists Continue/Back before acknowledging the move, with a bounded wait. */
    suspend fun continueAutomaticTour(): AppTourTransitionResult =
        transition(AppTourTransitionAction.Continue)

    suspend fun backAutomaticTour(): AppTourTransitionResult =
        transition(AppTourTransitionAction.Back)

    /** The terminal choice becomes effective in memory before its bounded persistence attempt. */
    suspend fun skipAutomaticTour(): AppTourTransitionResult =
        transition(AppTourTransitionAction.Skip)

    /** Used by both Go to Today and the Mood handoff after the final automatic step. */
    suspend fun completeAutomaticTour(): AppTourTransitionResult =
        transition(AppTourTransitionAction.Complete)

    private suspend fun transition(action: AppTourTransitionAction): AppTourTransitionResult {
        if (!ensureLoaded()) return AppTourTransitionResult.StorageUnavailable

        val mutation = synchronized(memoryLock) {
            val saved = currentState ?: return AppTourTransitionResult.StorageUnavailable
            val next = reduce(saved, action)
                ?: return AppTourTransitionResult.Rejected(saved)
            currentState = next
            currentRevision += 1L
            mutableState.value = next
            Mutation(next, currentRevision)
        }

        val durable = persistThrough(mutation.revision)
        return AppTourTransitionResult.Applied(
            state = mutation.state,
            durability = if (durable) AppTourDurability.Persisted else AppTourDurability.MemoryOnly,
        )
    }

    private suspend fun ensureLoaded(): Boolean {
        if (loaded) return true
        return loadMutex.withLock {
            if (loaded) return@withLock true

            val rawState = try {
                withContext(ioDispatcher) { storage.read() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                return@withLock false
            }

            // Missing is undecided. Invalid non-empty content is not treated as a fresh install.
            val decoded = if (rawState == null) {
                AppTourState()
            } else {
                AppTourStateCodec.decode(rawState)
                    ?: AppTourState(AppTourInstallEligibility.SETTINGS_ONLY)
            }
            synchronized(memoryLock) {
                currentState = decoded
                currentRevision = 0L
                persistedRevision = 0L
                mutableState.value = decoded
                loaded = true
            }
            true
        }
    }

    private suspend fun persistThrough(targetRevision: Long): Boolean {
        return try {
            withTimeoutOrNull(writeTimeoutMillis) {
                writeMutex.withLock {
                    var caughtUp = false
                    while (!caughtUp) {
                        val pending = synchronized(memoryLock) {
                            if (persistedRevision >= targetRevision) {
                                null
                            } else {
                                currentState?.let { it to currentRevision }
                            }
                        }
                        if (pending == null) {
                            caughtUp = true
                        } else {
                            writeSerially(AppTourStateCodec.encode(pending.first))
                            synchronized(memoryLock) {
                                persistedRevision = maxOf(persistedRevision, pending.second)
                            }
                        }
                    }
                    true
                }
            } ?: false
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }
    }

    /**
     * The queued blocking write outlives a caller timeout, while its waiter remains cancellable.
     * A single-thread executor preserves submission order after a slow or failed commit.
     */
    private suspend fun writeSerially(encodedState: String) {
        val completion = CompletableDeferred<Result<Unit>>()
        try {
            writeExecutor.execute {
                val outcome = try {
                    storage.write(encodedState)
                    Result.success(Unit)
                } catch (failure: Throwable) {
                    Result.failure(failure)
                }
                completion.complete(outcome)
            }
        } catch (failure: Throwable) {
            completion.complete(Result.failure(failure))
        }
        completion.await().getOrThrow()
    }

    private fun automaticDecision(progress: AppTourProgress): AppTourLaunchDecision =
        when (progress) {
            AppTourProgress.NotStarted -> AppTourLaunchDecision.Automatic(AppTourStepId.PLAN)
            is AppTourProgress.InProgress -> AppTourLaunchDecision.Automatic(progress.stepId)
            AppTourProgress.Skipped,
            AppTourProgress.Completed -> AppTourLaunchDecision.NormalNavigation
        }

    private fun reduce(
        state: AppTourState,
        action: AppTourTransitionAction,
    ): AppTourState? {
        if (state.eligibility != AppTourInstallEligibility.AUTOMATIC) return null
        val progress = state.progress
        val currentStep = (progress as? AppTourProgress.InProgress)?.stepId

        return when (action) {
            AppTourTransitionAction.StartAutomatic -> {
                if (progress == AppTourProgress.NotStarted) {
                    state.copy(progress = AppTourProgress.InProgress(AppTourStepId.PLAN))
                } else {
                    null
                }
            }

            AppTourTransitionAction.Continue -> {
                currentStep?.next()?.let { state.copy(progress = AppTourProgress.InProgress(it)) }
            }

            AppTourTransitionAction.Back -> {
                when {
                    currentStep == AppTourStepId.PLAN -> state.copy(progress = AppTourProgress.Skipped)
                    currentStep?.previous() != null ->
                        state.copy(progress = AppTourProgress.InProgress(requireNotNull(currentStep.previous())))
                    else -> null
                }
            }

            AppTourTransitionAction.Skip -> {
                if (currentStep != null) state.copy(progress = AppTourProgress.Skipped) else null
            }

            AppTourTransitionAction.Complete -> {
                if (currentStep == AppTourStepId.REVIEW) {
                    state.copy(progress = AppTourProgress.Completed)
                } else {
                    null
                }
            }
        }
    }

    private data class Mutation(
        val state: AppTourState,
        val revision: Long,
    )

    private companion object {
        const val DEFAULT_WRITE_TIMEOUT_MILLIS = 250L
    }
}
