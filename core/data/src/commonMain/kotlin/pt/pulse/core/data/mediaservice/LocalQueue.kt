package pt.pulse.core.data.mediaservice

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.update
import pt.pulse.core.common.LOCAL_PLAYLIST_ID
import pt.pulse.core.domain.data.model.browse.album.Track
import pt.pulse.core.domain.mediaservice.handler.QueueData
import pt.pulse.core.domain.mediaservice.handler.QueueData.StateSource.STATE_INITIALIZED
import pt.pulse.core.domain.mediaservice.handler.QueueData.StateSource.STATE_INITIALIZING
import pt.pulse.core.domain.repository.LocalPlaylistRepository
import pt.pulse.core.domain.repository.SongRepository
import pt.pulse.core.domain.utils.LocalPlaylistPage
import pt.pulse.core.domain.utils.toArrayListTrack
import pt.pulse.core.logger.Logger

private const val SHUFFLE = "SHUFFLE:"

internal fun shuffleContinuation(positions: List<Int>): String? =
    positions.takeIf { it.isNotEmpty() }?.joinToString(separator = ",", prefix = SHUFFLE)

internal suspend fun MutableStateFlow<QueueData>.appendLocalPlaylistPage(
    playlistId: String,
    token: String,
    playlists: LocalPlaylistRepository,
    songs: SongRepository,
    append: suspend (ArrayList<Track>) -> Unit,
) {
    val current = value
    if (current.queueState == STATE_INITIALIZING || current.data.playlistId != playlistId || current.data.continuation != token) return
    if (!compareAndSet(current, current.copy(queueState = STATE_INITIALIZING))) return

    var next: String? = null
    try {
        val id = playlistId.removePrefix(LOCAL_PLAYLIST_ID).toLongOrNull() ?: return
        val ids: List<String>
        val following: String?
        if (token.startsWith(SHUFFLE)) {
            val positions = token.removePrefix(SHUFFLE).split(',').map { it.toIntOrNull() ?: return }
            val batch = positions.take(LocalPlaylistPage.SIZE)
            // The shuffle indices refer to the playlist's ID list. The custom SQL
            // positions can contain gaps after deletions or a different drag order.
            val videoIds = playlists.getListTrackVideoId(id)
            ids = batch.mapNotNull { videoIds.getOrNull(it) }
            following = shuffleContinuation(positions.drop(batch.size))
        } else {
            val page = LocalPlaylistPage.parse(token) ?: return
            val pairs = playlists.getPlaylistPairSongByOffset(id, page.offset, page.filter).single().orEmpty()
            ids = pairs.map { it.songId }
            following = page.next(pairs.size)
        }
        if (ids.isEmpty()) return
        val tracks = songs.getSongsByListVideoId(ids).single().toArrayListTrack()
        if (tracks.isEmpty()) return
        if (value.data !== current.data) {
            next = token
            return
        }
        append(tracks)
        next = following
    } catch (e: CancellationException) {
        next = token
        throw e
    } catch (e: Exception) {
        next = token
        Logger.e("LocalQueue", "Failed to append local playlist", e)
    } finally {
        update { queue ->
            if (queue.data.playlistId == playlistId && queue.data.continuation == token) {
                queue.copy(queueState = STATE_INITIALIZED, data = queue.data.copy(continuation = next))
            } else {
                queue
            }
        }
    }
}
