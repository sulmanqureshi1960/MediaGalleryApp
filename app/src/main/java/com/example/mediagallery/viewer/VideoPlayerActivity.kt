package com.example.mediagallery.viewer

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.mediagallery.R
import com.example.mediagallery.databinding.ActivityVideoPlayerBinding

class VideoPlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVideoPlayerBinding
    private var exoPlayer: ExoPlayer? = null
    private var videoUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityVideoPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val uriString = intent.getStringExtra("video_uri")

        if (uriString.isNullOrEmpty()) {
            finish()
            return
        }

        videoUri = Uri.parse(uriString)
    }

    private fun initializePlayer() {
        val uri = videoUri ?: return

        exoPlayer = ExoPlayer.Builder(this).build().also { player ->

            binding.playerView.player = player

            val mediaItem = MediaItem.fromUri(uri)

            player.setMediaItem(mediaItem)

            player.addListener(object : Player.Listener {

                override fun onPlayerError(error: PlaybackException) {
                    Toast.makeText(
                        this@VideoPlayerActivity,
                        R.string.video_playback_error,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })

            player.prepare()
            player.playWhenReady = true
        }
    }

    private fun releasePlayer() {
        binding.playerView.player = null
        exoPlayer?.release()
        exoPlayer = null
    }

    override fun onStart() {
        super.onStart()
        initializePlayer()
    }

    override fun onStop() {
        super.onStop()
        releasePlayer()
    }
}
