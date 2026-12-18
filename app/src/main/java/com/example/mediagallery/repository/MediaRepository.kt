
package com.example.mediagallery.repository

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import com.example.mediagallery.model.MediaModel
import com.example.mediagallery.model.AlbumModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.LinkedHashMap
import java.util.Locale

class MediaRepository(
    private val contentResolver: ContentResolver
) {

    // Fetch images and videos in the background.
    suspend fun getMedia(
        readImages: Boolean,
        readVideos: Boolean
    ): List<MediaModel> = withContext(Dispatchers.IO) {

        val mediaItems = mutableListOf<Pair<Long, MediaModel>>()

        if (readImages) {
            loadMediaFromStore(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                false,
                mediaItems
            )
        }

        if (readVideos) {
            loadMediaFromStore(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaItems
            )
        }

        mediaItems
            .sortedByDescending { it.first }
            .map { it.second }
    }

    // Read individual media records from MediaStore.
    private fun loadMediaFromStore(
        collection: Uri,
        isVideo: Boolean,
        mediaItems: MutableList<Pair<Long, MediaModel>>
    ) {

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_ADDED
        )

        val sortOrder =
            "${MediaStore.MediaColumns.DATE_ADDED} DESC"

        contentResolver.query(
            collection,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->

            val idColumn = cursor.getColumnIndexOrThrow(
                MediaStore.MediaColumns._ID
            )

            val nameColumn = cursor.getColumnIndexOrThrow(
                MediaStore.MediaColumns.DISPLAY_NAME
            )

            val dateColumn = cursor.getColumnIndexOrThrow(
                MediaStore.MediaColumns.DATE_ADDED
            )

            while (cursor.moveToNext()) {

                val id = cursor.getLong(idColumn)

                val name = cursor.getString(nameColumn)
                    ?: "Unknown"

                val dateAdded = cursor.getLong(dateColumn)

                val date = SimpleDateFormat(
                    "dd MMM yyyy",
                    Locale.getDefault()
                ).format(Date(dateAdded * 1000L))

                val uri = ContentUris.withAppendedId(
                    collection,
                    id
                )

                val media = MediaModel(
                    uri = uri,
                    name = name,
                    date = date,
                    isVideo = isVideo
                )

                mediaItems.add(dateAdded to media)
            }
        }
    }

    // Fetch image and video albums in the background.
    suspend fun getAlbums(
        readImages: Boolean,
        readVideos: Boolean,
        unknownAlbumName: String
    ): List<AlbumModel> = withContext(Dispatchers.IO) {

        data class AlbumInfo(
            val id: String,
            val name: String,
            val coverUri: Uri,
            var mediaCount: Int
        )

        val albumMap = LinkedHashMap<String, AlbumInfo>()

        val collection = MediaStore.Files.getContentUri("external")

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.Images.ImageColumns.BUCKET_ID,
            MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME,
            MediaStore.Files.FileColumns.MEDIA_TYPE
        )

        val mediaTypes = mutableListOf<String>()

        if (readImages) {
            mediaTypes.add(
                MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString()
            )
        }

        if (readVideos) {
            mediaTypes.add(
                MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString()
            )
        }

        if (mediaTypes.isEmpty()) {
            return@withContext emptyList()
        }

        val selection =
            "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (${mediaTypes.joinToString(",") { "?" }})"

        val sortOrder =
            "${MediaStore.MediaColumns.DATE_ADDED} DESC"

        contentResolver.query(
            collection,
            projection,
            selection,
            mediaTypes.toTypedArray(),
            sortOrder
        )?.use { cursor ->

            val idColumn = cursor.getColumnIndexOrThrow(
                MediaStore.MediaColumns._ID
            )

            val bucketIdColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Images.ImageColumns.BUCKET_ID
            )

            val bucketNameColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME
            )

            val mediaTypeColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Files.FileColumns.MEDIA_TYPE
            )

            while (cursor.moveToNext()) {

                val mediaId = cursor.getLong(idColumn)

                val bucketId = cursor.getString(bucketIdColumn)
                    ?: continue

                val bucketName = cursor.getString(bucketNameColumn)
                    ?: unknownAlbumName

                val mediaType = cursor.getInt(mediaTypeColumn)

                val mediaUri = when (mediaType) {

                    MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE ->
                        ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            mediaId
                        )

                    MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO ->
                        ContentUris.withAppendedId(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                            mediaId
                        )

                    else -> continue
                }

                val album = albumMap[bucketId]

                if (album == null) {

                    albumMap[bucketId] = AlbumInfo(
                        id = bucketId,
                        name = bucketName,
                        coverUri = mediaUri,
                        mediaCount = 1
                    )

                } else {
                    album.mediaCount++
                }
            }
        }

        albumMap.values.map { album ->
            AlbumModel(
                id = album.id,
                name = album.name,
                coverUri = album.coverUri,
                mediaCount = album.mediaCount
            )
        }
    }
}
