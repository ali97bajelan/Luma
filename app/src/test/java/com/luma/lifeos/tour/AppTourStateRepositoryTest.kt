package com.luma.lifeos.tour

import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTourStateRepositoryTest {
    @Test
    fun freshInstallPersistsOrderedProgressAndCompletionSuppressesAutomaticEntry() = runBlocking {
        val storage = MemoryTourStorage()
        val repository = AppTourStateRepository(storage)

        assertEquals(
            AppTourLaunchDecision.Automatic(AppTourStepId.PLAN),
            repository.resolveLauncherEligibility(PackageInstallHistory(100L, 100L)),
        )
        assertEquals("v1:automatic:not_started", storage.value)

        assertEquals(
            applied(AppTourProgress.InProgress(AppTourStepId.PLAN)),
            repository.startAutomaticTour(),
        )
        assertEquals(
            applied(AppTourProgress.InProgress(AppTourStepId.CAPTURE)),
            repository.continueAutomaticTour(),
        )
        assertEquals(
            applied(AppTourProgress.InProgress(AppTourStepId.REVIEW)),
            repository.continueAutomaticTour(),
        )
        assertEquals(
            applied(AppTourProgress.InProgress(AppTourStepId.CAPTURE)),
            repository.backAutomaticTour(),
        )
        assertEquals(
            applied(AppTourProgress.InProgress(AppTourStepId.REVIEW)),
            repository.continueAutomaticTour(),
        )
        assertEquals(
            applied(AppTourProgress.Completed),
            repository.completeAutomaticTour(),
        )

        assertEquals("v1:automatic:completed", storage.value)
        assertEquals(
            AppTourLaunchDecision.NormalNavigation,
            repository.resolveLauncherEligibility(PackageInstallHistory(100L, 200L)),
        )
    }

    @Test
    fun skippedDecisionSuppressesAutomaticEntryAfterPackageUpdate() = runBlocking {
        val storage = MemoryTourStorage()
        val repository = AppTourStateRepository(storage)

        assertEquals(
            AppTourLaunchDecision.Automatic(AppTourStepId.PLAN),
            repository.resolveLauncherEligibility(PackageInstallHistory(100L, 100L)),
        )
        assertEquals(applied(AppTourProgress.InProgress(AppTourStepId.PLAN)), repository.startAutomaticTour())
        assertEquals(applied(AppTourProgress.Skipped), repository.skipAutomaticTour())
        assertEquals("v1:automatic:skipped", storage.value)
        assertEquals(
            AppTourLaunchDecision.NormalNavigation,
            repository.resolveLauncherEligibility(PackageInstallHistory(100L, 200L)),
        )
    }

    @Test
    fun changedOrMissingInstallHistoryAndMalformedStateFailClosedToSettingsReplay() = runBlocking {
        val changedHistoryStorage = MemoryTourStorage()
        val changedHistoryRepository = AppTourStateRepository(changedHistoryStorage)

        assertFalse(PackageInstallHistory(100L, 200L).indicatesFreshInstall())
        assertFalse(PackageInstallHistory(0L, 0L).indicatesFreshInstall())
        assertFalse(PackageInstallHistory(null, null).indicatesFreshInstall())
        assertEquals(
            AppTourLaunchDecision.SettingsReplayOnly,
            changedHistoryRepository.resolveLauncherEligibility(PackageInstallHistory(100L, 200L)),
        )
        assertEquals(
            AppTourLaunchDecision.SettingsReplayOnly,
            changedHistoryRepository.resolveLauncherEligibility(PackageInstallHistory(100L, 100L)),
        )
        assertEquals("v1:settings_only:not_started", changedHistoryStorage.value)

        val malformedRepository = AppTourStateRepository(MemoryTourStorage("v9:automatic:plan"))
        assertEquals(
            AppTourLaunchDecision.SettingsReplayOnly,
            malformedRepository.resolveLauncherEligibility(PackageInstallHistory(100L, 100L)),
        )
        assertEquals(
            AppTourInstallEligibility.SETTINGS_ONLY,
            malformedRepository.state.value?.eligibility,
        )
    }

    @Test
    fun storageReadFailureFallsBackAndWriteFailureKeepsTransitionsUsableInMemory() = runBlocking {
        val unreadableStorage = MemoryTourStorage().apply {
            readFailure = IllegalStateException("read failed")
        }
        val unreadableRepository = AppTourStateRepository(unreadableStorage)
        assertEquals(
            AppTourLaunchDecision.StorageUnavailable,
            unreadableRepository.resolveLauncherEligibility(PackageInstallHistory(100L, 100L)),
        )

        val unwritableStorage = MemoryTourStorage().apply {
            writeFailure = IllegalStateException("write failed")
        }
        val unwritableRepository = AppTourStateRepository(unwritableStorage)
        assertEquals(
            AppTourLaunchDecision.Automatic(AppTourStepId.PLAN),
            unwritableRepository.resolveLauncherEligibility(PackageInstallHistory(100L, 100L)),
        )
        assertEquals(
            applied(AppTourProgress.InProgress(AppTourStepId.PLAN), AppTourDurability.MemoryOnly),
            unwritableRepository.startAutomaticTour(),
        )
        assertEquals(
            AppTourProgress.InProgress(AppTourStepId.PLAN),
            unwritableRepository.state.value?.progress,
        )
    }

    @Test
    fun completionIsRejectedUntilTheReviewStep() = runBlocking {
        val repository = AppTourStateRepository(MemoryTourStorage())
        repository.resolveLauncherEligibility(PackageInstallHistory(100L, 100L))
        repository.startAutomaticTour()

        assertEquals(
            AppTourTransitionResult.Rejected(
                AppTourState(
                    AppTourInstallEligibility.AUTOMATIC,
                    AppTourProgress.InProgress(AppTourStepId.PLAN),
                ),
            ),
            repository.completeAutomaticTour(),
        )
        assertEquals(
            AppTourProgress.InProgress(AppTourStepId.PLAN),
            repository.state.value?.progress,
        )
    }

    @Test
    fun newerTerminalWriteWinsWhenAnOlderStepWriteIsDelayed() = runBlocking {
        val storage = MemoryTourStorage().apply {
            blockingValue = "v1:automatic:capture"
        }
        val repository = AppTourStateRepository(storage, writeTimeoutMillis = 10_000L)
        repository.resolveLauncherEligibility(PackageInstallHistory(100L, 100L))
        repository.startAutomaticTour()

        try {
            val continuing = async(Dispatchers.Default) { repository.continueAutomaticTour() }
            assertTrue(
                withContext(Dispatchers.IO) {
                    storage.blockEntered.await(5, TimeUnit.SECONDS)
                },
            )

            val skipping = async(Dispatchers.Default) { repository.skipAutomaticTour() }
            withTimeout(5_000L) {
                repository.state.first { it?.progress == AppTourProgress.Skipped }
            }
            storage.releaseBlockedWrite.countDown()

            assertEquals(
                applied(AppTourProgress.InProgress(AppTourStepId.CAPTURE)),
                continuing.await(),
            )
            assertEquals(applied(AppTourProgress.Skipped), skipping.await())
            assertEquals("v1:automatic:skipped", storage.value)
            assertEquals(
                listOf(
                    "v1:automatic:not_started",
                    "v1:automatic:plan",
                    "v1:automatic:capture",
                    "v1:automatic:skipped",
                ),
                storage.writes.toList(),
            )
        } finally {
            storage.releaseBlockedWrite.countDown()
        }
    }

    private fun applied(
        progress: AppTourProgress,
        durability: AppTourDurability = AppTourDurability.Persisted,
    ) = AppTourTransitionResult.Applied(
        AppTourState(AppTourInstallEligibility.AUTOMATIC, progress),
        durability,
    )

    private class MemoryTourStorage(initialValue: String? = null) : AppTourStateStorage {
        @Volatile var value: String? = initialValue
        @Volatile var readFailure: RuntimeException? = null
        @Volatile var writeFailure: RuntimeException? = null
        @Volatile var blockingValue: String? = null
        val blockEntered = CountDownLatch(1)
        val releaseBlockedWrite = CountDownLatch(1)
        val writes = Collections.synchronizedList(mutableListOf<String>())

        override fun read(): String? {
            readFailure?.let { throw it }
            return value
        }

        override fun write(encodedState: String) {
            if (encodedState == blockingValue) {
                blockEntered.countDown()
                if (!releaseBlockedWrite.await(5, TimeUnit.SECONDS)) {
                    throw IllegalStateException("Timed out waiting to release the blocked write.")
                }
            }
            writeFailure?.let { throw it }
            writes += encodedState
            value = encodedState
        }
    }
}
