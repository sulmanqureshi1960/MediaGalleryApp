package com.example.mediagallery.home.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.mediagallery.databinding.ItemAlbumBinding
import com.example.mediagallery.model.AlbumModel

class AlbumAdapter(
    private var albums: List<AlbumModel>,
    private val onAlbumClick: (AlbumModel) -> Unit
) : RecyclerView.Adapter<AlbumAdapter.AlbumViewHolder>() {

    inner class AlbumViewHolder(
        private val binding: ItemAlbumBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(album: AlbumModel) {

            binding.tvAlbumName.text = album.name

            binding.tvAlbumCount.text =
                "${album.mediaCount} items"

            Glide.with(binding.root)
                .load(album.coverUri)
                .centerCrop()
                .into(binding.ivAlbumCover)

            binding.root.setOnClickListener {
                onAlbumClick(album)
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): AlbumViewHolder {

        val binding = ItemAlbumBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return AlbumViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: AlbumViewHolder,
        position: Int
    ) {
        holder.bind(albums[position])
    }

    override fun getItemCount(): Int = albums.size


    fun updateAlbums(newAlbums: List<AlbumModel>) {
        albums = newAlbums
        notifyDataSetChanged()
    }

}
