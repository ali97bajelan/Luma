package com.luma.lifeos.ui.settings

import com.luma.lifeos.ui.common.LumaUi

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.luma.lifeos.R
import com.luma.lifeos.ui.common.AppPageScaffold
import com.luma.lifeos.ui.common.LumaChoiceRow
import com.luma.lifeos.ui.common.LumaReadingPane
import com.luma.lifeos.ui.common.PageNavigation

@Composable
fun SettingsRoute(
    backupAvailable: Boolean,
    privacyAvailable: Boolean,
    integrationsAvailable: Boolean,
    onLanguage: () -> Unit,
    onBackup: () -> Unit,
    onPrivacy: () -> Unit,
    onIntegrations: () -> Unit,
    onBack: (() -> Unit)? = null,
    widgetsAvailable: Boolean = false,
    onWidgets: () -> Unit = {},
    remindersAvailable: Boolean = false,
    onReminders: () -> Unit = {},
    focusAvailable: Boolean = false,
    onFocus: () -> Unit = {},
    appLockAvailable: Boolean = false,
    onAppLock: () -> Unit = {},
    onAppTour: () -> Unit = {},
    appTourFocusRequester: FocusRequester? = null,
) {
    BackHandler(enabled = onBack != null) { onBack?.invoke() }
    AppPageScaffold(
        title = stringResource(R.string.settings),
        navigation = if (onBack != null) PageNavigation.BACK else PageNavigation.NONE,
        onNavigate = onBack,
        navigationTag = "settings_hub_back",
    ) { pagePadding ->
      LumaReadingPane(Modifier.fillMaxSize().padding(pagePadding)) {
       Column(Modifier.fillMaxSize().testTag("screen_settings")
            .verticalScroll(rememberScrollState()).padding(LumaUi.PageGutter),
            verticalArrangement = Arrangement.spacedBy(LumaUi.SectionGap)) {
            Text(stringResource(R.string.settings_hub_description))
            SettingsRow(
                R.string.app_tour_title,
                R.string.settings_app_tour_description,
                "settings_app_tour",
                R.drawable.ic_info,
                onAppTour,
                focusRequester = appTourFocusRequester,
            )
            if (appLockAvailable) SettingsRow(R.string.app_lock_settings_title, R.string.app_lock_privacy_description,
                "settings_app_lock", R.drawable.ic_settings_lock, onAppLock)
            if (widgetsAvailable) SettingsRow(
                R.string.settings_widgets_title,
                R.string.settings_widgets_description,
                "settings_widgets",
                R.drawable.ic_settings_widgets, onWidgets,
            )
            if (focusAvailable) SettingsRow(
                R.string.focus_settings_title,
                R.string.focus_settings_description,
                "settings_focus",
                R.drawable.ic_settings_focus, onFocus,
            )
            if (remindersAvailable) SettingsRow(R.string.reminder_settings_title, R.string.reminder_settings_description,
                "settings_reminders", R.drawable.ic_settings_reminders, onReminders)
            SettingsRow(R.string.settings_appearance_language_title,
                R.string.settings_appearance_language_description, "settings_language", R.drawable.ic_settings_language, onLanguage)
            if (backupAvailable) SettingsRow(R.string.settings_backup_title, R.string.settings_backup_description, "settings_backup", R.drawable.ic_settings_backup, onBackup)
            if (privacyAvailable) SettingsRow(R.string.settings_privacy_title, R.string.settings_privacy_description, "settings_privacy", R.drawable.ic_settings_privacy, onPrivacy)
            if (integrationsAvailable) SettingsRow(R.string.settings_integrations_title, R.string.settings_integrations_description,
                "settings_integrations", R.drawable.ic_settings_integrations, onIntegrations)
        }
      }
    }
}

@Composable
private fun SettingsRow(
    @StringRes title: Int,
    @StringRes description: Int,
    tag: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
) {
    val focusModifier = focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier
    LumaChoiceRow(
        title = stringResource(title),
        icon = icon,
        onClick = onClick,
        modifier = focusModifier.testTag(tag),
        supportingText = stringResource(description),
        showChevron = true,
    )
}

@Composable
fun SettingsSectionPage(@StringRes title: Int, onBack: () -> Unit,
    screenTag: String = "screen_settings_section", content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onBack)
    AppPageScaffold(
        title = stringResource(title), navigation = PageNavigation.BACK, onNavigate = onBack,
        headerTag = "settings_page_header", titleTag = "settings_page_title", navigationTag = "settings_back",
    ) { pagePadding ->
      LumaReadingPane(Modifier.fillMaxSize().padding(pagePadding)) {
       Column(Modifier.fillMaxSize().testTag(screenTag).verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(LumaUi.SectionGap), content = content)
      }
    }
}
