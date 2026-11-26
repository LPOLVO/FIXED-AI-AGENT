package com.example.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class QuranAudioActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val player = QuranAudioPlayer.currentInstance ?: return
        when (intent.action) {
            ACTION_PLAY_PAUSE -> player.togglePlayPause()
            ACTION_NEXT -> player.nextAyah()
            ACTION_PREVIOUS -> player.previousAyah()
            ACTION_STOP -> player.stop()
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.action.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.action.NEXT_AYAH"
        const val ACTION_PREVIOUS = "com.example.action.PREV_AYAH"
        const val ACTION_STOP = "com.example.action.STOP"
    }
}
