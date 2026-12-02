package fr.pascal.listecourses.ui

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime

/*
 * Dates en français, comme SimpleDateFormat(…, Locale.FRANCE) l'écrivait avant la version iPhone.
 * Motifs reconnus : EEEE (jour), d / dd, MMMM (mois) / MM, yyyy, HH, mm, et du texte entre apostrophes.
 */

private val JOURS = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")
private val MOIS = listOf("janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre")

internal fun dateTime(t: Long, utc: Boolean): LocalDateTime =
    Instant.fromEpochMilliseconds(t).toLocalDateTime(if (utc) TimeZone.UTC else TimeZone.currentSystemDefault())

/** [utc] : date d'objectif (gardée à minuit UTC) ; sinon heure locale du téléphone. */
internal fun formatDate(t: Long, pattern: String, utc: Boolean): String {
    val d = dateTime(t, utc)
    val out = StringBuilder()
    var i = 0
    fun two(n: Int) = n.toString().padStart(2, '0')
    while (i < pattern.length) {
        val c = pattern[i]
        if (c == '\'') {
            val e = pattern.indexOf('\'', i + 1).let { if (it < 0) pattern.length else it }
            out.append(pattern, i + 1, e)
            i = e + 1
            continue
        }
        var n = 1
        while (i + n < pattern.length && pattern[i + n] == c) n++
        when (c) {
            'E' -> out.append(JOURS[d.dayOfWeek.isoDayNumber - 1])
            'd' -> out.append(if (n >= 2) two(d.dayOfMonth) else d.dayOfMonth.toString())
            'M' -> out.append(if (n >= 3) MOIS[d.monthNumber - 1] else if (n == 2) two(d.monthNumber) else d.monthNumber.toString())
            'y' -> out.append(d.year.toString())
            'H' -> out.append(if (n >= 2) two(d.hour) else d.hour.toString())
            'm' -> out.append(if (n >= 2) two(d.minute) else d.minute.toString())
            else -> repeat(n) { out.append(c) }
        }
        i += n
    }
    return out.toString()
}

private fun utcMs(d: LocalDate) = d.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

/** Lundi de la semaine de [t] (minuit UTC). */
internal fun mondayOf(t: Long): Long {
    val d = dateTime(t, true).date
    return utcMs(d) - (d.dayOfWeek.isoDayNumber - DayOfWeek.MONDAY.isoDayNumber) * 24L * 3600 * 1000
}

/** 1er du mois de [t] (minuit UTC). */
internal fun monthStartOf(t: Long): Long = dateTime(t, true).date.let { utcMs(LocalDate(it.year, it.monthNumber, 1)) }

/** 1er janvier de l'année de [t] (minuit UTC). */
internal fun yearStartOf(t: Long): Long = utcMs(LocalDate(dateTime(t, true).year, 1, 1))
