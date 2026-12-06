package com.example.mediagallery.viewer

import android.net.Uri
import android.os.Bundle
import android.widget.MediaController
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.mediagallery.R
import com.example.mediagallery.databinding.ActivityVideoPlayerBinding

class VideoPlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVideoPlayerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityVideoPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val videoUri = intent.getStringExtra("video_uri")

        if (videoUri != null) {
            val controller = MediaController(this)
            controller.setAnchorView(binding.videoView)

            binding.videoView.setMediaController(controller)
            binding.videoView.setVideoURI(Uri.parse(videoUri))

            binding.videoView.setOnPreparedListener {
                binding.videoView.start()
            }

            binding.videoView.setOnErrorListener { _, _, _ ->
                Toast.makeText(
                    this,
                    getString(R.string.video_playback_error),
                    Toast.LENGTH_SHORT
                ).show()
                true
            }
        }
    }
}
