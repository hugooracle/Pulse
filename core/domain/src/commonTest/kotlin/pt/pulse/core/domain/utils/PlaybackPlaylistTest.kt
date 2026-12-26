package pt.pulse.core.domain.utils

import pt.pulse.core.domain.extension.decodeHtmlEntities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaybackPlaylistTest {
    @Test
    fun playbackResumesAtTheFirstUnloadedRowForEverySortOrder() {
        for (sort in listOf(FilterState.Title, FilterState.CustomOrder, FilterState.OlderFirst, FilterState.NewerFirst)) {
            val page = LocalPlaylistPage(sort, 49)
            assertEquals(page, LocalPlaylistPage.parse(page.token()))
            assertEquals(LocalPlaylistPage(sort, 99), LocalPlaylistPage.parse(page.next(50)!!))
            assertNull(page.next(0))
            assertNull(page.next(17))
        }
    }

    @Test
    fun invalidContinuationsCannotRestartOrOverflowTheQueue() {
        for (token in listOf("", "ASC", "TITLE:-1", "UNKNOWN:50", "ASC:2147483648", "DESC:bad")) {
            assertNull(LocalPlaylistPage.parse(token))
        }
        assertNull(LocalPlaylistPage(FilterState.Title, Int.MAX_VALUE).next(50))
    }

    @Test
    fun radioIdsUseTheSameClassificationInBrowseAndPlayback() {
        for (prefix in listOf("RDAMVM", "RDEM", "RDAT", "RDTM")) {
            assertTrue("${prefix}abc".isRadioPlaylistId())
            assertTrue("VL${prefix}abc".isRadioPlaylistId())
        }
        assertTrue("VLRDTMabc".isRadioMix())
        assertFalse("VLRDAMVMabc".isRadioMix())
        assertFalse("VLRDCLAK5uy_abc".isRadioPlaylistId())
        assertTrue("VLRDCLAK5uy_abc".isRadioQueueId())
        assertFalse("VLPLabc".isRadioPlaylistId())
    }

    @Test
    fun supplementaryCharactersAreDecodedWithoutTruncation() {
        assertEquals("🎵 & 🎵", decodeHtmlEntities("&#x1F3B5; &amp; &#127925;"))
    }

    @Test
    fun invalidNumericEntitiesStayIntact() {
        val text = "&#xD800; &#1114112; &#999999999999999;"
        assertEquals(text, decodeHtmlEntities(text))
    }
}
