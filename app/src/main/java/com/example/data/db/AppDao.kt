package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT * FROM playlist_entries ORDER BY position ASC, addedAt ASC")
    fun observeAllPlaylistEntries(): Flow<List<PlaylistEntryEntity>>

    @Query("SELECT * FROM playlist_entries WHERE playlistId = :playlistId ORDER BY position ASC, addedAt ASC")
    fun observePlaylistEntries(playlistId: Long): Flow<List<PlaylistEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistEntry(entry: PlaylistEntryEntity)

    @Query("DELETE FROM playlist_entries WHERE playlistId = :playlistId AND mediaUri = :mediaUri")
    suspend fun deletePlaylistEntry(playlistId: Long, mediaUri: String)

    // Favorites
    @Query("SELECT * FROM favorites ORDER BY savedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE mediaUri = :mediaUri)")
    fun observeIsFavorite(mediaUri: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE mediaUri = :mediaUri")
    suspend fun deleteFavorite(mediaUri: String)

    // Recently Played
    @Query("SELECT * FROM recent_plays ORDER BY lastPlayedAt DESC LIMIT 50")
    fun observeRecentPlays(): Flow<List<RecentPlayEntity>>

    @Query("SELECT * FROM recent_plays WHERE mediaUri = :mediaUri LIMIT 1")
    suspend fun getRecentPlay(mediaUri: String): RecentPlayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentPlay(entity: RecentPlayEntity)

    @Query("DELETE FROM recent_plays")
    suspend fun clearRecentPlays()

    // Resume Positions
    @Query("SELECT * FROM resume_positions")
    fun observeResumePositions(): Flow<List<ResumePositionEntity>>

    @Query("SELECT * FROM resume_positions WHERE mediaUri = :mediaUri LIMIT 1")
    suspend fun getResumePosition(mediaUri: String): ResumePositionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResumePosition(entity: ResumePositionEntity)

    @Query("DELETE FROM resume_positions WHERE mediaUri = :mediaUri")
    suspend fun deleteResumePosition(mediaUri: String)
}
