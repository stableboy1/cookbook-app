package io.github.stableboy1.cookbook.ui.plan

import io.github.stableboy1.cookbook.resources.plan_week_range
import androidx.compose.runtime.Composable
import io.github.stableboy1.cookbook.platform.todayEpochDay
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.months_short
import io.github.stableboy1.cookbook.resources.plan_today
import io.github.stableboy1.cookbook.resources.plan_tomorrow
import io.github.stableboy1.cookbook.resources.weekdays_short
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Calendar maths on "days since 1970-01-01", so no date library is needed. */
object Days {
    data class Date(val year: Int, val month: Int, val day: Int)

    /** Howard Hinnant's civil-from-days algorithm. */
    fun toDate(epochDay: Int): Date {
        val z = epochDay + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = if (mp < 10) mp + 3 else mp - 9
        val y = yoe + era * 400 + if (m <= 2) 1 else 0
        return Date(y, m, d)
    }

    /** 0 = Monday … 6 = Sunday (1970-01-01 was a Thursday). */
    fun weekday(epochDay: Int): Int = ((epochDay + 3) % 7 + 7) % 7

    /** The Monday of the week [epochDay] is in. */
    fun weekStart(epochDay: Int): Int = epochDay - weekday(epochDay)
}

private object Math {
    fun floorMod(a: Int, b: Int): Int = ((a % b) + b) % b
}

private fun label(day: Int, weekdays: String, months: String): String {
    val d = Days.toDate(day)
    val w = weekdays.split(',').getOrElse(Days.weekday(day)) { "" }
    val m = months.split(',').getOrElse(d.month - 1) { "" }
    return "$w ${d.day} $m"
}

/** "Wed 17 Dec", or "Today" / "Tomorrow". */
@Composable
fun dayLabel(day: Int, relative: Boolean = true): String {
    val today = todayEpochDay()
    return when {
        relative && day == today -> stringResource(Res.string.plan_today)
        relative && day == today + 1 -> stringResource(Res.string.plan_tomorrow)
        else -> label(day, stringResource(Res.string.weekdays_short), stringResource(Res.string.months_short))
    }
}

/** "21 to 27 Dec", or "28 Dec to 3 Jan": the week that starts on [start]. */
@Composable
fun weekLabel(start: Int): String {
    val months = stringResource(Res.string.months_short).split(',')
    // Texts can still be loading the first moment (web), hence the default.
    fun month(n: Int) = months.getOrElse(n - 1) { "" }
    val from = Days.toDate(start)
    val to = Days.toDate(start + 6)
    val first = if (from.month == to.month) "${from.day}" else "${from.day} ${month(from.month)}"
    return stringResource(Res.string.plan_week_range, first, "${to.day} ${month(to.month)}")
}

suspend fun formatDay(day: Int): String {
    val today = todayEpochDay()
    return when (day) {
        today -> getString(Res.string.plan_today)
        today + 1 -> getString(Res.string.plan_tomorrow)
        else -> label(day, getString(Res.string.weekdays_short), getString(Res.string.months_short))
    }
}
