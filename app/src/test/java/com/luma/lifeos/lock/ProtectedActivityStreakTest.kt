package com.luma.lifeos.lock

import com.luma.lifeos.domain.lock.LockCoverage
import com.luma.lifeos.domain.lock.LockPolicy
import com.luma.lifeos.domain.repository.ActivityStreakSource
import com.luma.lifeos.domain.repository.LifeEventRepository
import com.luma.lifeos.domain.repository.TimelineRepository
import java.lang.reflect.Proxy
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ProtectedActivityStreakTest {
    @Test fun exposesActivityOnlyWhenProtectedSectionsAreReadable() = runBlocking {
        val timestamp = Instant.parse("2026-12-21T12:00:00Z")
        val delegate = object : LifeEventRepository by unused(LifeEventRepository::class.java), ActivityStreakSource {
            override fun observeActivityInstants() = flowOf(listOf(timestamp))
        }
        val coordinator = AppLockCoordinator { LockPolicy() }
        coordinator.initialize()
        val gateway = ProtectedContentGateway(coordinator, LockActionGuard(coordinator) { LockPolicy() })
        val repository = ProtectedLifeEventRepository(delegate, unused(TimelineRepository::class.java), gateway)

        assertEquals(listOf(timestamp), repository.observeActivityInstants().first())
        coordinator.onPolicyChanged(LockPolicy(enabled = true, coverage = LockCoverage.MEMORY_SECTION, generation = 1))
        assertEquals(emptyList<Instant>(), repository.observeActivityInstants().first())
    }

    private fun <T> unused(type: Class<T>): T = type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, _, _ ->
        error("Unexpected repository call")
    })!!
}
