package com.example.mediagallery.home

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import com.example.mediagallery.R
import com.example.mediagallery.databinding.ActivityAlbumDetailBinding
import com.example.mediagallery.home.adapter.MediaAdapter
import com.example.mediagallery.model.MediaModel

class AlbumDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAlbumDetailBinding
    private lateinit var mediaAdapter: MediaAdapter

    private var albumId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAlbumDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val albumName = intent.getStringExtra("album_name") ?: ""
        albumId = intent.getStringExtra("album_id") ?: ""

        binding.tvAlbumTitle.text = albumName

        binding.btnBack.setOnClickListener {
            finish()
        }

        setupRecyclerView()

        loadAlbumMedia()
    }

    private fun setupRecyclerView() {

        mediaAdapter = MediaAdapter(emptyList())

        binding.rvAlbumMedia.layoutManager =
            GridLayoutManager(this, 2)

        binding.rvAlbumMedia.adapter = mediaAdapter
    }

    private fun canReadImages(): Boolean {

        return when {
            Build.VERSION.SDK_INT >= 34 ->
                hasPermission(Manifest.permission.READ_MEDIA_IMAGES) ||
                        hasPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

            Build.VERSION.SDK_INT >= 33 ->
                hasPermission(Manifest.permission.READ_MEDIA_IMAGES)

            else ->
                hasPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun canReadVideos(): Boolean {

        return when {
            Build.VERSION.SDK_INT >= 34 ->
                hasPermission(Manifest.permission.READ_MEDIA_VIDEO) ||
                        hasPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

            Build.VERSION.SDK_INT >= 33 ->
                hasPermission(Manifest.permission.READ_MEDIA_VIDEO)

            else ->
                hasPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun loadAlbumMedia() {

        val readImages = canReadImages()
        val readVideos = canReadVideos()

        if (!readImages && !readVideos) {
            showEmptyState()
            return
        }

        Thread {

            val mediaList = mutableListOf<Pair<Long, MediaModel>>()

            if (readImages) {
                loadMedia(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    false,
                    mediaList
                )
            }

            if (readVideos) {
                loadMedia(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    true,
                    mediaList
                )
            }

            val sortedMedia = mediaList
                .sortedByDescending { it.first }
                .map { it.second }

            runOnUiThread {

                mediaAdapter.updateMedia(sortedMedia)

                binding.tvEmptyState.visibility =
                    if (sortedMedia.isEmpty()) View.VISIBLE else View.GONE

                binding.rvAlbumMedia.visibility =
                    if (sortedMedia.isEmpty()) View.GONE else View.VISIBLE
            }

        }.start()
    }

    private fun loadMedia(
        collection: android.net.Uri,
        isVideo: Boolean,
        mediaList: MutableList<Pair<Long, MediaModel>>
    ) {

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.Images.ImageColumns.BUCKET_ID
        )

        val selection =
            "${MediaStore.Images.ImageColumns.BUCKET_ID} = ?"

        try {

            contentResolver.query(
                collection,
                projection,
                selection,
                arrayOf(albumId),
                "${MediaStore.MediaColumns.DATE_ADDED} DESC"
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

                    val uri = ContentUris.withAppendedId(
                        collection,
                        id
                    )

                    val date = java.text.SimpleDateFormat(
                        "dd MMM yyyy",
                        java.util.Locale.getDefault()
                    ).format(java.util.Date(dateAdded * 1000L))

                    val media = MediaModel(
                        uri = uri,
                        name = name,
                        date = date,
                        isVideo = isVideo
                    )

                    mediaList.add(dateAdded to media)
                }
            }

        } catch (exception: SecurityException) {
            // Permission may have changed.
        }
    }

    private fun showEmptyState() {
        binding.rvAlbumMedia.visibility = View.GONE
        binding.tvEmptyState.visibility = View.VISIBLE
    }
}
