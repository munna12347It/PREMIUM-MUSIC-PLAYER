package com.example.data.repository

import android.net.Uri
import com.example.data.db.AppDao
import com.example.data.db.FavoriteEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistEntryEntity
import com.example.data.db.RecentPlayEntity
import com.example.data.db.ResumePositionEntity
import com.example.data.media.MediaStoreScanner
import com.example.data.model.LocalMediaItem
import kotlinx.coroutines.flow.Flow

class MediaRepository(
    private val scanner: MediaStoreScanner,
    private val dao: AppDao
) {
    suspend fun scanAudio(): List<LocalMediaItem> = scanner.scanAudio()
    suspend fun scanVideos(): List<LocalMediaItem> = scanner.scanVideos()
    suspend fun resolvePickedFile(uri: Uri): LocalMediaItem = scanner.resolveFromUri(uri)

    val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()
    val allPlaylistEntries: Flow<List<PlaylistEntryEntity>> = dao.observeAllPlaylistEntries()
    val favorites: Flow<List<FavoriteEntity>> = dao.observeFavorites()
    val recentPlays: Flow<List<RecentPlayEntity>> = dao.observeRecentPlays()
    val resumePositions: Flow<List<ResumePositionEntity>> = dao.observeResumePositions()

    fun observePlaylistEntries(playlistId: Long): Flow<List<PlaylistEntryEntity>> =
        dao.observePlaylistEntries(playlistId)

    suspend fun createPlaylist(name: String, description: String = ""): Long =
        dao.insertPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))

    suspend fun renamePlaylist(playlist: PlaylistEntity, newName: String) {
        dao.updatePlaylist(playlist.copy(name = newName.trim()))
    }

    suspend fun deletePlaylist(playlistId: Long) = dao.deletePlaylist(playlistId)

    suspend fun addToPlaylist(playlistId: Long, item: LocalMediaItem, position: Int = 0) {
        dao.insertPlaylistEntry(
            PlaylistEntryEntity(
                playlistId = playlistId,
                mediaUri = item.uri,
                title = item.title,
                artist = item.artist,
                durationMs = item.durationMs,
                isVideo = item.isVideo,
                artworkUri = item.artworkUri,
                position = position
            )
        )
    }

    suspend fun removeFromPlaylist(playlistId: Long, mediaUri: String) {
        dao.deletePlaylistEntry(playlistId, mediaUri)
    }

    suspend fun toggleFavorite(item: LocalMediaItem, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.deleteFavorite(item.uri)
        } else {
            dao.insertFavorite(
                FavoriteEntity(
                    mediaUri = item.uri,
                    title = item.title,
                    artist = item.artist,
                    durationMs = item.durationMs,
                    isVideo = item.isVideo,
                    artworkUri = item.artworkUri
                )
            )
        }
    }

    suspend fun recordRecentPlay(item: LocalMediaItem) {
        val existing = dao.getRecentPlay(item.uri)
        dao.upsertRecentPlay(
            RecentPlayEntity(
                mediaUri = item.uri,
                title = item.title,
                artist = item.artist,
                durationMs = item.durationMs,
                isVideo = item.isVideo,
                artworkUri = item.artworkUri,
                lastPlayedAt = System.currentTimeMillis(),
                playCount = (existing?.playCount ?: 0) + 1
            )
        )
    }

    suspend fun clearRecentPlays() = dao.clearRecentPlays()

    suspend fun saveResumePosition(mediaUri: String, positionMs: Long, durationMs: Long) {
        if (durationMs > 0 && positionMs >= durationMs - 2500L) {
            dao.deleteResumePosition(mediaUri)
        } else if (positionMs > 1500L) {
            dao.upsertResumePosition(
                ResumePositionEntity(
                    mediaUri = mediaUri,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun getResumePosition(mediaUri: String): Long {
        return dao.getResumePosition(mediaUri)?.positionMs ?: 0L
    }
}
