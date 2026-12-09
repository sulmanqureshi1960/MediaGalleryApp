
package com.example.mediagallery.home

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.viewpager2.widget.ViewPager2
import com.example.mediagallery.R
import com.example.mediagallery.databinding.ActivityHomeBinding
import com.example.mediagallery.home.adapter.GalleryPagerAdapter
import com.example.mediagallery.model.AlbumModel
import com.example.mediagallery.model.MediaModel
import com.example.mediagallery.ui.profile.ProfileActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.LinkedHashMap
import java.util.Locale
import android.graphics.Color
import android.content.Context
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.EditorInfo


class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var galleryPagerAdapter: GalleryPagerAdapter

    private var allAlbumsList = listOf<AlbumModel>()
    private var allMediaList = listOf<MediaModel>()

    private var selectedCategory = "All"

    private val mainHandler = Handler(Looper.getMainLooper())

    // Prevent duplicate background loading
    private var isMediaLoading = false

    private var lastPermissionState: Boolean? = null
    private var isMediaLoaded = false
    private var isAlbumLoading = false

    companion object {
        private const val PREFS_NAME = "media_permission"
        private const val DENIAL_COUNT = "denial_count"
        private const val MAX_DENIALS = 3
    }

    // Start gallery loader
    private fun startGalleryLoader() {
        binding.galleryLoader.visibility = View.VISIBLE
    }
    // Stop gallery loader
    private fun stopGalleryLoader() {
        binding.galleryLoader.visibility = View.GONE
    }
    private val imageViewerLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val deletedUri = result.data
                    ?.getStringExtra("deleted_image_uri")
                    ?.let(Uri::parse)

                deletedUri?.let { uri ->

                    allMediaList = allMediaList.filterNot {
                        it.uri == uri
                    }

                    galleryPagerAdapter.updateMedia(allMediaList)
                }
            }
        }
    // Permission launcher
    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {

            val preferences = getSharedPreferences(
                PREFS_NAME,
                MODE_PRIVATE
            )

            if (hasMediaPermission()) {

                preferences.edit()
                    .putInt(DENIAL_COUNT, 0)
                    .apply()

            } else {

                val denialCount = preferences.getInt(
                    DENIAL_COUNT,
                    0
                ) + 1

                preferences.edit()
                    .putInt(DENIAL_COUNT, denialCount)
                    .apply()

                Toast.makeText(
                    this,
                    "Media permission is required to access your gallery.",
                    Toast.LENGTH_SHORT
                ).show()
            }

            checkMediaPermission()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(
            window,
            binding.root
        ).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                0,
                systemBars.top,
                0,
                systemBars.bottom
            )

            insets
        }

        setupRecyclerView()
        setupCategoryClicks()

        binding.btnSearch.visibility = View.GONE

        setupSearch()
        setupProfileClick()
    }

    // Refresh permissions and media when Home resumes
    override fun onResume() {
        super.onResume()

        if (
            ::binding.isInitialized &&
            ::galleryPagerAdapter.isInitialized
        ) {
            checkMediaPermission()
        }
    }

    // ViewPager2 setup
    private fun setupRecyclerView() {

        galleryPagerAdapter = GalleryPagerAdapter(
            onPermissionClick = {
                requestMediaPermission()
            },
            onAlbumClick = { albumId, albumName ->

                val intent = Intent(
                    this,
                    AlbumDetailActivity::class.java
                )

                intent.putExtra("album_id", albumId)
                intent.putExtra("album_name", albumName)

                imageViewerLauncher.launch(intent)
            }
        )

        binding.viewPagerGallery.apply {
            adapter = galleryPagerAdapter
            offscreenPageLimit = GalleryPagerAdapter.PAGE_COUNT - 1
        }
    }

    // Category tabs and swipe navigation
    private fun setupCategoryClicks() {

        binding.tvAll.setOnClickListener {
            binding.viewPagerGallery.currentItem =
                GalleryPagerAdapter.PAGE_ALL
        }

        binding.tvPhotos.setOnClickListener {
            binding.viewPagerGallery.currentItem =
                GalleryPagerAdapter.PAGE_PHOTOS
        }

        binding.tvVideos.setOnClickListener {
            binding.viewPagerGallery.currentItem =
                GalleryPagerAdapter.PAGE_VIDEOS
        }

        binding.tvAlbums.setOnClickListener {
            binding.viewPagerGallery.currentItem =
                GalleryPagerAdapter.PAGE_ALBUMS
        }

        binding.viewPagerGallery.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {

                override fun onPageSelected(position: Int) {
                    super.onPageSelected(position)

                    val category = when (position) {
                        GalleryPagerAdapter.PAGE_ALL -> "All"
                        GalleryPagerAdapter.PAGE_PHOTOS -> "Photos"
                        GalleryPagerAdapter.PAGE_VIDEOS -> "Videos"
                        GalleryPagerAdapter.PAGE_ALBUMS -> "Albums"
                        else -> "All"
                    }

                    val selectedTab = when (position) {
                        GalleryPagerAdapter.PAGE_ALL -> binding.tvAll
                        GalleryPagerAdapter.PAGE_PHOTOS -> binding.tvPhotos
                        GalleryPagerAdapter.PAGE_VIDEOS -> binding.tvVideos
                        GalleryPagerAdapter.PAGE_ALBUMS -> binding.tvAlbums
                        else -> binding.tvAll
                    }

                    selectCategory(category, selectedTab)
                }
            }
        )
    }

    // Profile navigation
    private fun setupProfileClick() {

        binding.btnProfile.setOnClickListener {
            startActivity(
                Intent(this, ProfileActivity::class.java)
            )
        }
    }

    // Update selected category and UI
    private fun selectCategory(
        category: String,
        selectedTab: TextView
    ) {

        selectedCategory = category

        val isAlbumSelected = category == "Albums"

        binding.btnSearch.visibility =
            if (isAlbumSelected) View.VISIBLE else View.GONE

        if (!isAlbumSelected) {
            hideKeyboard()
            binding.layoutSearchBar.visibility = View.GONE
            binding.etSearch.text.clear()
        }

        binding.tvSectionTitle.text = when (category) {
            "All" -> getString(R.string.gallery_data)
            "Photos" -> getString(R.string.recent_photos)
            "Videos" -> getString(R.string.recent_videos)
            "Albums" -> getString(R.string.album_cover)
            else -> getString(R.string.gallery_data)
        }

        val tabs = listOf(
            binding.tvAll,
            binding.tvPhotos,
            binding.tvVideos,
            binding.tvAlbums
        )

        tabs.forEach { tab ->

            tab.setBackgroundResource(android.R.color.transparent)

            tab.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.text_secondary
                )
            )
        }

        selectedTab.setBackgroundResource(
            R.drawable.bg_category_selected
        )

        selectedTab.setTextColor(
            ContextCompat.getColor(
                this,
                R.color.white
            )
        )

        if (!hasMediaPermission()) {
            stopGalleryLoader()
            clearMedia()
            showPermissionCard(true)
            return
        }

        showPermissionCard(false)

        when (category) {
            "Albums" -> {
                if (allAlbumsList.isEmpty()) {
                    loadAlbums()
                } else {
                    galleryPagerAdapter.updateAlbums(allAlbumsList)
                }
            }

            else -> {
                galleryPagerAdapter.updateMedia(allMediaList)
            }
        }
    }

    // Search setup

    private fun setupSearch() {

        binding.btnSearch.setOnClickListener {

            if (selectedCategory != "Albums") {
                return@setOnClickListener
            }

            if (!hasMediaPermission()) {
                showPermissionCard(true)
                return@setOnClickListener
            }

            binding.layoutSearchBar.visibility = View.VISIBLE

            // Open keyboard on first click
            binding.etSearch.post {
                binding.etSearch.requestFocus()

                val inputMethodManager =
                    getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager

                inputMethodManager.showSoftInput(
                    binding.etSearch,
                    InputMethodManager.SHOW_IMPLICIT
                )
            }
        }

        // Filter albums while typing
        binding.etSearch.addTextChangedListener(
            object : android.text.TextWatcher {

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

                override fun afterTextChanged(s: android.text.Editable?) {}
            }
        )

        // Hide keyboard when Search / Enter is pressed
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->

            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                actionId == EditorInfo.IME_ACTION_DONE
            ) {
                hideKeyboard()
                true
            } else {
                false
            }
        }

        // Close search
        binding.btnCloseSearch.setOnClickListener {
            hideKeyboard()
            binding.etSearch.text.clear()
            binding.layoutSearchBar.visibility = View.GONE
            filterAlbums("")
        }
    }
    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE)
                as android.view.inputmethod.InputMethodManager

        imm.hideSoftInputFromWindow(
            binding.etSearch.windowToken,
            0
        )

        binding.etSearch.clearFocus()
    }


    // Filter albums
    private fun filterAlbums(query: String) {
        galleryPagerAdapter.filterAlbums(query)
    }

    // Load albums from MediaStore
    private fun loadAlbums() {

        if (isAlbumLoading) return

        val readImages = canReadImages()
        val readVideos = canReadVideos()

        if (!readImages && !readVideos) {
            stopGalleryLoader()
            clearMedia()
            showPermissionCard(true)
            return
        }

        isAlbumLoading = true

// Show loader only when albums have not been loaded yet
        if (allAlbumsList.isEmpty()) {
            startGalleryLoader()
        }

        Thread {

            data class AlbumInfo(
                val id: String,
                val name: String,
                val coverUri: Uri,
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
                // Permission may have changed
            }

            val albums = albumMap.values.map { album ->

                AlbumModel(
                    id = album.id,
                    name = album.name,
                    coverUri = album.coverUri,
                    mediaCount = album.mediaCount
                )
            }

            mainHandler.post {

                isAlbumLoading = false

                if (
                    selectedCategory == "Albums" &&
                    hasMediaPermission()
                ) {

                    allAlbumsList = albums

                    galleryPagerAdapter.updateAlbums(allAlbumsList)

                    showPermissionCard(false)
                } else if (!hasMediaPermission()) {
                    showPermissionCard(true)
                }

                stopGalleryLoader()
            }

        }.start()
    }

    // Check individual permission
    private fun checkPermission(permission: String): Boolean {

        return ContextCompat.checkSelfPermission(
            this,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    // Check image permission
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

    // Check video permission
    private fun canReadVideos(): Boolean {

        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                checkPermission(Manifest.permission.READ_MEDIA_VIDEO)

            else ->
                checkPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    // Check whether any media permission is available
    private fun hasMediaPermission(): Boolean {
        return canReadImages() || canReadVideos()
    }

    // Check permission and refresh media
    private fun checkMediaPermission() {

        val permissionGranted = hasMediaPermission()

        if (permissionGranted) {

            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putInt(DENIAL_COUNT, 0)
                .apply()

            showPermissionCard(false)

            // Refresh media silently whenever HomeActivity resumes
            loadMedia()

        } else {

            if (lastPermissionState != false) {
                isMediaLoaded = false
                clearMedia()
            }

            stopGalleryLoader()
            showPermissionCard(true)
        }

        lastPermissionState = permissionGranted
    }

    // Show or hide permission card
    private fun showPermissionCard(show: Boolean) {
        galleryPagerAdapter.showPermissionRequired(show)
    }

    // Clear media
    private fun clearMedia() {

        allMediaList = emptyList()
        allAlbumsList = emptyList()

        galleryPagerAdapter.updateMedia(emptyList())
        galleryPagerAdapter.updateAlbums(emptyList())
    }

    // Request permission according to Android version
    private fun requestMediaPermission() {

        val preferences = getSharedPreferences(
            PREFS_NAME,
            MODE_PRIVATE
        )

        val denialCount = preferences.getInt(
            DENIAL_COUNT,
            0
        )

        if (denialCount >= MAX_DENIALS && !hasMediaPermission()) {

            AlertDialog.Builder(this)
                .setTitle("Permission Required")
                .setMessage(
                    "You have denied media permission multiple times. " +
                            "Please allow it from App Settings to access your gallery."
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Open Settings") { _, _ ->

                    val settingsIntent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                    ).apply {
                        data = Uri.fromParts(
                            "package",
                            packageName,
                            null
                        )
                    }

                    startActivity(settingsIntent)
                }
                .show()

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

            Build.VERSION.SDK_INT >= 29 -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE
            )

            else -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        }

        permissionLauncher.launch(permissions)
    }

    // Load images and videos in background
    private fun loadMedia() {

        if (isMediaLoading) return

        val readImages = canReadImages()
        val readVideos = canReadVideos()


        if (!readImages && !readVideos) {
            isMediaLoaded = false
            stopGalleryLoader()
            clearMedia()
            showPermissionCard(true)
            return
        }

        isMediaLoading = true

        // Show loader only on first load
        if (!isMediaLoaded) {
            startGalleryLoader()
        }

        Thread {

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

            val sortedMedia = mediaItems
                .sortedByDescending { it.first }
                .map { it.second }

            mainHandler.post {

                isMediaLoading = false

                if (!hasMediaPermission()) {
                    isMediaLoaded = false
                    clearMedia()
                    showPermissionCard(true)
                    stopGalleryLoader()
                    return@post
                }

                allMediaList = sortedMedia

                galleryPagerAdapter.updateMedia(allMediaList)

                isMediaLoaded = true

                if (selectedCategory == "Albums") {
                    loadAlbums()
                }

                showPermissionCard(false)
                stopGalleryLoader()
            }

        }.start()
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
            // Permission may have been revoked
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
