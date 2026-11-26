package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class ClipAudioItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val audioUrl: String
)

enum class ClipAudioScope {
    NONE,
    ADHKAR,
    HADITH_NAWAWI,
    NAMES
}

@Immutable
data class ClipAudioState(
    val scope: ClipAudioScope = ClipAudioScope.NONE,
    val currentItemId: String? = null,
    val currentTitle: String = "",
    val currentSubtitle: String = "",
    val currentIndex: Int = 0,
    val totalCount: Int = 0,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val isQueueMode: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Lightweight MediaPlayer controller for authentic human-recorded short clips:
 * - Adhkar Muslim (Sheikh Hamad Al-Duraihem)
 * - 40 Hadith Nawawi (Sheikh Ahmad Al-Nafees)
 * - 99 Names of Allah
 */
class IslamicClipPlayer {

    var onBeforePlay: (() -> Unit)? = null

    private var mediaPlayer: MediaPlayer? = null
    @Volatile
    private var generation: Long = 0L

    private var queue: List<ClipAudioItem> = emptyList()
    private var activeScope: ClipAudioScope = ClipAudioScope.NONE
    private var currentIndex: Int = 0
    private var queueMode: Boolean = false

    private val _state = MutableStateFlow(ClipAudioState())
    val state: StateFlow<ClipAudioState> = _state.asStateFlow()

    fun playSingle(scope: ClipAudioScope, item: ClipAudioItem) {
        if (_state.value.scope == scope && _state.value.currentItemId == item.id &&
            (_state.value.isPlaying || _state.value.isLoading)
        ) {
            togglePlayPause()
            return
        }
        onBeforePlay?.invoke()
        activeScope = scope
        queue = listOf(item)
        currentIndex = 0
        queueMode = false
        startCurrentClip()
    }

    fun playQueue(scope: ClipAudioScope, items: List<ClipAudioItem>, startIndex: Int = 0) {
        if (items.isEmpty()) return
        onBeforePlay?.invoke()
        activeScope = scope
        queue = items
        currentIndex = startIndex.coerceIn(0, items.lastIndex)
        queueMode = true
        startCurrentClip()
    }

    fun togglePlayPause() {
        val current = _state.value
        val mp = mediaPlayer
        if (current.isLoading) {
            stop()
            return
        }
        if (current.isPlaying && mp != null) {
            try {
                if (mp.isPlaying) mp.pause()
            } catch (_: Exception) {}
            _state.value = current.copy(isPlaying = false)
            return
        }
        if (!current.isPlaying && mp != null && current.currentItemId != null) {
            try {
                onBeforePlay?.invoke()
                mp.start()
                _state.value = current.copy(isPlaying = true, errorMessage = null)
                return
            } catch (_: Exception) {
                startCurrentClip()
            }
        }
    }

    fun playNext() {
        if (currentIndex + 1 < queue.size) {
            currentIndex++
            startCurrentClip()
        }
    }

    fun playPrevious() {
        if (currentIndex - 1 >= 0) {
            currentIndex--
            startCurrentClip()
        }
    }

    fun stop() {
        generation++
        releaseMediaPlayer()
        queue = emptyList()
        activeScope = ClipAudioScope.NONE
        currentIndex = 0
        queueMode = false
        _state.value = ClipAudioState()
    }

    private fun startCurrentClip() {
        val item = queue.getOrNull(currentIndex) ?: return
        val gen = ++generation
        releaseMediaPlayer()

        _state.value = ClipAudioState(
            scope = activeScope,
            currentItemId = item.id,
            currentTitle = item.title,
            currentSubtitle = item.subtitle,
            currentIndex = currentIndex,
            totalCount = queue.size,
            isPlaying = false,
            isLoading = true,
            isQueueMode = queueMode,
            errorMessage = null
        )

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(item.audioUrl)
                setOnPreparedListener { mp ->
                    if (gen != generation) {
                        try {
                            mp.reset()
                            mp.release()
                        } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    mp.start()
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        isLoading = false,
                        errorMessage = null
                    )
                }
                setOnCompletionListener {
                    if (gen != generation) return@setOnCompletionListener
                    if (queueMode && currentIndex + 1 < queue.size) {
                        currentIndex++
                        startCurrentClip()
                    } else {
                        _state.value = _state.value.copy(
                            isPlaying = false,
                            isLoading = false
                        )
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (gen != generation) return@setOnErrorListener true
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        isLoading = false,
                        errorMessage = "تعذر تشغيل المقطع الصوتي (تأكد من الاتصال بالإنترنت)"
                    )
                    true
                }
                prepareAsync()
            }
        } catch (_: Exception) {
            if (gen == generation) {
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isLoading = false,
                    errorMessage = "تعذر تحميل المقطع الصوتي"
                )
            }
        }
    }

    private fun releaseMediaPlayer() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {}
            try {
                mp.reset()
            } catch (_: Exception) {}
            try {
                mp.release()
            } catch (_: Exception) {}
        }
    }

    fun release() {
        stop()
    }
}
