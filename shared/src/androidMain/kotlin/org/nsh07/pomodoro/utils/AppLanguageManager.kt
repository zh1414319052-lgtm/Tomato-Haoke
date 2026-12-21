/*
 * Copyright (c) 2026 Nishant Mishra
 * Copyright (c) 2026 Haoke Tools Community Contributors
 *
 * This file is part of Tomato - a minimalist pomodoro timer for Android.
 *
 * Tomato is free software: you can redistribute it and/or modify it under the terms of the GNU
 * General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * Tomato is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with Tomato.
 * If not, see <https://www.gnu.org/licenses/>.
 */

package org.nsh07.pomodoro.utils

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

object AppLanguageManager {
    private const val PREFS_NAME = "haoke_language_prefs"
    private const val KEY_OVERRIDE = "language_override"

    const val OVERRIDE_SYSTEM = "system"
    const val OVERRIDE_ZH_CN = "zh-CN"
    const val OVERRIDE_EN = "en"

    fun getOverride(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_OVERRIDE, null)
        if (stored == OVERRIDE_ZH_CN || stored == OVERRIDE_EN || stored == OVERRIDE_SYSTEM) {
            return stored
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val appLocales = runCatching {
                context.getSystemService(LocaleManager::class.java)?.applicationLocales
            }.getOrNull()
            if (appLocales != null && !appLocales.isEmpty) {
                val resolved = resolvePrimarySystemLanguage(listOf(appLocales.get(0).toLanguageTag()))
                return resolved.languageTag
            }
        }
        return OVERRIDE_SYSTEM
    }

    fun setOverride(context: Context, overrideValue: String) {
        val normalized = when (overrideValue) {
            OVERRIDE_ZH_CN, OVERRIDE_EN -> overrideValue
            else -> OVERRIDE_SYSTEM
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_OVERRIDE, normalized)
            .apply()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val localeManager = context.getSystemService(LocaleManager::class.java)
                localeManager?.applicationLocales = when (normalized) {
                    OVERRIDE_ZH_CN -> LocaleList(Locale.SIMPLIFIED_CHINESE)
                    OVERRIDE_EN -> LocaleList(Locale.ENGLISH)
                    else -> LocaleList.getEmptyLocaleList()
                }
            }
        }
        applyDefaultLocale(resolveEffectiveLocale(context))
    }

    fun systemPrimaryLanguageTags(): List<String> {
        val locales = Resources.getSystem().configuration.locales
        if (locales.isEmpty) return emptyList()
        return buildList(locales.size()) {
            for (i in 0 until locales.size()) {
                add(locales.get(i).toLanguageTag())
            }
        }
    }

    fun resolveEffectiveLanguage(context: Context): ResolvedAppLanguage {
        return when (getOverride(context)) {
            OVERRIDE_ZH_CN -> ResolvedAppLanguage.ZH_CN
            OVERRIDE_EN -> ResolvedAppLanguage.EN
            else -> resolvePrimarySystemLanguage(systemPrimaryLanguageTags())
        }
    }

    fun resolveEffectiveLocale(context: Context): Locale {
        return when (resolveEffectiveLanguage(context)) {
            ResolvedAppLanguage.ZH_CN -> Locale.SIMPLIFIED_CHINESE
            ResolvedAppLanguage.EN -> Locale.ENGLISH
        }
    }

    fun applyDefaultLocale(locale: Locale) {
        if (Locale.getDefault() != locale) {
            Locale.setDefault(locale)
        }
    }

    fun wrapContext(base: Context): Context {
        val targetLocale = resolveEffectiveLocale(base)
        applyDefaultLocale(targetLocale)
        // Use an empty Configuration override so uiMode (system Dark Mode) is never frozen.
        val config = Configuration()
        config.setLocales(LocaleList(targetLocale))
        config.setLayoutDirection(targetLocale)
        return base.createConfigurationContext(config)
    }

    fun localizedContext(context: Context): Context = wrapContext(context)

    @Suppress("DEPRECATION")
    fun applyToResources(context: Context): Locale {
        val targetLocale = resolveEffectiveLocale(context)
        applyDefaultLocale(targetLocale)
        val resources = context.resources
        val current = resources.configuration
        val currentFirst = if (!current.locales.isEmpty) current.locales.get(0) else null
        if (currentFirst != targetLocale) {
            val config = Configuration(current)
            config.setLocales(LocaleList(targetLocale))
            config.setLayoutDirection(targetLocale)
            resources.updateConfiguration(config, resources.displayMetrics)
        }
        return targetLocale
    }
}
