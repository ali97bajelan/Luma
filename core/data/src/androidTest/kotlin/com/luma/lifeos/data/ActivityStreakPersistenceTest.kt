package com.luma.lifeos.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.luma.lifeos.data.db.LumaDatabase
import com.luma.lifeos.data.repository.RoomHabitRepository
import com.luma.lifeos.domain.habit.HabitLogInput
import com.luma.lifeos.domain.habit.HabitSaveInput
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ActivityStreakPersistenceTest {
    @Test fun habitCreationAndCompletedTargetCountButPartialAndUndoneLogsDoNot() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, LumaDatabase::class.java).build()
        try {
            val date = LocalDate.parse("2026-12-21")
            val created = Instant.parse("2026-12-20T12:00:00Z")
            val logged = Instant.parse("2026-12-21T12:00:00Z")
            val habit = UUID.randomUUID()
            RoomHabitRepository(db, Clock.fixed(created, ZoneOffset.UTC)).create(
                habit, HabitSaveInput("Water", null, date, 2, DayOfWeek.entries.toSet(), ZoneOffset.UTC),
            )
            val repo = RoomHabitRepository(db, Clock.fixed(logged, ZoneOffset.UTC))
            val input = HabitLogInput(habit, date, ZoneOffset.UTC, logged)
            val first = repo.log(UUID.randomUUID(), input)
            assertEquals(listOf(created.toEpochMilli()), db.lifeEvents().observeActivityInstants().first())
            repo.log(UUID.randomUUID(), input)
            assertEquals(setOf(created.toEpochMilli(), logged.toEpochMilli()), db.lifeEvents().observeActivityInstants().first().toSet())
            repo.deleteLog(first.id)
            assertEquals(listOf(created.toEpochMilli()), db.lifeEvents().observeActivityInstants().first())
        } finally {
            db.close()
        }
    }
}
