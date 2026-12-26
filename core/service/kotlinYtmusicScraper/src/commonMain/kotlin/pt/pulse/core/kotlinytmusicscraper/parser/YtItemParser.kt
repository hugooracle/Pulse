package pt.pulse.core.kotlinytmusicscraper.parser

import pt.pulse.core.kotlinytmusicscraper.models.Badges
import pt.pulse.core.kotlinytmusicscraper.models.SongItem
import pt.pulse.core.kotlinytmusicscraper.utils.parseTime

fun List<Badges>.toSongBadges(): List<SongItem.SongBadges> =
    this.mapNotNull {
        when (it.musicInlineBadgeRenderer?.icon?.iconType) {
            "MUSIC_EXPLICIT_BADGE" -> SongItem.SongBadges.Explicit
            else -> null
        }
    }

fun String?.toDurationSeconds(): Int = this?.parseTime() ?: 0
