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

enum class ResolvedAppLanguage(val languageTag: String) {
    ZH_CN("zh-CN"),
    EN("en")
}

/**
 * Resolves the UI language strictly from the FIRST entry of the system preferred language list:
 * - Primary language subtag `zh` (including zh-CN, zh-SG, zh-Hans, zh-Hant, zh-HK, zh-TW, etc.) -> Simplified Chinese
 * - Primary language subtag `en` -> English
 * - Any other primary language or missing/empty input -> English (never inspects secondary candidates)
 */
fun resolvePrimarySystemLanguage(systemLanguageTags: List<String>): ResolvedAppLanguage {
    val first = systemLanguageTags.firstOrNull()?.trim().orEmpty()
    if (first.isEmpty()) return ResolvedAppLanguage.EN
    val primarySubtag = first
        .replace('_', '-')
        .substringBefore('-')
        .lowercase()
    return if (primarySubtag == "zh") ResolvedAppLanguage.ZH_CN else ResolvedAppLanguage.EN
}
