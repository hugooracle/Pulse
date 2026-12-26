package pt.pulse.service.lyrics.parser

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaybackLyricsTest {
    @Test
    fun centisecondsMatchRichSyncTiming() {
        val input = "[00:12.99]A &amp; B"
        val line = parseSyncedLyrics(input).lyrics!!.lines!!.single()
        assertEquals("12990", line.startTimeMs)
        assertEquals("A & B", line.words)
        assertEquals(parseRichSyncLyrics(input).lyrics!!.lines!!.single().startTimeMs, line.startTimeMs)
    }

    @Test
    fun fractionalPrecisionAndEmptyLinesArePreserved() {
        val lines = parseSyncedLyrics("[ar:Artist]\n[0:01.5]A\n[01:02.345] B\n[01:03.00]\n[01:04]C").lyrics!!.lines!!
        assertEquals(listOf("1500", "62345", "63000", "64000"), lines.map { it.startTimeMs })
        assertEquals(listOf("A", "B", "♫", "C"), lines.map { it.words })
    }

    @Test
    fun malformedTimestampsAreIgnored() {
        val lines = parseSyncedLyrics("[00:62.00]Invalid\n[00:02.03]valid").lyrics!!.lines!!
        assertEquals(listOf("valid"), lines.map { it.words })
    }
}
