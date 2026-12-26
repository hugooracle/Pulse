package pt.pulse.core.kotlinytmusicscraper.utils

/** Durations from track rows can be seconds, M:SS or H:MM:SS, sometimes with dots. */
fun String.parseTime(): Int? {
    val parts = trim().split(':', '.', limit = 4)
    if (parts.size > 3) return null
    var seconds = 0L
    for ((index, part) in parts.withIndex()) {
        val number = part.trim()
        if (number.any { it !in '0'..'9' }) return null
        val value = number.toIntOrNull() ?: return null
        if (index > 0 && value >= 60) return null
        seconds = seconds * 60 + value
        if (seconds > Int.MAX_VALUE) return null
    }
    return seconds.toInt()
}
