package com.example.livestreamapp

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class PlayerActivity : AppCompatActivity() {

    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var btnQuality: Button

    private var streams: List<StreamQuality> = emptyList()
    private var currentStreamIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)

        playerView = findViewById(R.id.playerView)
        btnQuality = findViewById(R.id.btnQuality)

        val channel = intent.getSerializableExtra("CHANNEL") as? ChannelItem
        streams = channel?.streams ?: emptyList()

        if (streams.isEmpty()) {
            Toast.makeText(this, "لا توجد روابط لهذه القناة", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        btnQuality.setOnClickListener { showQualityDialog() }
        initializePlayer()
    }

    private fun initializePlayer() {
        player = ExoPlayer.Builder(this).build().also { exoPlayer ->
            playerView.player = exoPlayer
            exoPlayer.addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    if (currentStreamIndex + 1 < streams.size) {
                        currentStreamIndex++
                        Toast.makeText(
                            this@PlayerActivity,
                            "تحويل تلقائي إلى ${streams[currentStreamIndex].quality}...",
                            Toast.LENGTH_SHORT
                        ).show()
                        playStream(streams[currentStreamIndex].url)
                    } else {
                        Toast.makeText(this@PlayerActivity, "تعذر تشغيل جميع المصادر", Toast.LENGTH_LONG).show()
                    }
                }
            })
            playStream(streams[currentStreamIndex].url)
        }
    }

    private fun showQualityDialog() {
        val labels = streams.map { it.quality }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("اختر الجودة")
            .setSingleChoiceItems(labels, currentStreamIndex) { dialog, which ->
                currentStreamIndex = which
                playStream(streams[currentStreamIndex].url)
                dialog.dismiss()
            }
            .show()
    }

    private fun playStream(url: String) {
        btnQuality.text = streams[currentStreamIndex].quality
        player?.setMediaItem(MediaItem.fromUri(url))
        player?.prepare()
        player?.playWhenReady = true
    }

    override fun onStop() {
        super.onStop()
        player?.release()
        player = null
    }
}
