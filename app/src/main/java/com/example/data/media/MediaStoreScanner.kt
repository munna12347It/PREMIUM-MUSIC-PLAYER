package com.example.data.media

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.model.LocalMediaItem
import com.example.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaStoreScanner(private val context: Context) {

    private val supportedAudioExtensions = setOf("mp3", "aac", "wav", "flac", "ogg", "m4a")
    private val supportedVideoExtensions = setOf("mp4", "mkv", "webm")

    suspend fun scanAudio(): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<LocalMediaItem>()
        val genreMap = loadAudioGenreMap()
        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DISPLAY_NAME
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Audio.Media.DATA)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%'"

        runCatching {
            resolver.query(
                collection,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val relPathCol = cursor.getColumnIndex(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Audio.Media.RELATIVE_PATH
                    else @Suppress("DEPRECATION") MediaStore.Audio.Media.DATA
                )
                val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol).orEmpty()
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val ext = displayName.substringAfterLast('.', "").lowercase()
                        .ifEmpty { mimeToExtension(mime) }

                    if (ext.isNotEmpty() && ext !in supportedAudioExtensions && !mime.startsWith("audio/")) {
                        continue
                    }

                    val rawPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                    val folderPath = extractFolderPath(rawPath)
                    val folderName = folderPath.trimEnd('/').substringAfterLast('/').ifBlank { "Music" }
                    val albumId = cursor.getLong(albumIdCol)
                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val artworkUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumId
                        ).toString()
                    } else null

                    val genreValue = (if (genreCol >= 0) cursor.getString(genreCol) else null)
                        ?.takeIf { it.isNotBlank() }
                        ?: genreMap[id]
                        ?: "Unknown Genre"

                    val rawTitle = cursor.getString(titleCol).orEmpty()
                    val title = rawTitle.ifBlank { displayName.substringBeforeLast('.') }.ifBlank { "Untitled Track" }
                    val artist = cursor.getString(artistCol)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Unknown Artist"
                    val album = cursor.getString(albumCol)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Unknown Album"

                    items.add(
                        LocalMediaItem(
                            id = id,
                            uri = contentUri.toString(),
                            title = title,
                            artist = artist,
                            album = album,
                            genre = genreValue,
                            folderName = folderName,
                            folderPath = folderPath.ifBlank { "/Music" },
                            mimeType = mime.ifBlank { "audio/$ext" },
                            extension = ext.ifBlank { "mp3" },
                            durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                            sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                            dateAddedSec = cursor.getLong(dateCol).coerceAtLeast(0L),
                            mediaType = MediaType.AUDIO,
                            albumId = albumId,
                            artworkUri = artworkUri
                        )
                    )
                }
            }
        }
        items
    }

    suspend fun scanVideos(): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<LocalMediaItem>()
        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.ARTIST,
            MediaStore.Video.Media.ALBUM,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Video.Media.DATA)
            }
        }.toTypedArray()

        runCatching {
            resolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val relPathCol = cursor.getColumnIndex(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Video.Media.RELATIVE_PATH
                    else @Suppress("DEPRECATION") MediaStore.Video.Media.DATA
                )

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol).orEmpty()
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val ext = displayName.substringAfterLast('.', "").lowercase()
                        .ifEmpty { mimeToExtension(mime) }

                    if (ext.isNotEmpty() && ext !in supportedVideoExtensions && !mime.startsWith("video/")) {
                        continue
                    }

                    val rawPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                    val folderPath = extractFolderPath(rawPath)
                    val folderName = folderPath.trimEnd('/').substringAfterLast('/').ifBlank { "Videos" }
                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val rawTitle = cursor.getString(titleCol).orEmpty()
                    val title = rawTitle.ifBlank { displayName.substringBeforeLast('.') }.ifBlank { "Untitled Video" }
                    val artist = cursor.getString(artistCol)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: folderName
                    val album = cursor.getString(albumCol)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Local Videos"

                    items.add(
                        LocalMediaItem(
                            id = id,
                            uri = contentUri.toString(),
                            title = title,
                            artist = artist,
                            album = album,
                            genre = "Video",
                            folderName = folderName,
                            folderPath = folderPath.ifBlank { "/Videos" },
                            mimeType = mime.ifBlank { "video/$ext" },
                            extension = ext.ifBlank { "mp4" },
                            durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                            sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                            dateAddedSec = cursor.getLong(dateCol).coerceAtLeast(0L),
                            mediaType = MediaType.VIDEO,
                            width = if (widthCol >= 0) cursor.getInt(widthCol).coerceAtLeast(0) else 0,
                            height = if (heightCol >= 0) cursor.getInt(heightCol).coerceAtLeast(0) else 0,
                            artworkUri = contentUri.toString()
                        )
                    )
                }
            }
        }
        items
    }

    suspend fun resolveFromUri(uri: Uri): LocalMediaItem = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        var displayName = uri.lastPathSegment?.substringAfterLast('/').orEmpty()
        var size = 0L

        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty().ifBlank { displayName }
                        if (sizeIdx >= 0) size = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    }
                }
        }

        val ext = displayName.substringAfterLast('.', "").lowercase().ifBlank { mimeToExtension(mime) }
        val isVideo = mime.startsWith("video/") || ext in supportedVideoExtensions

        var title = displayName.substringBeforeLast('.').ifBlank { if (isVideo) "Selected Video" else "Selected Audio" }
        var artist = "Local File"
        var album = "Picked Media"
        var genre = if (isVideo) "Video" else "Audio"
        var duration = 0L
        var width = 0
        var height = 0

        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() }?.let { album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?.takeIf { it.isNotBlank() }?.let { genre = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.let { duration = it.coerceAtLeast(0L) }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull()?.let { width = it.coerceAtLeast(0) }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull()?.let { height = it.coerceAtLeast(0) }
        }
        runCatching { retriever.release() }

        LocalMediaItem(
            id = uri.hashCode().toLong(),
            uri = uri.toString(),
            title = title,
            artist = artist,
            album = album,
            genre = genre,
            folderName = "Picked Files",
            folderPath = "/Picked Files",
            mimeType = mime.ifBlank { if (isVideo) "video/$ext" else "audio/$ext" },
            extension = ext.ifBlank { if (isVideo) "mp4" else "mp3" },
            durationMs = duration,
            sizeBytes = size,
            dateAddedSec = System.currentTimeMillis() / 1000L,
            mediaType = if (isVideo) MediaType.VIDEO else MediaType.AUDIO,
            width = width,
            height = height,
            artworkUri = if (isVideo) uri.toString() else null
        )
    }

    private fun loadAudioGenreMap(): Map<Long, String> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return emptyMap()
        val map = mutableMapOf<Long, String>()
        val resolver = context.contentResolver
        runCatching {
            val genresUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
            resolver.query(genresUri, arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME), null, null, null)
                ?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
                    while (cursor.moveToNext()) {
                        val genreId = cursor.getLong(idCol)
                        val name = cursor.getString(nameCol)?.takeIf { it.isNotBlank() } ?: continue
                        val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                        resolver.query(membersUri, arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID), null, null, null)
                            ?.use { mc ->
                                val audioIdCol = mc.getColumnIndexOrThrow(MediaStore.Audio.Genres.Members.AUDIO_ID)
                                while (mc.moveToNext()) {
                                    map[mc.getLong(audioIdCol)] = name
                                }
                            }
                    }
                }
        }
        return map
    }

    private fun extractFolderPath(rawPath: String): String {
        if (rawPath.isBlank()) return ""
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            rawPath.trimEnd('/')
        } else {
            File(rawPath).parent.orEmpty()
        }
    }

    private fun mimeToExtension(mime: String): String = when (mime.lowercase()) {
        "audio/mpeg", "audio/mp3" -> "mp3"
        "audio/aac", "audio/x-aac" -> "aac"
        "audio/wav", "audio/x-wav" -> "wav"
        "audio/flac", "audio/x-flac" -> "flac"
        "audio/ogg", "application/ogg" -> "ogg"
        "audio/mp4", "audio/m4a", "audio/x-m4a" -> "m4a"
        "video/mp4" -> "mp4"
        "video/x-matroska", "video/mkv" -> "mkv"
        "video/webm" -> "webm"
        else -> ""
    }
}
