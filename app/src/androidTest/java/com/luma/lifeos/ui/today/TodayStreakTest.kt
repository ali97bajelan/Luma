package com.luma.lifeos.ui.today

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.platform.app.InstrumentationRegistry
import com.luma.lifeos.R
import com.luma.lifeos.domain.model.EventType
import com.luma.lifeos.ui.habits.HabitsUiState
import com.luma.lifeos.ui.todo.TodayTasksState
import java.time.ZoneId
import org.junit.Assert.assertEquals
import com.luma.lifeos.ui.theme.LifeOsTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test

class TodayStreakTest {
    @get:Rule val compose = createComposeRule()

    @Test fun statusChangesWhenTodayBecomesActive() {
        val today = LocalDate.of(2026, 12, 22)
        val days = mutableStateOf(setOf(today.minusDays(1)))
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        compose.setContent { LifeOsTheme { TodayStreak(days.value, today) } }

        compose.onNodeWithTag("today_streak_status").assertIsDisplayed()
            .assertTextEquals(resources.getString(R.string.today_streak_not_done_today))
        compose.onNodeWithTag("today_streak_continue").assertIsDisplayed()
            .assertTextEquals(resources.getString(R.string.today_streak_continue))
        compose.runOnIdle { days.value = days.value + today }
        compose.onNodeWithTag("today_streak_status").assertIsDisplayed()
            .assertTextEquals(resources.getString(R.string.today_streak_done_today))
        compose.onNodeWithTag("today_streak_continue").assertDoesNotExist()
    }

    @Test fun buttonStartsAStreakWhenCountIsZero() {
        val today = LocalDate.of(2026, 12, 22)
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        compose.setContent { LifeOsTheme { TodayStreak(emptySet(), today) } }
        compose.onNodeWithTag("today_streak_continue")
            .assertTextEquals(resources.getString(R.string.today_streak_start))
    }

    @Test fun menuClosesAndRoutesEachChoiceWithoutCompletingTheStreak() {
        val today = LocalDate.now(ZoneId.of("UTC"))
        var selected = ""
        compose.setContent {
            LifeOsTheme {
                TodayScreen(today, ZoneId.of("UTC"), TodayUiState.Empty, {}, {}, {},
                    deviceDate = today, streakDays = emptySet(),
                    todayTasks = TodayTasksState.Loading, habitsState = HabitsUiState(),
                    onCapture = { type, _ -> selected = type.name },
                    onAllTasks = { selected = "tasks" }, onHabits = { selected = "habits" },
                    onFocus = { selected = "focus" })
            }
        }
        compose.onNodeWithTag("today_streak_sheet").assertDoesNotExist()
        compose.onNodeWithTag("today_streak_continue").performScrollTo().performClick()
        compose.onNodeWithTag("today_streak_sheet").assertIsDisplayed()
        compose.onNodeWithTag("today_streak_close").performClick()
        compose.onNodeWithTag("today_streak_sheet").assertDoesNotExist()
        val choices = listOf("mood" to EventType.MOOD.name, "memory" to EventType.MEMORY.name,
            "tasks" to "tasks", "habits" to "habits", "focus" to "focus")
        choices.forEach { (tag, expected) ->
            compose.onNodeWithTag("today_streak_continue").performScrollTo().performClick()
            compose.onNodeWithTag("today_streak_$tag").performScrollTo().performClick()
            compose.runOnIdle { assertEquals(expected, selected) }
            compose.onNodeWithTag("today_streak_sheet").assertDoesNotExist()
            compose.onNodeWithTag("today_streak_continue").assertExists()
        }
    }
}
