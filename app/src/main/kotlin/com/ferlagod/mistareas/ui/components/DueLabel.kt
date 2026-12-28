// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.ui.components

import androidx.compose.runtime.Composable
import com.ferlagod.mistareas.R
import com.ferlagod.mistareas.domain.Recurrence
import com.ferlagod.mistareas.i18n.Strings
import com.ferlagod.mistareas.i18n.stringResource
import com.ferlagod.mistareas.platform.DateFormats
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle

enum class DueState { OVERDUE, TODAY, FUTURE }

fun dueState(day: LocalDate, today: LocalDate): DueState = when {
    day.isBefore(today) -> DueState.OVERDUE
    day == today -> DueState.TODAY
    else -> DueState.FUTURE
}

@Composable
fun dueLabel(day: LocalDate, minutes: Int?, today: LocalDate): String {
    val locale = Strings.locale
    val date = when {
        day == today -> stringResource(R.string.due_today)
        day == today.plusDays(1) -> stringResource(R.string.due_tomorrow)
        day == today.minusDays(1) -> stringResource(R.string.due_yesterday)
        day.isAfter(today) && day.isBefore(today.plusDays(7)) ->
            day.dayOfWeek.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.titlecase(locale) }
        day.year == today.year -> DateFormats.formatShortDate(day, includeYear = false, locale = locale)
        else -> DateFormats.formatShortDate(day, includeYear = true, locale = locale)
    }
    if (minutes == null) return date
    val time = LocalTime.of(minutes / 60, minutes % 60)
    return "$date · " + DateFormats.formatTime(time, locale)
}

@Composable
fun repeatLabel(rrule: String?): String {
    val rule = Recurrence.parse(rrule)
    if (rule != null && rule.freq == Recurrence.Freq.WEEKLY && rule.interval == 1 &&
        rule.byDay.size == 1 && rule.byDay[0].first == 0 && rule.count == null && rule.until == null
    ) {
        val locale = Strings.locale
        return stringResource(R.string.repeat_every_weekday, rule.byDay[0].second.getDisplayName(TextStyle.FULL, locale))
    }
    return when (Recurrence.simpleFreq(rrule)) {
        Recurrence.Freq.DAILY -> stringResource(R.string.repeat_daily)
        Recurrence.Freq.WEEKLY -> stringResource(R.string.repeat_weekly)
        Recurrence.Freq.MONTHLY -> stringResource(R.string.repeat_monthly)
        Recurrence.Freq.YEARLY -> stringResource(R.string.repeat_yearly)
        null -> stringResource(R.string.repeats)
    }
}
