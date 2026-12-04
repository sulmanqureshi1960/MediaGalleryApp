package com.example.mediagallery

import android.net.Uri

data class MediaModel(
    val uri: Uri,
    val name: String,
    val date: String,
    val isVideo: Boolean
)
