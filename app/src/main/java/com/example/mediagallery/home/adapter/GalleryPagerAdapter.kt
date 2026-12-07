package com.example.mediagallery.home.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mediagallery.databinding.ItemGalleryPageBinding
import com.example.mediagallery.model.AlbumModel
import com.example.mediagallery.model.MediaModel

class GalleryPagerAdapter(
    private val onPermissionClick: () -> Unit,
    private val onAlbumClick: (String, String) -> Unit
) : RecyclerView.Adapter<GalleryPagerAdapter.PageViewHolder>() {

    companion object {
        const val PAGE_ALL = 0
        const val PAGE_PHOTOS = 1
        const val PAGE_VIDEOS = 2
        const val PAGE_ALBUMS = 3

        const val PAGE_COUNT = 4
    }

    private val pageHolders = mutableMapOf<Int, PageViewHolder>()

    private var allMedia = emptyList<MediaModel>()
    private var allAlbums = emptyList<AlbumModel>()
    private var albumSearchQuery = ""

    inner class PageViewHolder(
        val binding: ItemGalleryPageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        var pagePosition = -1
        var mediaAdapter: MediaAdapter? = null
        var albumAdapter: AlbumAdapter? = null

        init {
            binding.rvPageMedia.layoutManager =
                GridLayoutManager(binding.root.context, 2)

            binding.btnPageGrantPermission.setOnClickListener {
                onPermissionClick()
            }
        }

        fun bindPage(position: Int) {
            pagePosition = position
            mediaAdapter = null
            albumAdapter = null

            when (position) {
                PAGE_ALL, PAGE_PHOTOS, PAGE_VIDEOS -> {
                    mediaAdapter = MediaAdapter(emptyList())
                    binding.rvPageMedia.adapter = mediaAdapter
                    updateMediaData()
                }

                PAGE_ALBUMS -> {
                    albumAdapter = AlbumAdapter(emptyList()) { album ->
                        onAlbumClick(album.id, album.name)
                    }

                    binding.rvPageMedia.adapter = albumAdapter
                    albumAdapter?.updateAlbums(allAlbums)
                }
            }
        }

        fun updateMediaData() {
            val filteredMedia = when (pagePosition) {
                PAGE_PHOTOS -> allMedia.filter { !it.isVideo }
                PAGE_VIDEOS -> allMedia.filter { it.isVideo }
                else -> allMedia
            }

            mediaAdapter?.updateMedia(filteredMedia)
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): PageViewHolder {
        val binding = ItemGalleryPageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return PageViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: PageViewHolder,
        position: Int
    ) {
        pageHolders[position] = holder
        holder.bindPage(position)
    }

    override fun onViewRecycled(holder: PageViewHolder) {
        pageHolders.remove(holder.pagePosition)
        super.onViewRecycled(holder)
    }

    override fun getItemCount(): Int = PAGE_COUNT

    fun updateMedia(media: List<MediaModel>) {
        allMedia = media
        pageHolders.values.forEach { it.updateMediaData() }
    }

    fun updateAlbums(albums: List<AlbumModel>) {
        allAlbums = albums
        updateFilteredAlbums()
    }
    fun filterAlbums(query: String) {
        albumSearchQuery = query
        updateFilteredAlbums()
    }

    private fun updateFilteredAlbums() {
        val filteredAlbums = allAlbums.filter { album ->
            album.name.contains(albumSearchQuery, ignoreCase = true)
        }

        pageHolders.values.forEach { holder ->
            holder.albumAdapter?.updateAlbums(filteredAlbums)
        }
    }

    fun showPermissionRequired(show: Boolean) {
        pageHolders.values.forEach { holder ->
            holder.binding.layoutPagePermissionCard.visibility =
                if (show) android.view.View.VISIBLE
                else android.view.View.GONE

            holder.binding.rvPageMedia.visibility =
                if (show) android.view.View.GONE
                else android.view.View.VISIBLE
        }
    }
}
