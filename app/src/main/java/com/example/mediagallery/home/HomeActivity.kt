package com.example.mediagallery.home

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import com.example.mediagallery.databinding.ActivityHomeBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import com.example.mediagallery.home.adapter.AlbumAdapter
import com.example.mediagallery.home.adapter.MediaAdapter
import com.example.mediagallery.R
import com.example.mediagallery.model.AlbumModel
import com.example.mediagallery.model.MediaModel
import java.util.LinkedHashMap

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var mediaAdapter: MediaAdapter
    private lateinit var albumAdapter: AlbumAdapter

    private var allAlbumsList = listOf<AlbumModel>()

    // Complete media list
    private var allMediaList = listOf<MediaModel>()

    // Currently selected category
    private var selectedCategory = "All"

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {
            if (hasMediaPermission()) {
                loadMedia()
            } else {
                Toast.makeText(
                    this,
                    "Media permission denied",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupCategoryClicks()
        setupSearch()
        checkMediaPermission()
    }

    // RecyclerView setup
    private fun setupRecyclerView() {

        mediaAdapter = MediaAdapter(emptyList())

        binding.rvPhotos.layoutManager =
            GridLayoutManager(this, 2)

        binding.rvPhotos.adapter = mediaAdapter
    }

    // Category click listeners
    private fun setupCategoryClicks() {

        binding.tvAll.setOnClickListener {
            selectCategory("All", binding.tvAll)
        }

        binding.tvPhotos.setOnClickListener {
            selectCategory("Photos", binding.tvPhotos)
        }

        binding.tvVideos.setOnClickListener {
            selectCategory("Videos", binding.tvVideos)
        }

        binding.tvAlbums.setOnClickListener {
            selectCategory("Albums", binding.tvAlbums)
        }
    }

    // Select category and filter media
    private fun selectCategory(
        category: String,
        selectedView: TextView
    ) {

        selectedCategory = category
        if (category != "Albums") {

            binding.etSearch.text.clear()

            binding.layoutSearchBar.visibility = View.GONE
        }

        // Update section heading
        binding.tvSectionTitle.text = when (category) {
            "Photos" -> getString(R.string.recent_photos)
            "Videos" -> getString(R.string.recent_videos)
            "Albums" -> getString(R.string.album_cover)
            else -> getString(R.string.gallery_data)
        }

        // Reset all category styles
        val categories = listOf(
            binding.tvAll,
            binding.tvPhotos,
            binding.tvVideos,
            binding.tvAlbums
        )

        categories.forEach { categoryView ->

            categoryView.setBackgroundColor(Color.TRANSPARENT)

            categoryView.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.text_secondary
                )
            )
        }

        // Highlight selected category
        selectedView.setBackgroundResource(
            R.drawable.bg_category_selected
        )

        selectedView.setTextColor(
            ContextCompat.getColor(
                this,
                R.color.white
            )
        )

        // Show selected category
        if (category == "Albums") {

            loadAlbums()

        } else {

            binding.rvPhotos.adapter = mediaAdapter
            filterMedia()
        }
    }

    // Filter media according to selected category
    private fun filterMedia() {

        val filteredList = when (selectedCategory) {

            "Photos" -> {
                allMediaList.filter { !it.isVideo }
            }

            "Videos" -> {
                allMediaList.filter { it.isVideo }
            }

            else -> {
                allMediaList
            }
        }

        mediaAdapter.updateMedia(filteredList)
    }

    private fun setupSearch() {

        // Search icon click
        binding.btnSearch.setOnClickListener {

            if (selectedCategory == "Albums") {

                binding.layoutSearchBar.visibility = View.VISIBLE
                binding.etSearch.requestFocus()

            } else {

                Toast.makeText(
                    this,
                    "Search is available only in Albums",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // Search text change
        binding.etSearch.addTextChangedListener(
            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {

                    filterAlbums(s.toString())
                }

                override fun afterTextChanged(s: Editable?) {}
            }
        )

        // Close search
        binding.btnCloseSearch.setOnClickListener {

            binding.etSearch.text.clear()

            binding.layoutSearchBar.visibility = View.GONE

            filterAlbums("")
        }
    }
    private fun filterAlbums(query: String) {

        val filteredAlbums = allAlbumsList.filter { album ->

            album.name.contains(
                query.trim(),
                ignoreCase = true
            )
        }

        albumAdapter.updateAlbums(filteredAlbums)
    }

    // Load albums from MediaStore
    private fun loadAlbums() {

        val readImages = canReadImages()
        val readVideos = canReadVideos()

        if (!readImages && !readVideos) return

        Thread {

            data class AlbumInfo(
                val id: String,
                val name: String,
                var coverUri: Uri,
                var mediaCount: Int
            )

            val albumMap = LinkedHashMap<String, AlbumInfo>()

            val collection =
                MediaStore.Files.getContentUri("external")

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

            val selection =
                "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (${mediaTypes.joinToString(",") { "?" }})"

            val sortOrder =
                "${MediaStore.MediaColumns.DATE_ADDED} DESC"

            try {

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
                            ?: getString(R.string.unknown_album)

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

            } catch (exception: SecurityException) {
                // Handle permission errors
            }

            val albums = albumMap.values.map { album ->

                AlbumModel(
                    id = album.id,
                    name = album.name,
                    coverUri = album.coverUri,
                    mediaCount = album.mediaCount
                )
            }

            Handler(Looper.getMainLooper()).post {

                if (selectedCategory == "Albums") {

                    allAlbumsList = albums

                    albumAdapter = AlbumAdapter(allAlbumsList)

                    binding.rvPhotos.adapter = albumAdapter

                    filterAlbums(binding.etSearch.text.toString())
                }
            }

        }.start()
    }

    // Permission check
    private fun checkPermission(permission: String): Boolean {

        return ContextCompat.checkSelfPermission(
            this,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun canReadImages(): Boolean {

        return when {
            Build.VERSION.SDK_INT >= 34 ->
                checkPermission(Manifest.permission.READ_MEDIA_IMAGES) ||
                        checkPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

            Build.VERSION.SDK_INT >= 33 ->
                checkPermission(Manifest.permission.READ_MEDIA_IMAGES)

            else ->
                checkPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun canReadVideos(): Boolean {

        return when {
            Build.VERSION.SDK_INT >= 34 ->
                checkPermission(Manifest.permission.READ_MEDIA_VIDEO) ||
                        checkPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

            Build.VERSION.SDK_INT >= 33 ->
                checkPermission(Manifest.permission.READ_MEDIA_VIDEO)

            else ->
                checkPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun hasMediaPermission(): Boolean {
        return canReadImages() || canReadVideos()
    }

    // Request media permissions
    private fun checkMediaPermission() {

        if (hasMediaPermission()) {
            loadMedia()
            return
        }

        val permissions = when {
            Build.VERSION.SDK_INT >= 34 -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )

            Build.VERSION.SDK_INT >= 33 -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO
            )

            else -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE
            )
        }

        permissionLauncher.launch(permissions)
    }

    // Load images and videos
    private fun loadMedia() {

        val mediaItems = mutableListOf<Pair<Long, MediaModel>>()

        if (canReadImages()) {
            loadMediaFromStore(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                false,
                mediaItems
            )
        }

        if (canReadVideos()) {
            loadMediaFromStore(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaItems
            )
        }

        // Latest media first
        allMediaList = mediaItems
            .sortedByDescending { it.first }
            .map { it.second }

        // Show according to selected category
        if (selectedCategory == "Albums") {
            loadAlbums()
        } else {
            filterMedia()
        }
    }

    // Read media from MediaStore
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

        try {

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

        } catch (exception: SecurityException) {
            // Handle permission errors
        }
    }
}
