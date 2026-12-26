package pt.pulse.core.kotlinytmusicscraper.parser

import pt.pulse.core.kotlinytmusicscraper.utils.parseCookieString
import pt.pulse.core.kotlinytmusicscraper.utils.parseTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlaybackParserTest {
    @Test
    fun longDurationsKeepTheHours() {
        assertEquals(5025, "1:23:45".toDurationSeconds())
        assertEquals(5025, "1.23.45".parseTime())
        assertEquals(245, " 4:05 ".toDurationSeconds())
        assertEquals(59, "59".toDurationSeconds())
    }

    @Test
    fun missingOrInvalidDurationsDoNotAbortAPlaylist() {
        assertEquals(0, null.toDurationSeconds())
        for (value in listOf("", "LIVE", "1:", "1:60", "-1:23", "99999999:00:00", "1:2:3:4")) {
            assertEquals(0, value.toDurationSeconds(), value)
            assertNull(value.parseTime(), value)
        }
    }

    @Test
    fun cookieValuesRetainPaddingAndInvalidSegmentsAreSkipped() {
        assertEquals(
            mapOf("a" to "abc==", "b" to "two", "c" to ""),
            parseCookieString("a=abc==;b=two; malformed; =none; c=;"),
        )
    }
}
