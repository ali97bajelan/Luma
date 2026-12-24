package com.luma.lifeos.ui.today

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.luma.lifeos.ui.theme.LifeOsTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test

class StreakHistoryTest {
    @get:Rule val compose = createComposeRule()

    @Test fun emptyHistoryOpensAndCloses() {
        compose.setContent { LifeOsTheme { TodayStreak(emptySet(), LocalDate.of(2026, 12, 21)) } }
        compose.onNodeWithTag("today_streak_history_open").performClick()
        compose.onNodeWithTag("today_streak_history_empty").assertIsDisplayed()
        compose.onNodeWithTag("today_streak_history_close").performClick()
        compose.onNodeWithTag("today_streak_history_sheet").assertDoesNotExist()
    }

    @Test fun historyDisappearsWhenStreakBecomesUnavailable() {
        val visible = mutableStateOf(true)
        val today = LocalDate.of(2026, 12, 21)
        compose.setContent { LifeOsTheme { if (visible.value) TodayStreak(setOf(today), today) } }
        compose.onNodeWithTag("today_streak_history_open").performClick()
        compose.onNodeWithTag("today_streak_history_run").assertIsDisplayed()
        compose.runOnIdle { visible.value = false }
        compose.onNodeWithTag("today_streak_history_sheet").assertDoesNotExist()
    }
}
