package pt.pulse.core.data.mediaservice

import java.lang.reflect.Proxy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import pt.pulse.core.common.LOCAL_PLAYLIST_ID
import pt.pulse.core.domain.data.entities.PairSongLocalPlaylist
import pt.pulse.core.domain.data.entities.SongEntity
import pt.pulse.core.domain.mediaservice.handler.QueueData
import pt.pulse.core.domain.mediaservice.handler.QueueData.StateSource.STATE_INITIALIZED
import pt.pulse.core.domain.repository.LocalPlaylistRepository
import pt.pulse.core.domain.repository.SongRepository
import pt.pulse.core.domain.utils.FilterState
import pt.pulse.core.domain.utils.LocalPlaylistPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PlaybackQueueTest {
    private val id = LOCAL_PLAYLIST_ID + "7"
    private val ids = List(137) { "song-$it" }

    // Only the two playlist reads and one song lookup are allowed in these tests.
    private inline fun <reified T> repository(crossinline call: (String, Array<out Any?>) -> Any): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            call(method.name, args.orEmpty())
        } as T

    private val playlists = repository<LocalPlaylistRepository> { method, args ->
        check(args[0] == 7L)
        when (method) {
            "getListTrackVideoId" -> ids
            "getPlaylistPairSongByOffset" ->
                flowOf(
                    ids.drop(args[1] as Int).take(50).map {
                        PairSongLocalPlaylist(playlistId = 7L, songId = it)
                    },
                )
            else -> error(method)
        }
    }

    private val songs = repository<SongRepository> { method, args ->
        check(method == "getSongsByListVideoId")
        flowOf(
            (args[0] as List<*>).map {
                SongEntity(
                    videoId = it.toString(), title = it.toString(), duration = "", durationSeconds = 0,
                    isAvailable = true, isExplicit = false, likeStatus = "", videoType = "", category = null,
                    resultType = null, artistId = listOf("one"), artistName = listOf("A", "B"),
                )
            },
        )
    }

    private fun queue(token: String?) =
        MutableStateFlow(QueueData(STATE_INITIALIZED, QueueData.Data(playlistId = id, continuation = token)))

    @Test
    fun twoPagesContinueAfterTheLoadedPrefixAndStop() = runBlocking {
        val queue = queue(LocalPlaylistPage(FilterState.Title, 50).token())
        val played = ids.take(50).toMutableList()
        repeat(2) {
            val token = queue.value.data.continuation!!
            queue.appendLocalPlaylistPage(id, token, playlists, songs) { batch ->
                played.addAll(batch.map { it.videoId })
                assertEquals(listOf("A", "B"), batch.first().artists?.map { it.name })
            }
            assertEquals(STATE_INITIALIZED, queue.value.queueState)
        }
        assertEquals(ids, played)
        assertNull(queue.value.data.continuation)
    }

    @Test
    fun shufflePreservesTheRequestedOrderAcrossPages() = runBlocking {
        val positions = (100 downTo 0).toList()
        val queue = queue(shuffleContinuation(positions))
        val played = mutableListOf<String>()
        repeat(3) {
            queue.appendLocalPlaylistPage(id, queue.value.data.continuation!!, playlists, songs) { batch ->
                played.addAll(batch.map { it.videoId })
            }
        }
        assertEquals(positions.map { ids[it] }, played)
        assertNull(queue.value.data.continuation)
    }

    @Test
    fun invalidOrEmptyPagesReleaseTheLoadingState() = runBlocking {
        for (token in listOf("ASC:bad", "SHUFFLE:x", "DESC:137")) {
            val queue = queue(token)
            queue.appendLocalPlaylistPage(id, token, playlists, songs) { error("Unexpected append") }
            assertEquals(STATE_INITIALIZED, queue.value.queueState)
            assertNull(queue.value.data.continuation)
        }
    }

    @Test
    fun cancellationReleasesTheQueueAndKeepsThePageForRetry() = runBlocking {
        val token = "TITLE:50"
        val queue = queue(token)
        assertFailsWith<CancellationException> {
            queue.appendLocalPlaylistPage(id, token, playlists, songs) { throw CancellationException() }
        }
        assertEquals(STATE_INITIALIZED, queue.value.queueState)
        assertEquals(token, queue.value.data.continuation)
    }
}
