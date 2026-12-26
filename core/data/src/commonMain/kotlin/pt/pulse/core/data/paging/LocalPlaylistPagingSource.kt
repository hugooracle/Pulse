package pt.pulse.core.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.CancellationException
import pt.pulse.core.data.db.datasource.LocalDataSource
import pt.pulse.core.domain.data.entities.PairSongLocalPlaylist
import pt.pulse.core.domain.data.entities.SongEntity
import pt.pulse.core.domain.utils.FilterState
import pt.pulse.core.domain.utils.LocalPlaylistPage

internal class LocalPlaylistPagingSource(
    private val playlistId: Long,
    private val filter: FilterState,
    private val localDataSource: LocalDataSource,
) : PagingSource<Int, Pair<SongEntity, PairSongLocalPlaylist>>() {
    // Playback starts from the loaded prefix. An item index used as a page key
    // here would discard earlier songs after a refresh.
    override fun getRefreshKey(state: PagingState<Int, Pair<SongEntity, PairSongLocalPlaylist>>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Pair<SongEntity, PairSongLocalPlaylist>> =
        try {
            val offset = params.key ?: 0
            val pairs = localDataSource.getPlaylistPairSongByOffset(playlistId, offset, filter)
            val songs = localDataSource.getSongByListVideoIdFull(pairs.map { it.songId }).associateBy { it.videoId }
            LoadResult.Page(
                data = pairs.mapNotNull { pair -> songs[pair.songId]?.let { it to pair } },
                prevKey = null,
                nextKey = if (pairs.size == LocalPlaylistPage.SIZE) offset + pairs.size else null,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
}
