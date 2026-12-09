package com.example.mediagallery.home.adapter

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.AsyncListDiffer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.example.mediagallery.databinding.ItemMediaBinding
import com.example.mediagallery.model.MediaModel
import com.example.mediagallery.viewer.ImageViewerActivity
import com.example.mediagallery.viewer.VideoPlayerActivity

class MediaAdapter(
    private var mediaList: List<MediaModel>
) : RecyclerView.Adapter<MediaAdapter.MediaViewHolder>() {

    private val differ = AsyncListDiffer(this, DIFF_CALLBACK)

    inner class MediaViewHolder(
        private val binding: ItemMediaBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(media: MediaModel) {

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
                    Intent(context, VideoPlayerActivity::class.java).apply {
                        putExtra("video_uri", media.uri.toString())
                    }
                } else {
                    Intent(context, ImageViewerActivity::class.java).apply {
                        putExtra("image_uri", media.uri.toString())
                    }
                }

                context.startActivity(intent)
            }
        }
    }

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

    override fun onBindViewHolder(
        holder: MediaViewHolder,
        position: Int
    ) {
        holder.bind(differ.currentList[position])
    }

    override fun getItemCount(): Int {
        return differ.currentList.size
    }

    fun updateMedia(newMediaList: List<MediaModel>) {
        differ.submitList(newMediaList)
    }

    companion object {

        private val DIFF_CALLBACK =
            object : DiffUtil.ItemCallback<MediaModel>() {

                override fun areItemsTheSame(
                    oldItem: MediaModel,
                    newItem: MediaModel
                ): Boolean {
                    return oldItem.uri == newItem.uri
                }

                override fun areContentsTheSame(
                    oldItem: MediaModel,
                    newItem: MediaModel
                ): Boolean {
                    return oldItem == newItem
                }
            }
    }
}
