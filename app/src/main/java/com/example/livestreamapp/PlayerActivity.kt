package com.example.livestreamapp

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class PlayerActivity : AppCompatActivity() {
    private var player: ExoPlayer? = null
    private var fallbackUrl: String? = null
    private var triedFallback = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)

        val streamUrl = intent.getStringExtra(EXTRA_STREAM_URL)
            ?.takeIf(String::isNotBlank)
            ?: return
        fallbackUrl = intent.getStringExtra(EXTRA_FALLBACK_URL)?.takeIf(String::isNotBlank)
        val playerView = findViewById<PlayerView>(R.id.playerView)

        player = ExoPlayer.Builder(this).build().also { exo ->
            playerView.player = exo
            exo.addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    val backup = fallbackUrl?.takeIf { !triedFallback && it != streamUrl } ?: return
                    triedFallback = true
                    exo.setMediaItem(MediaItem.fromUri(backup))
                    exo.prepare()
                    exo.playWhenReady = true
                }
            })
            exo.setMediaItem(MediaItem.fromUri(streamUrl))
            exo.prepare()
            exo.playWhenReady = true
        }
    }

    override fun onStop() {
        super.onStop()
        player?.release()
        player = null
    }

    companion object {
        const val EXTRA_STREAM_URL = "STREAM_URL"
        const val EXTRA_FALLBACK_URL = "FALLBACK_STREAM_URL"
    }
}
