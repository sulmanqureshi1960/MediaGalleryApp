
package com.example.mediagallery.viewer

import android.Manifest
import android.app.RecoverableSecurityException
import android.content.ClipData
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.mediagallery.R
import com.example.mediagallery.databinding.ActivityImageViewerBinding
import com.yalantis.ucrop.UCrop
import com.yalantis.ucrop.UCropActivity
import java.io.File

class ImageViewerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityImageViewerBinding
    private var imageUri: Uri? = null

    companion object {
        private const val REQUEST_DELETE = 100
        private const val PREF_NAME = "delete_permission"
        private const val KEY_REQUESTED = "write_permission_requested"
    }

    private val permissionPrefs by lazy {
        getSharedPreferences(PREF_NAME, MODE_PRIVATE)
    }

    private val writePermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                deleteImage()
            } else {
                val requestedBefore =
                    permissionPrefs.getBoolean(KEY_REQUESTED, false)

                if (
                    requestedBefore &&
                    !shouldShowRequestPermissionRationale(
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    )
                ) {
                    showSettingsDialog()
                } else {
                    showDeleteError()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityImageViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val uriString = intent.getStringExtra("image_uri")

        if (uriString == null) {
            finish()
            return
        }

        imageUri = Uri.parse(uriString)
        binding.ivFullImage.setImageURI(imageUri)

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnShare.setOnClickListener {
            shareImage()
        }

        // Single click to start deletion
        binding.btnDelete.setOnClickListener {
            deleteImage()
        }

        binding.btnMore.setOnClickListener {
            showImageDetails()
        }

        binding.btnEdit.setOnClickListener {
            openImageEditor()
        }
    }

    // ---------------- IMAGE EDITOR ----------------

    private fun openImageEditor() {
        val sourceUri = imageUri ?: return

        val destinationFile = File(
            cacheDir,
            "cropped_${System.currentTimeMillis()}.jpg"
        )

        val destinationUri = Uri.fromFile(destinationFile)

        val options = UCrop.Options().apply {

            setToolbarTitle(getString(R.string.edit_image_title))

            setToolbarColor(
                ContextCompat.getColor(
                    this@ImageViewerActivity,
                    R.color.black
                )
            )

            setActiveControlsWidgetColor(
                ContextCompat.getColor(
                    this@ImageViewerActivity,
                    R.color.white
                )
            )

            setFreeStyleCropEnabled(true)

            setAllowedGestures(
                UCropActivity.ALL,
                UCropActivity.ALL,
                UCropActivity.ALL
            )

            setMaxScaleMultiplier(10f)
            setShowCropGrid(true)
            setShowCropFrame(true)
            setCompressionQuality(95)
        }

        UCrop.of(sourceUri, destinationUri)
            .withOptions(options)
            .withMaxResultSize(3000, 3000)
            .start(this)
    }

    // ---------------- SHARE IMAGE ----------------

    private fun shareImage() {
        val uri = imageUri ?: return

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"

            putExtra(Intent.EXTRA_STREAM, uri)

            clipData = ClipData.newUri(
                contentResolver,
                getString(R.string.image),
                uri
            )

            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        startActivity(
            Intent.createChooser(
                shareIntent,
                getString(R.string.share_image)
            )
        )
    }

    // ---------------- DELETE IMAGE ----------------

    private fun deleteImage() {
        val uri = imageUri ?: return

        // Delete cropped image from app cache
        if (uri.scheme == "file") {

            val file = uri.path?.let { File(it) }

            if (file != null && file.exists() && file.delete()) {
                showDeletedMessage()
            } else {
                showDeleteError()
            }

            return
        }

        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                deleteImageAndroid11(uri)
            }

            Build.VERSION.SDK_INT == Build.VERSION_CODES.Q -> {
                deleteImageAndroid10(uri)
            }

            else -> {
                deleteImageAndroid9AndBelow(uri)
            }
        }
    }

    // ---------------- ANDROID 11 AND NEWER ----------------

    @RequiresApi(Build.VERSION_CODES.R)
    private fun deleteImageAndroid11(uri: Uri) {

        // Check special media management access on Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            if (!MediaStore.canManageMedia(this)) {
                showMediaManagementDialog()
                return
            }
        }

        try {
            val pendingIntent = MediaStore.createDeleteRequest(
                contentResolver,
                listOf(uri)
            )

            @Suppress("DEPRECATION")
            startIntentSenderForResult(
                pendingIntent.intentSender,
                REQUEST_DELETE,
                null,
                0,
                0,
                0
            )

        } catch (e: Exception) {
            e.printStackTrace()
            showDeleteError()
        }
    }

    // ---------------- ANDROID 12+ SETTINGS ----------------

    private fun showMediaManagementDialog() {

        AlertDialog.Builder(this)
            .setTitle(R.string.media_management_permission)
            .setMessage(R.string.media_management_permission_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.open_settings) { _, _ ->

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

                    val intent = Intent(
                        Settings.ACTION_REQUEST_MANAGE_MEDIA
                    ).apply {
                        data = Uri.parse("package:$packageName")
                    }

                    startActivity(intent)
                }
            }
            .show()
    }

    // ---------------- ANDROID 10 ----------------

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun deleteImageAndroid10(uri: Uri) {

        try {
            val deletedRows = contentResolver.delete(
                uri,
                null,
                null
            )

            if (deletedRows > 0) {
                showDeletedMessage()
            } else {
                showDeleteError()
            }

        } catch (e: RecoverableSecurityException) {

            try {
                @Suppress("DEPRECATION")
                startIntentSenderForResult(
                    e.userAction.actionIntent.intentSender,
                    REQUEST_DELETE,
                    null,
                    0,
                    0,
                    0
                )

            } catch (exception: IntentSender.SendIntentException) {
                showDeleteError()
            }

        } catch (e: Exception) {
            e.printStackTrace()
            showDeleteError()
        }
    }

    // ---------------- ANDROID 7, 8 AND 9 ----------------

    private fun deleteImageAndroid9AndBelow(uri: Uri) {

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            val requestedBefore =
                permissionPrefs.getBoolean(KEY_REQUESTED, false)

            if (
                requestedBefore &&
                !shouldShowRequestPermissionRationale(
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            ) {
                showSettingsDialog()

            } else {

                permissionPrefs.edit()
                    .putBoolean(KEY_REQUESTED, true)
                    .apply()

                writePermissionLauncher.launch(
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            }

            return
        }

        try {
            val deletedRows = contentResolver.delete(
                uri,
                null,
                null
            )

            if (deletedRows > 0) {
                showDeletedMessage()
            } else {
                showDeleteError()
            }

        } catch (e: Exception) {
            e.printStackTrace()
            showDeleteError()
        }
    }

    // ---------------- OPEN APP SETTINGS ----------------

    private fun showSettingsDialog() {

        AlertDialog.Builder(this)
            .setTitle(R.string.permission_required)
            .setMessage(R.string.storage_permission_settings_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.open_settings) { _, _ ->

                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null)
                )

                startActivity(intent)
            }
            .show()
    }

    // ---------------- DELETE RESULT ----------------

    private fun showDeletedMessage() {

        val resultIntent = Intent().apply {
            putExtra("deleted_image_uri", imageUri.toString())
        }

        setResult(RESULT_OK, resultIntent)
        finish()
    }

    private fun showDeleteError() {

        Toast.makeText(
            this,
            R.string.delete_failed,
            Toast.LENGTH_SHORT
        ).show()
    }

    // ---------------- IMAGE DETAILS ----------------

    private fun showImageDetails() {
        val uri = imageUri ?: return

        var fileName = getString(R.string.unknown)
        var fileSize = getString(R.string.unknown)

        contentResolver.query(
            uri,
            arrayOf(
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE
            ),
            null,
            null,
            null
        )?.use { cursor ->

            if (cursor.moveToFirst()) {

                val nameIndex =
                    cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)

                val sizeIndex =
                    cursor.getColumnIndex(OpenableColumns.SIZE)

                if (nameIndex >= 0) {
                    fileName =
                        cursor.getString(nameIndex) ?: fileName
                }

                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {

                    val bytes = cursor.getLong(sizeIndex)

                    fileSize =
                        android.text.format.Formatter
                            .formatShortFileSize(this, bytes)
                }
            }
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.image_details)
            .setMessage(
                getString(
                    R.string.image_details_format,
                    fileName,
                    fileSize
                )
            )
            .setPositiveButton(R.string.ok, null)
            .show()
    }

    // ---------------- ACTIVITY RESULT ----------------

    @Deprecated("Deprecated in Android API")
    @Suppress("DEPRECATION")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        // Image crop result
        if (requestCode == UCrop.REQUEST_CROP) {

            if (resultCode == RESULT_OK && data != null) {

                val editedUri = UCrop.getOutput(data)

                if (editedUri != null) {
                    imageUri = editedUri
                    binding.ivFullImage.setImageURI(editedUri)
                }

            } else if (resultCode == UCrop.RESULT_ERROR && data != null) {

                val error = UCrop.getError(data)

                Toast.makeText(
                    this,
                    error?.localizedMessage
                        ?: getString(R.string.edit_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }

            return
        }

        // Image delete result
        if (requestCode == REQUEST_DELETE) {

            if (resultCode == RESULT_OK) {
                showDeletedMessage()

            } else {
                Toast.makeText(
                    this,
                    R.string.delete_cancelled,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
