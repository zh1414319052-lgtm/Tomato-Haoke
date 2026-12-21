/*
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

import kotlin.test.Test
import kotlin.test.assertEquals

class PrimaryLanguageResolverTest {
    @Test
    fun `chinese variants map to simplified chinese`() {
        val cases = listOf(
            listOf("zh"),
            listOf("zh-CN"),
            listOf("zh-SG"),
            listOf("zh-Hans"),
            listOf("zh-Hans-CN"),
            listOf("zh-Hant"),
            listOf("zh-HK"),
            listOf("zh-TW"),
            listOf("zh_TW", "en_US"),
            listOf("ZH-Hant-TW", "en-US")
        )
        cases.forEach { tags ->
            assertEquals(ResolvedAppLanguage.ZH_CN, resolvePrimarySystemLanguage(tags), "Failed for $tags")
        }
    }

    @Test
    fun `english and non-chinese primary languages never fall through to secondary chinese`() {
        val cases = listOf(
            listOf("en"),
            listOf("en-US"),
            listOf("en-GB", "zh-CN"),
            listOf("en-US", "zh-Hans-CN"),
            listOf("ja-JP", "zh-CN"),
            listOf("ja-JP", "zh-TW"),
            listOf("fr-FR", "zh-HK"),
            listOf("de-DE", "zh"),
            listOf("ko-KR", "zh-CN"),
            emptyList(),
            listOf("   ")
        )
        cases.forEach { tags ->
            assertEquals(ResolvedAppLanguage.EN, resolvePrimarySystemLanguage(tags), "Failed for $tags")
        }
    }
}
