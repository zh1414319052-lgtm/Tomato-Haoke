/*
 * Copyright (c) 2025-2026 Nishant Mishra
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

package org.nsh07.pomodoro.ui.statsScreen.screens

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import com.patrykandpatrick.vico.compose.cartesian.VicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.VicoZoomState
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.nsh07.pomodoro.data.FocusSession
import org.nsh07.pomodoro.data.Stat
import org.nsh07.pomodoro.data.StreakStats
import org.nsh07.pomodoro.data.Topic
import org.nsh07.pomodoro.data.TopicFocusTotal
import org.nsh07.pomodoro.di.AppInfo
import org.nsh07.pomodoro.ui.Screen
import org.nsh07.pomodoro.ui.mergePaddingValues
import org.nsh07.pomodoro.ui.statsScreen.components.FocusSessionHistoryCard
import org.nsh07.pomodoro.ui.statsScreen.components.StreakAndGoalCard
import org.nsh07.pomodoro.ui.statsScreen.components.TimeColumnChart
import org.nsh07.pomodoro.ui.statsScreen.components.TimeLineChart
import org.nsh07.pomodoro.ui.statsScreen.components.TopicBreakdownCard
import org.nsh07.pomodoro.ui.statsScreen.components.TopicBreakdownPeriod
import org.nsh07.pomodoro.ui.statsScreen.components.sharedBoundsReveal
import org.nsh07.pomodoro.ui.theme.CustomColors
import org.nsh07.pomodoro.ui.theme.CustomColors.listItemColors
import org.nsh07.pomodoro.ui.theme.CustomColors.topBarColors
import org.nsh07.pomodoro.ui.theme.LocalAppFonts
import org.nsh07.pomodoro.ui.theme.LocalDarkTheme
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.bottomListItemShape
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.cardShape
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.middleListItemShape
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.topListItemShape
import org.nsh07.pomodoro.utils.millisecondsToHoursMinutes
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.add
import tomato.shared.generated.resources.backup
import tomato.shared.generated.resources.break_
import tomato.shared.generated.resources.csv_export_action
import tomato.shared.generated.resources.focus
import tomato.shared.generated.resources.focus_per_day_avg
import tomato.shared.generated.resources.last_month
import tomato.shared.generated.resources.last_week
import tomato.shared.generated.resources.last_year
import tomato.shared.generated.resources.lifetime
import tomato.shared.generated.resources.manual_log_button
import tomato.shared.generated.resources.open_in_browser
import tomato.shared.generated.resources.query_stats
import tomato.shared.generated.resources.share_card_title
import tomato.shared.generated.resources.stats
import tomato.shared.generated.resources.today
import tomato.shared.generated.resources.topic_filter_all
import tomato.shared.generated.resources.total

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedTransitionScope.StatsMainScreen(
    chartsVisible: Boolean,
    contentPadding: PaddingValues,
    goal: Long,
    lastWeekSummaryChartModelProducer: CartesianChartModelProducer,
    lastWeekSummaryChartXLabelKey: ExtraStore.Key<List<String>>,
    lastMonthSummaryChartModelProducer: CartesianChartModelProducer,
    lastMonthSummaryChartXLabelKey: ExtraStore.Key<List<String>>,
    lastYearSummaryChartModelProducer: CartesianChartModelProducer,
    lastYearSummaryChartXLabelKey: ExtraStore.Key<List<String>>,
    todayStat: Stat?,
    todayTotalFocusUnfiltered: Long,
    allTimeTotalFocus: Long?,
    lastWeekAverageFocusTimes: List<Long>,
    lastMonthAverageFocusTimes: List<Long>,
    lastYearAverageFocusTimes: List<Long>,
    topics: List<Topic>,
    selectedTopicId: Long?,
    onSelectTopicFilter: (Long?) -> Unit,
    topicBreakdownPeriod: TopicBreakdownPeriod,
    onSelectTopicBreakdownPeriod: (TopicBreakdownPeriod) -> Unit,
    topicBreakdownTotals: List<TopicFocusTotal>,
    streakStats: StreakStats,
    recentSessions: List<FocusSession>,
    onOpenManualLog: () -> Unit,
    onOpenShareCard: () -> Unit,
    onExportCsv: () -> Unit,
    onUpdateSessionNote: (Long, String) -> Unit,
    onDeleteManualSession: (FocusSession) -> Unit,
    generateSampleData: () -> Unit,
    hoursMinutesFormat: String,
    hoursFormat: String,
    minutesFormat: String,
    zoomStates: List<VicoZoomState>,
    scrollStates: List<VicoScrollState>,
    onNavigate: (Screen.Stats) -> Unit,
    modifier: Modifier = Modifier,
    appInfo: AppInfo = koinInject(),
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val topBarTitleFont = LocalAppFonts.current.topBarTitle
    val topicsById = remember(topics) { topics.associateBy { it.id } }
    val isDark = LocalDarkTheme.current
    val ceramicSurface = CustomColors.ceramicSurface
    val ceramicBorder = CustomColors.ceramicBorder
    val shadowTint = CustomColors.ceramicShadowColor

    val widthExpanded = currentWindowAdaptiveInfoV2()
        .windowSizeClass
        .isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND)

    Scaffold(
        containerColor = topBarColors.containerColor,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(Res.string.stats),
                        style = LocalTextStyle.current.copy(
                            fontFamily = topBarTitleFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            color = colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .padding(top = contentPadding.calculateTopPadding(), start = 4.dp)
                            .padding(vertical = 12.dp)
                    )
                },
                actions = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .padding(top = contentPadding.calculateTopPadding(), end = 12.dp)
                    ) {
                        listOf(
                            Triple(Res.drawable.add, Res.string.manual_log_button, onOpenManualLog),
                            Triple(Res.drawable.open_in_browser, Res.string.share_card_title, onOpenShareCard),
                            Triple(Res.drawable.backup, Res.string.csv_export_action, onExportCsv)
                        ).forEach { (iconRes, descRes, action) ->
                            Surface(
                                onClick = action,
                                shape = CircleShape,
                                color = ceramicSurface,
                                border = BorderStroke(1.dp, ceramicBorder),
                                modifier = Modifier
                                    .size(38.dp)
                                    .shadow(
                                        elevation = if (isDark) 2.dp else 5.dp,
                                        shape = CircleShape,
                                        ambientColor = shadowTint.copy(alpha = 0.14f),
                                        spotColor = shadowTint.copy(alpha = 0.20f)
                                    )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(iconRes),
                                        contentDescription = stringResource(descRes),
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                subtitle = {},
                titleHorizontalAlignment = Alignment.Start,
                scrollBehavior = scrollBehavior,
                colors = topBarColors,
                windowInsets = WindowInsets()
            )
        },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        val insets = mergePaddingValues(innerPadding, contentPadding)
        LazyColumn(
            contentPadding = insets,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .background(topBarColors.containerColor)
                .padding(horizontal = 16.dp)
        ) {
            item { Spacer(Modifier.height(6.dp)) }

            if (topics.size > 1) {
                item {
                    val chipColors = FilterChipDefaults.filterChipColors(
                        containerColor = ceramicSurface,
                        labelColor = colorScheme.onSurface,
                        selectedContainerColor = colorScheme.primaryContainer,
                        selectedLabelColor = colorScheme.primary
                    )
                    val chipBorder = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = ceramicBorder,
                        selectedBorderColor = Color.Transparent
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            FilterChip(
                                selected = selectedTopicId == null,
                                onClick = { onSelectTopicFilter(null) },
                                shape = CircleShape,
                                colors = chipColors,
                                border = if (selectedTopicId == null) null else chipBorder,
                                label = {
                                    Text(
                                        stringResource(Res.string.topic_filter_all),
                                        fontWeight = if (selectedTopicId == null) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }
                        items(topics, key = { it.id }) { topic ->
                            val dotColor = topic.color.takeUnless { it == Color.White } ?: colorScheme.primary
                            val sel = selectedTopicId == topic.id
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    onSelectTopicFilter(if (sel) null else topic.id)
                                },
                                shape = CircleShape,
                                colors = chipColors,
                                border = if (sel) null else chipBorder,
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                },
                                label = {
                                    Text(
                                        topic.name,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(6.dp)) }
            }

            item {
                Text(
                    stringResource(Res.string.today),
                    style = typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    fontFamily = topBarTitleFont,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item { Spacer(Modifier.height(4.dp)) }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .background(
                                colorScheme.primaryContainer,
                                RoundedCornerShape(20.dp)
                            )
                            .weight(1f)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                stringResource(Res.string.focus),
                                style = typography.titleSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                            Text(
                                remember(todayStat, hoursMinutesFormat) {
                                    millisecondsToHoursMinutes(
                                        todayStat?.totalFocusTime() ?: 0,
                                        hoursMinutesFormat
                                    )
                                },
                                style = typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.primary,
                                maxLines = 1,
                                autoSize = TextAutoSize.StepBased(maxFontSize = typography.displaySmall.fontSize)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .background(
                                colorScheme.tertiaryContainer,
                                RoundedCornerShape(20.dp)
                            )
                            .weight(1f)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                stringResource(Res.string.break_),
                                style = typography.titleSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                            Text(
                                remember(todayStat, hoursMinutesFormat) {
                                    millisecondsToHoursMinutes(
                                        todayStat?.breakTime ?: 0,
                                        hoursMinutesFormat
                                    )
                                },
                                style = typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.tertiary,
                                maxLines = 1,
                                autoSize = TextAutoSize.StepBased(maxFontSize = typography.displaySmall.fontSize)
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }

            item {
                StreakAndGoalCard(
                    streakStats = streakStats,
                    todayFocusMs = todayTotalFocusUnfiltered,
                    goalMs = goal,
                    hoursMinutesFormat = hoursMinutesFormat
                )
            }

            item { Spacer(Modifier.height(12.dp)) }

            item {
                TopicBreakdownCard(
                    period = topicBreakdownPeriod,
                    onSelectPeriod = onSelectTopicBreakdownPeriod,
                    totals = topicBreakdownTotals,
                    topicsById = topicsById,
                    selectedTopicId = selectedTopicId,
                    onSelectTopicFilter = onSelectTopicFilter,
                    hoursMinutesFormat = hoursMinutesFormat
                )
            }

            item { Spacer(Modifier.height(12.dp)) }

            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .then(
                            if (!widthExpanded) {
                                Modifier.sharedBoundsReveal(
                                    sharedTransitionScope = this@StatsMainScreen,
                                    sharedContentState = this@StatsMainScreen.rememberSharedContentState(
                                        "last week card"
                                    ),
                                    animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                                    clipShape = topListItemShape
                                )
                            } else Modifier
                        )
                        .clip(topListItemShape)
                        .background(listItemColors.containerColor)
                        .border(1.dp, ceramicBorder, topListItemShape)
                        .clickable { onNavigate(Screen.Stats.LastWeek) }
                        .padding(
                            start = 20.dp,
                            top = 20.dp,
                            bottom = 20.dp
                        ) // end = 0 to let the chart touch the end
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.last_week),
                            style = typography.titleLarge,
                            fontFamily = topBarTitleFont,
                            modifier = if (!widthExpanded) Modifier.sharedElement(
                                sharedContentState = this@StatsMainScreen
                                    .rememberSharedContentState("last week heading"),
                                animatedVisibilityScope = LocalNavAnimatedContentScope.current
                            ) else Modifier
                        )
                        Spacer(Modifier.weight(1f))
                        Icon(
                            painter = painterResource(Res.drawable.query_stats),
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 20.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = if (!widthExpanded) {
                            Modifier
                                .sharedElement(
                                    sharedContentState = this@StatsMainScreen
                                        .rememberSharedContentState("last week average focus timer"),
                                    animatedVisibilityScope = LocalNavAnimatedContentScope.current
                                )
                        } else Modifier
                    ) {
                        Text(
                            millisecondsToHoursMinutes(
                                remember(lastWeekAverageFocusTimes) {
                                    lastWeekAverageFocusTimes.sum()
                                },
                                hoursMinutesFormat
                            ),
                            style = typography.displaySmall
                        )
                        Text(
                            stringResource(Res.string.focus_per_day_avg),
                            style = typography.titleSmall,
                            modifier = Modifier.padding(bottom = 5.2.dp)
                        )
                    }

                    if (chartsVisible)
                        TimeColumnChart(
                            modelProducer = lastWeekSummaryChartModelProducer,
                            hoursFormat = hoursFormat,
                            hoursMinutesFormat = hoursMinutesFormat,
                            minutesFormat = minutesFormat,
                            xValueFormatter = remember(lastWeekSummaryChartXLabelKey) {
                                CartesianValueFormatter { context, x, _ ->
                                    context.model.extraStore.getOrNull(lastWeekSummaryChartXLabelKey)
                                        ?.getOrElse(x.toInt()) { "" } ?: ""
                                }
                            },
                            goal = goal,
                            zoomState = zoomStates[0],
                            scrollState = scrollStates[0],
                            modifier = if (!widthExpanded) {
                                Modifier
                                    .sharedElement(
                                        sharedContentState = this@StatsMainScreen
                                            .rememberSharedContentState("last week chart"),
                                        animatedVisibilityScope = LocalNavAnimatedContentScope.current
                                    )
                            } else Modifier
                        )
                    else Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(226.dp)
                    ) { LoadingIndicator() }
                }
            }

            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .then(
                            if (!widthExpanded) {
                                Modifier.sharedBoundsReveal(
                                    sharedTransitionScope = this@StatsMainScreen,
                                    sharedContentState = this@StatsMainScreen.rememberSharedContentState(
                                        "last month card"
                                    ),
                                    animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                                    clipShape = middleListItemShape
                                )
                            } else Modifier
                        )
                        .clip(middleListItemShape)
                        .background(listItemColors.containerColor)
                        .border(1.dp, ceramicBorder, middleListItemShape)
                        .clickable { onNavigate(Screen.Stats.LastMonth) }
                        .padding(
                            start = 20.dp,
                            top = 20.dp,
                            bottom = 20.dp
                        ) // end = 0 to let the chart touch the end
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.last_month),
                            style = typography.titleLarge,
                            fontFamily = topBarTitleFont,
                            modifier = if (!widthExpanded) {
                                Modifier.sharedElement(
                                    sharedContentState = this@StatsMainScreen
                                        .rememberSharedContentState("last month heading"),
                                    animatedVisibilityScope = LocalNavAnimatedContentScope.current
                                )
                            } else Modifier
                        )
                        Spacer(Modifier.weight(1f))
                        Icon(
                            painter = painterResource(Res.drawable.query_stats),
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 20.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = if (!widthExpanded) {
                            Modifier.sharedElement(
                                sharedContentState = this@StatsMainScreen
                                    .rememberSharedContentState("last month average focus timer"),
                                animatedVisibilityScope = LocalNavAnimatedContentScope.current
                            )
                        } else Modifier
                    ) {
                        Text(
                            millisecondsToHoursMinutes(
                                remember(lastMonthAverageFocusTimes) {
                                    lastMonthAverageFocusTimes.sum()
                                },
                                hoursMinutesFormat
                            ),
                            style = typography.displaySmall
                        )
                        Text(
                            text = stringResource(Res.string.focus_per_day_avg),
                            style = typography.titleSmall,
                            modifier = Modifier.padding(bottom = 5.2.dp)
                        )
                    }

                    if (chartsVisible)
                        TimeColumnChart(
                            modelProducer = lastMonthSummaryChartModelProducer,
                            hoursFormat = hoursFormat,
                            hoursMinutesFormat = hoursMinutesFormat,
                            minutesFormat = minutesFormat,
                            thickness = 8.dp,
                            xValueFormatter = remember(lastMonthSummaryChartXLabelKey) {
                                CartesianValueFormatter { context, x, _ ->
                                    context.model.extraStore.getOrNull(lastMonthSummaryChartXLabelKey)
                                        ?.getOrElse(x.toInt()) { "" } ?: ""
                                }
                            },
                            goal = goal,
                            zoomState = zoomStates[1],
                            scrollState = scrollStates[1],
                            modifier = if (!widthExpanded) {
                                Modifier
                                    .sharedElement(
                                        sharedContentState = this@StatsMainScreen
                                            .rememberSharedContentState("last month chart"),
                                        animatedVisibilityScope = LocalNavAnimatedContentScope.current
                                    )
                            } else Modifier
                        )
                    else Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(226.dp)
                    ) { LoadingIndicator() }
                }
            }

            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .then(
                            if (!widthExpanded) {
                                Modifier.sharedBoundsReveal(
                                    sharedTransitionScope = this@StatsMainScreen,
                                    sharedContentState = this@StatsMainScreen.rememberSharedContentState(
                                        "last year card"
                                    ),
                                    animatedVisibilityScope = LocalNavAnimatedContentScope.current,
                                    clipShape = bottomListItemShape
                                )
                            } else Modifier
                        )
                        .clip(bottomListItemShape)
                        .background(listItemColors.containerColor)
                        .border(1.dp, ceramicBorder, bottomListItemShape)
                        .clickable { onNavigate(Screen.Stats.LastYear) }
                        .padding(
                            start = 20.dp,
                            top = 20.dp,
                            bottom = 20.dp
                        ) // end = 0 to let the chart touch the end
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.last_year),
                            style = typography.titleLarge,
                            fontFamily = topBarTitleFont,
                            modifier = if (!widthExpanded) {
                                Modifier.sharedElement(
                                    sharedContentState = this@StatsMainScreen
                                        .rememberSharedContentState("last year heading"),
                                    animatedVisibilityScope = LocalNavAnimatedContentScope.current
                                )
                            } else Modifier
                        )
                        Spacer(Modifier.weight(1f))
                        Icon(
                            painter = painterResource(Res.drawable.query_stats),
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 20.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = if (!widthExpanded) {
                            Modifier.sharedElement(
                                sharedContentState = this@StatsMainScreen
                                    .rememberSharedContentState("last year average focus timer"),
                                animatedVisibilityScope = LocalNavAnimatedContentScope.current
                            )
                        } else Modifier
                    ) {
                        Text(
                            millisecondsToHoursMinutes(
                                remember(lastYearAverageFocusTimes) {
                                    lastYearAverageFocusTimes.sum()
                                },
                                hoursMinutesFormat
                            ),
                            style = typography.displaySmall
                        )
                        Text(
                            text = stringResource(Res.string.focus_per_day_avg),
                            style = typography.titleSmall,
                            modifier = Modifier.padding(bottom = 5.2.dp)
                        )
                    }

                    if (chartsVisible)
                        TimeLineChart(
                            modelProducer = lastYearSummaryChartModelProducer,
                            hoursFormat = hoursFormat,
                            hoursMinutesFormat = hoursMinutesFormat,
                            minutesFormat = minutesFormat,
                            xValueFormatter = remember(lastYearSummaryChartXLabelKey) {
                                CartesianValueFormatter { context, x, _ ->
                                    context.model.extraStore.getOrNull(lastYearSummaryChartXLabelKey)
                                        ?.getOrElse(x.toInt()) { "" } ?: ""
                                }
                            },
                            goal = goal,
                            zoomState = zoomStates[2],
                            scrollState = scrollStates[2],
                            modifier = if (!widthExpanded) {
                                Modifier
                                    .sharedElement(
                                        sharedContentState = this@StatsMainScreen
                                            .rememberSharedContentState("last year chart"),
                                        animatedVisibilityScope = LocalNavAnimatedContentScope.current
                                    )
                            } else Modifier
                        )
                    else Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(226.dp)
                    ) { LoadingIndicator() }
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
            }

            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(listItemColors.containerColor)
                        .border(1.dp, ceramicBorder, cardShape)
                        .padding(20.dp)
                ) {
                    Text(
                        stringResource(Res.string.lifetime),
                        style = typography.headlineSmall,
                    )

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            remember(allTimeTotalFocus, hoursMinutesFormat) {
                                millisecondsToHoursMinutes(
                                    allTimeTotalFocus ?: 0L,
                                    hoursMinutesFormat
                                )
                            },
                            style = typography.displaySmall
                        )
                        Text(
                            stringResource(Res.string.total),
                            style = typography.titleSmall,
                            modifier = Modifier.padding(bottom = 5.2.dp)
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }

            item {
                FocusSessionHistoryCard(
                    sessions = recentSessions,
                    topicsById = topicsById,
                    hoursMinutesFormat = hoursMinutesFormat,
                    onOpenManualLog = onOpenManualLog,
                    onUpdateNote = onUpdateSessionNote,
                    onDeleteManualSession = onDeleteManualSession
                )
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}