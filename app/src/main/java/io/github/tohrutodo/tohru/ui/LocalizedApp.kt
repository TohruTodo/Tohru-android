package io.github.tohrutodo.tohru.ui

import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import io.github.tohrutodo.tohru.AppLanguage

// Applies the selected app language to the composition without recreating the
// activity. The system per-app locale is applied on the next process start,
// where no visible activity can flash.
@Composable
fun LocalizedApp(language: AppLanguage, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val currentConfiguration = LocalConfiguration.current
    val configuration = remember(language, currentConfiguration) {
        val locales = language.tag
            ?.let { LocaleList.forLanguageTags(it) }
            ?: Resources.getSystem().configuration.locales
        Configuration(currentConfiguration).apply {
            setLocales(locales)
            setLayoutDirection(locales[0])
        }
    }
    val localized = remember(language, base, configuration) {
        base.createConfigurationContext(configuration)
    }
    CompositionLocalProvider(
        LocalConfiguration provides configuration,
        LocalResources provides localized.resources,
    ) {
        content()
    }
}
