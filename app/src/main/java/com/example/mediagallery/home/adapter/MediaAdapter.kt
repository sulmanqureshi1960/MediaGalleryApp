package com.example.mediagallery.home.adapter

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.mediagallery.databinding.ItemMediaBinding
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.example.mediagallery.viewer.ImageViewerActivity
import com.example.mediagallery.viewer.VideoPlayerActivity
import com.example.mediagallery.model.MediaModel

class MediaAdapter(
    private var mediaList: List<MediaModel>
) : RecyclerView.Adapter<MediaAdapter.MediaViewHolder>() {

    // ViewHolder: XML views ko hold karta hai
    inner class MediaViewHolder(
        private val binding: ItemMediaBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        // Media data ko XML views mein set karta hai


        fun bind(media: MediaModel) {

            // Load image or video thumbnail
            val request = Glide.with(binding.root)
                .asBitmap()
                .load(media.uri)
                .centerCrop()

            if (media.isVideo) {
                request
                    .apply(RequestOptions().frame(1_000_000))
                    .into(binding.ivMedia)
            } else {
                request.into(binding.ivMedia)
            }

            binding.tvMediaName.text = media.name
            binding.tvMediaDate.text = media.date

            binding.ivVideoIcon.visibility =
                if (media.isVideo) View.VISIBLE else View.GONE

            binding.ivMedia.setOnClickListener {

                val context = binding.root.context

                val intent = if (media.isVideo) {
                    Intent(
                        context,
                        VideoPlayerActivity::class.java
                    ).apply {
                        putExtra("video_uri", media.uri.toString())
                    }
                } else {
                    Intent(
                        context,
                        ImageViewerActivity::class.java
                    ).apply {
                        putExtra("image_uri", media.uri.toString())
                    }
                }

                context.startActivity(intent)
            }
        }


    }

    // XML layout ko ViewHolder ke saath attach karta hai
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): MediaViewHolder {

        val binding = ItemMediaBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return MediaViewHolder(binding)
    }

    // List se correct media item select karta hai
    override fun onBindViewHolder(
        holder: MediaViewHolder,
        position: Int
    ) {
        holder.bind(mediaList[position])
    }

    // Total media items ki quantity return karta hai
    override fun getItemCount(): Int {
        return mediaList.size
    }

    // New media list receive karke RecyclerView update karta hai
    fun updateMedia(newMediaList: List<MediaModel>) {
        mediaList = newMediaList
        notifyDataSetChanged()
    }
}
