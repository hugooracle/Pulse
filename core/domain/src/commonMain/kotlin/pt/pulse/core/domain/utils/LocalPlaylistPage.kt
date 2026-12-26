package pt.pulse.core.domain.utils

import pt.pulse.core.common.ASC
import pt.pulse.core.common.CUSTOM_ORDER
import pt.pulse.core.common.DESC
import pt.pulse.core.common.TITLE

/** The UI and both players count rows from the beginning of the same stable ordering. */
data class LocalPlaylistPage(
    val filter: FilterState,
    val offset: Int,
) {
    fun token(): String {
        val order =
            when (filter) {
                FilterState.OlderFirst -> ASC
                FilterState.NewerFirst -> DESC
                FilterState.CustomOrder -> CUSTOM_ORDER
                FilterState.Title -> TITLE
            }
        return "$order:$offset"
    }

    fun next(rowsRead: Int): String? =
        if (rowsRead == SIZE && offset <= Int.MAX_VALUE - SIZE) copy(offset = offset + SIZE).token() else null

    companion object {
        const val SIZE = 50

        fun parse(token: String): LocalPlaylistPage? {
            val filter =
                when (token.substringBefore(':')) {
                    ASC -> FilterState.OlderFirst
                    DESC -> FilterState.NewerFirst
                    CUSTOM_ORDER -> FilterState.CustomOrder
                    TITLE -> FilterState.Title
                    else -> return null
                }
            val offset = token.substringAfter(':', "").toIntOrNull() ?: return null
            return if (offset >= 0) LocalPlaylistPage(filter, offset) else null
        }
    }
}
