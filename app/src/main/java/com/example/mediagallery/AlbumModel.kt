
package com.example.mediagallery

import android.net.Uri

data class AlbumModel(
    val id: String,
    val name: String,
    val coverUri: Uri,
    val mediaCount: Int
)
