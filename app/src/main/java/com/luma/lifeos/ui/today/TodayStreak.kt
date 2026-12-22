package com.luma.lifeos.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import com.luma.lifeos.R
import com.luma.lifeos.ui.common.LumaCard
import com.luma.lifeos.ui.common.LumaUi
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

internal fun activityStreak(days: Set<LocalDate>, today: LocalDate): Int {
    var day = if (today in days) today else today.minusDays(1)
    var count = 0
    while (day in days) {
        count++
        day = day.minusDays(1)
    }
    return count
}

@Composable
internal fun TodayStreak(days: Set<LocalDate>, today: LocalDate) {
    val count = activityStreak(days, today)
    val description = pluralStringResource(R.plurals.today_streak_days, count, count)
    val configuration = LocalConfiguration.current
    val locale = configuration.locales[0] ?: Locale.getDefault()
    val firstDay = today.with(WeekFields.of(locale).dayOfWeek(), 1)
    LumaCard(modifier = Modifier.fillMaxWidth().testTag("today_streak")) {
        Column(Modifier.fillMaxWidth().padding(LumaUi.SectionPadding), verticalArrangement = Arrangement.spacedBy(LumaUi.ContentGap)) {
            Text("🔥  $description", style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(if (today in days) R.string.today_streak_done_today else R.string.today_streak_not_done_today),
                modifier = Modifier.testTag("today_streak_status"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(7) { index ->
                    val date = firstDay.plusDays(index.toLong())
                    val active = date in days && !date.isAfter(today)
                    val dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                    val state = stringResource(if (active) R.string.today_streak_active else R.string.today_streak_inactive)
                    Column(
                        modifier = Modifier.weight(1f).semantics { contentDescription = "$dayLabel, $state" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(LumaUi.RelatedGap),
                    ) {
                        Box(
                            Modifier.size(LumaUi.IconSize).background(
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                CircleShape,
                            ).clearAndSetSemantics { },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) Text("✓", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(dayLabel, modifier = Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
            }
        }
    }
}
