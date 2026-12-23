package com.turbogamebooster.musicplayer

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.StateFlow

class MusicPlayerViewModel(application: Application) : AndroidViewModel(application) {

    val state: StateFlow<MusicUiState> = MusicBus.state

    fun onFilePicked(uri: Uri) {
        val app = getApplication<Application>()
        try {
            app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: Exception) {
            // permission persistante non disponible : la lecture reste possible pendant la session
        }
        val name = displayName(uri)
        ContextCompat.startForegroundService(
            app,
            Intent(app, MusicPlayerService::class.java)
                .setAction(MusicPlayerService.ACTION_PLAY)
                .setData(uri)
                .putExtra(MusicPlayerService.EXTRA_NAME, name)
        )
    }

    fun togglePlayPause() {
        val action = if (MusicBus.state.value.isPlaying) MusicPlayerService.ACTION_PAUSE else MusicPlayerService.ACTION_RESUME
        send(action)
    }

    fun stop() = send(MusicPlayerService.ACTION_STOP)

    fun setVolume(volume: Float) {
        val app = getApplication<Application>()
        app.startService(
            Intent(app, MusicPlayerService::class.java)
                .setAction(MusicPlayerService.ACTION_VOLUME)
                .putExtra(MusicPlayerService.EXTRA_VOLUME, volume)
        )
    }

    private fun send(action: String) {
        val app = getApplication<Application>()
        app.startService(Intent(app, MusicPlayerService::class.java).setAction(action))
    }

    private fun displayName(uri: Uri): String {
        val app = getApplication<Application>()
        return try {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: (uri.lastPathSegment ?: "Fichier audio")
        } catch (e: Exception) {
            uri.lastPathSegment ?: "Fichier audio"
        }
    }
}
