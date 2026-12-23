package com.turbogamebooster.musicplayer

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.turbogamebooster.core.ForegroundHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

data class MusicUiState(
    val fileName: String? = null,
    val isPlaying: Boolean = false,
    val volume: Float = 1f
)

/** État partagé entre le service (qui lit) et l'écran (qui l'affiche). */
object MusicBus {
    val state = MutableStateFlow(MusicUiState())
}

/** Lecture 100 % locale : fichier choisi par l'utilisateur, aucun compte, aucun cloud. */
class MusicPlayerService : Service() {

    private var player: ExoPlayer? = null

    override fun onCreate() {
        super.onCreate()
        val exo = ExoPlayer.Builder(this)
            .setHandleAudioBecomingNoisy(true)
            .build()
        exo.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                MusicBus.state.update { it.copy(isPlaying = isPlaying) }
            }
        })
        player = exo
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent.action) {
            ACTION_PLAY -> {
                val uri = intent.data
                if (uri == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                ForegroundHelper.startForeground(this, NOTIF_ID, "Lecture de musique", ForegroundHelper.mediaPlaybackType)
                val name = intent.getStringExtra(EXTRA_NAME)
                player?.setMediaItem(MediaItem.fromUri(uri))
                player?.prepare()
                player?.play()
                MusicBus.state.update { it.copy(fileName = name) }
            }
            ACTION_PAUSE, ACTION_RESUME, ACTION_VOLUME -> {
                if (player?.currentMediaItem == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                handleControl(intent)
            }
            ACTION_STOP -> {
                player?.stop()
                MusicBus.state.update { it.copy(isPlaying = false, fileName = null) }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun handleControl(intent: Intent) {
        when (intent.action) {
            ACTION_PAUSE -> player?.pause()
            ACTION_RESUME -> player?.play()
            ACTION_VOLUME -> {
                val volume = intent.getFloatExtra(EXTRA_VOLUME, 1f).coerceIn(0f, 1f)
                player?.volume = volume
                MusicBus.state.update { it.copy(volume = volume) }
            }
        }
    }

    override fun onDestroy() {
        player?.release()
        player = null
        MusicBus.state.update { it.copy(isPlaying = false) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_PLAY = "com.turbogamebooster.music.PLAY"
        const val ACTION_PAUSE = "com.turbogamebooster.music.PAUSE"
        const val ACTION_RESUME = "com.turbogamebooster.music.RESUME"
        const val ACTION_STOP = "com.turbogamebooster.music.STOP"
        const val ACTION_VOLUME = "com.turbogamebooster.music.VOLUME"
        const val EXTRA_NAME = "name"
        const val EXTRA_VOLUME = "volume"
        private const val NOTIF_ID = 1004
    }
}
