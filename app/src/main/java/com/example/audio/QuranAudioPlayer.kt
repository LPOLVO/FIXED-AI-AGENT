package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import androidx.compose.runtime.Immutable
import com.example.data.download.QuranDownloadManager
import com.example.data.model.Ayah
import com.example.data.model.SurahReadingMode
import com.example.data.repository.QuranRepository
import com.example.data.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Immutable
data class AudioState(
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val mode: SurahReadingMode = SurahReadingMode.CONTINUOUS,
    val currentAyahNumber: Int? = null,
    val currentSurahId: Int? = null,
    val isLocalOffline: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val progress: Float = 0f,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: Int = 0, // 0: Normal, 1: Repeat Ayah, 2: Repeat Surah
    val errorMessage: String? = null
)

class QuranAudioPlayer(
    private val context: Context,
    private val downloadManager: QuranDownloadManager,
    private val quranRepository: QuranRepository,
    private val prefs: UserPreferencesRepository
) {
    companion object {
        var currentInstance: QuranAudioPlayer? = null

        fun formatTimeMs(ms: Long): String {
            val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
            val hours = totalSeconds / 3600
            val minutes = (totalSeconds % 3600) / 60
            val seconds = totalSeconds % 60
            return if (hours > 0) {
                String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
            }
        }

        const val BASMALA_AYAH_NUMBER_IN_SURAH = 0
        const val BASMALA_TEXT = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"

        fun buildSegmentedPlaylist(
            surahId: Int,
            startAyahNumber: Int,
            fullSurahAyahs: List<Ayah>,
            quranRepository: QuranRepository,
            reciterId: String
        ): Pair<List<Ayah>, Int> {
            val shouldPrependBasmala =
                surahId != 1 &&
                    surahId != 9 &&
                    startAyahNumber == 1 &&
                    fullSurahAyahs.none { it.numberInSurah == BASMALA_AYAH_NUMBER_IN_SURAH }

            return if (shouldPrependBasmala) {
                val basmalaItem = Ayah(
                    number = 1,
                    numberInSurah = BASMALA_AYAH_NUMBER_IN_SURAH,
                    text = BASMALA_TEXT,
                    translation = "",
                    audioUrl = quranRepository.getReciterAudioUrl(reciterId, 1)
                )
                (listOf(basmalaItem) + fullSurahAyahs) to 0
            } else {
                val startIdx = fullSurahAyahs.indexOfFirst { it.numberInSurah == startAyahNumber }.coerceAtLeast(0)
                fullSurahAyahs to startIdx
            }
        }
    }

    init {
        currentInstance = this
    }

    private val playerScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var progressJob: Job? = null

    private var mediaPlayer: MediaPlayer? = null
    @Volatile
    private var playbackGeneration: Long = 0L
    @Volatile
    private var pendingPaused: Boolean = false

    private var playlist: List<Ayah> = emptyList()
    private var currentIndex: Int = 0
    private var currentSurahId: Int = 1
    private var currentReciterId: String = prefs.selectedReciterId
    private var activeMode: SurahReadingMode = SurahReadingMode.CONTINUOUS
    private var triedFallbackUrl: Boolean = false

    private val notificationManager = QuranNotificationManager(context)

    var onSurahCompleted: ((nextSurahId: Int, mode: SurahReadingMode) -> Unit)? = null
    var onNavigateSurah: ((targetSurahId: Int, mode: SurahReadingMode) -> Unit)? = null
    var onBeforeStartPlayback: (() -> Unit)? = null

    private val _audioState = MutableStateFlow(
        AudioState(
            playbackSpeed = prefs.playbackSpeed,
            repeatMode = prefs.repeatMode
        )
    )
    val audioState: StateFlow<AudioState> = _audioState.asStateFlow()

    /**
     * Play full Surah as one continuous uninterrupted MP3 (قراءة واستماع متواصل)
     */
    fun playFullSurah(
        surahId: Int,
        reciterId: String = prefs.selectedReciterId
    ) {
        onBeforeStartPlayback?.invoke()
        activeMode = SurahReadingMode.CONTINUOUS
        currentSurahId = surahId
        currentReciterId = reciterId
        triedFallbackUrl = false
        pendingPaused = false
        playlist = emptyList()
        currentIndex = 0

        if (prefs.autoDownloadOnListen && !downloadManager.isContinuousSurahDownloaded(surahId, reciterId)) {
            downloadManager.downloadContinuousSurah(surahId, reciterId)
        }

        startContinuousPlayer(useFallback = false)
    }

    private fun startContinuousPlayer(useFallback: Boolean) {
        val gen = ++playbackGeneration
        release()

        val localFile = downloadManager.getDownloadedFullSurahFile(currentSurahId, currentReciterId)
        val isOffline = localFile != null

        _audioState.value = _audioState.value.copy(
            isPlaying = false,
            isLoading = true,
            mode = SurahReadingMode.CONTINUOUS,
            currentAyahNumber = null,
            currentSurahId = currentSurahId,
            isLocalOffline = isOffline,
            currentPositionMs = 0L,
            durationMs = 0L,
            progress = 0f,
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

                if (localFile != null && localFile.exists()) {
                    setDataSource(localFile.absolutePath)
                } else {
                    val url = if (!useFallback) {
                        quranRepository.getContinuousSurahAudioUrl(currentReciterId, currentSurahId)
                    } else {
                        quranRepository.getContinuousSurahFallbackUrl(currentReciterId, currentSurahId)
                    }
                    setDataSource(url)
                }

                setOnPreparedListener { mp ->
                    if (gen != playbackGeneration) {
                        try {
                            mp.reset()
                            mp.release()
                        } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    applyPlaybackSpeed()
                    val dur = mp.duration.toLong().coerceAtLeast(0L)
                    if (pendingPaused) {
                        _audioState.value = _audioState.value.copy(
                            isPlaying = false,
                            isLoading = false,
                            mode = SurahReadingMode.CONTINUOUS,
                            currentSurahId = currentSurahId,
                            durationMs = dur,
                            currentPositionMs = 0L,
                            progress = 0f
                        )
                        updateNotification(isPlaying = false)
                    } else {
                        mp.start()
                        _audioState.value = _audioState.value.copy(
                            isPlaying = true,
                            isLoading = false,
                            mode = SurahReadingMode.CONTINUOUS,
                            currentSurahId = currentSurahId,
                            durationMs = dur,
                            currentPositionMs = 0L,
                            progress = 0f
                        )
                        startProgressTracker()
                        updateNotification(isPlaying = true)
                    }
                }

                setOnCompletionListener {
                    if (gen != playbackGeneration) return@setOnCompletionListener
                    handleTrackCompletion()
                }

                setOnErrorListener { _, _, _ ->
                    if (gen != playbackGeneration) return@setOnErrorListener true
                    if (!isOffline && !triedFallbackUrl) {
                        triedFallbackUrl = true
                        startContinuousPlayer(useFallback = true)
                    } else {
                        val errorMsg = if (!isOffline) {
                            "تعذر تشغيل التلاوة المتواصلة (يرجى التحقق من اتصال الإنترنت أو تحميل السورة)"
                        } else {
                            "خطأ في تشغيل الملف الصوتي"
                        }
                        _audioState.value = _audioState.value.copy(
                            isPlaying = false,
                            isLoading = false,
                            errorMessage = errorMsg
                        )
                        notificationManager.dismissNotification()
                    }
                    true
                }

                prepareAsync()
            }
        } catch (e: Exception) {
            if (gen == playbackGeneration) {
                _audioState.value = _audioState.value.copy(
                    isPlaying = false,
                    isLoading = false,
                    errorMessage = e.message ?: "خطأ في تشغيل الصوت"
                )
                notificationManager.dismissNotification()
            }
        }
    }

    /**
     * Play verse-by-verse (قراءة واستماع متقطع - آية بآية)
     */
    fun playAyah(
        ayah: Ayah,
        surahId: Int,
        fullSurahAyahs: List<Ayah> = listOf(ayah),
        reciterId: String = prefs.selectedReciterId
    ) {
        onBeforeStartPlayback?.invoke()
        activeMode = SurahReadingMode.VERSE_BY_VERSE
        currentSurahId = surahId
        currentReciterId = reciterId
        pendingPaused = false

        val (resolvedPlaylist, startIdx) = buildSegmentedPlaylist(
            surahId = surahId,
            startAyahNumber = ayah.numberInSurah,
            fullSurahAyahs = fullSurahAyahs,
            quranRepository = quranRepository,
            reciterId = reciterId
        )
        playlist = resolvedPlaylist
        currentIndex = startIdx

        if (prefs.autoDownloadOnListen && !downloadManager.isSurahDownloadedFast(surahId, reciterId)) {
            downloadManager.downloadSurah(surahId, reciterId)
        }

        playCurrentAyah()
    }

    private fun playCurrentAyah() {
        if (playlist.isEmpty() || currentIndex !in playlist.indices) return

        val gen = ++playbackGeneration
        val ayah = playlist[currentIndex]
        release()

        val localFile = if (ayah.numberInSurah == BASMALA_AYAH_NUMBER_IN_SURAH) {
            downloadManager.getDownloadedAyahFile(1, 1, currentReciterId)
        } else {
            downloadManager.getDownloadedAyahFile(
                currentSurahId,
                ayah.numberInSurah,
                currentReciterId
            )
        }
        val isOffline = localFile != null

        _audioState.value = _audioState.value.copy(
            isPlaying = false,
            isLoading = true,
            mode = SurahReadingMode.VERSE_BY_VERSE,
            currentAyahNumber = ayah.numberInSurah,
            currentSurahId = currentSurahId,
            isLocalOffline = isOffline,
            currentPositionMs = 0L,
            durationMs = 0L,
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

                if (localFile != null && localFile.exists()) {
                    setDataSource(localFile.absolutePath)
                } else {
                    val url = quranRepository.getReciterAudioUrl(currentReciterId, ayah.number)
                    setDataSource(url)
                }

                setOnPreparedListener { mp ->
                    if (gen != playbackGeneration) {
                        try {
                            mp.reset()
                            mp.release()
                        } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }
                    applyPlaybackSpeed()
                    if (pendingPaused) {
                        _audioState.value = _audioState.value.copy(
                            isPlaying = false,
                            isLoading = false,
                            mode = SurahReadingMode.VERSE_BY_VERSE,
                            currentAyahNumber = ayah.numberInSurah
                        )
                        updateNotification(isPlaying = false)
                    } else {
                        mp.start()
                        _audioState.value = _audioState.value.copy(
                            isPlaying = true,
                            isLoading = false,
                            mode = SurahReadingMode.VERSE_BY_VERSE,
                            currentAyahNumber = ayah.numberInSurah
                        )
                        updateNotification(isPlaying = true)
                    }
                }

                setOnCompletionListener {
                    if (gen != playbackGeneration) return@setOnCompletionListener
                    handleTrackCompletion()
                }

                setOnErrorListener { _, _, _ ->
                    if (gen != playbackGeneration) return@setOnErrorListener true
                    val errorMsg = if (!isOffline) {
                        "تعذر تشغيل التلاوة (يرجى التحقق من اتصال الإنترنت أو تحميل السورة)"
                    } else {
                        "خطأ في تشغيل الملف الصوتي"
                    }
                    _audioState.value = _audioState.value.copy(
                        isPlaying = false,
                        isLoading = false,
                        errorMessage = errorMsg
                    )
                    notificationManager.dismissNotification()
                    true
                }

                prepareAsync()
            }
        } catch (e: Exception) {
            if (gen == playbackGeneration) {
                _audioState.value = _audioState.value.copy(
                    isPlaying = false,
                    isLoading = false,
                    errorMessage = e.message ?: "خطأ في تشغيل الصوت"
                )
                notificationManager.dismissNotification()
            }
        }
    }

    private fun startProgressTracker() {
        progressJob?.cancel()
        progressJob = playerScope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && activeMode == SurahReadingMode.CONTINUOUS) {
                    try {
                        if (mp.isPlaying) {
                            val pos = mp.currentPosition.toLong().coerceAtLeast(0L)
                            val dur = mp.duration.toLong().coerceAtLeast(1L)
                            _audioState.value = _audioState.value.copy(
                                currentPositionMs = pos,
                                durationMs = dur,
                                progress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                            )
                        }
                    } catch (_: Exception) {}
                }
                delay(400L)
            }
        }
    }

    private fun updateNotification(isPlaying: Boolean) {
        val surahMeta = quranRepository.getSurahMeta(currentSurahId) ?: return
        val reciter = quranRepository.reciters.find { it.id == currentReciterId }
        val ayahNum = if (activeMode == SurahReadingMode.CONTINUOUS) {
            1
        } else {
            (playlist.getOrNull(currentIndex)?.numberInSurah ?: 1).coerceAtLeast(1)
        }

        notificationManager.showPlaybackNotification(
            surahName = surahMeta.name,
            reciterName = reciter?.name ?: "القارئ",
            ayahNumber = ayahNum,
            totalAyahs = surahMeta.verses,
            isPlaying = isPlaying,
            isContinuous = activeMode == SurahReadingMode.CONTINUOUS
        )
    }

    private fun handleTrackCompletion() {
        if (activeMode == SurahReadingMode.CONTINUOUS) {
            if (_audioState.value.repeatMode == 2) {
                // Repeat entire Surah
                mediaPlayer?.let {
                    it.seekTo(0)
                    it.start()
                    _audioState.value = _audioState.value.copy(isPlaying = true, currentPositionMs = 0L, progress = 0f)
                }
            } else if (prefs.autoPlayNextSurah && currentSurahId < 114) {
                val nextSurahId = currentSurahId + 1
                currentSurahId = nextSurahId
                onSurahCompleted?.invoke(nextSurahId, SurahReadingMode.CONTINUOUS)
            } else {
                progressJob?.cancel()
                _audioState.value = _audioState.value.copy(
                    isPlaying = false,
                    progress = 1f
                )
                notificationManager.dismissNotification()
            }
            return
        }

        val currentItem = playlist.getOrNull(currentIndex)
        if (currentItem?.numberInSurah == BASMALA_AYAH_NUMBER_IN_SURAH && currentIndex + 1 < playlist.size) {
            currentIndex++
            playCurrentAyah()
            return
        }

        when (_audioState.value.repeatMode) {
            1 -> {
                playCurrentAyah()
            }
            2 -> {
                if (currentIndex + 1 < playlist.size) {
                    currentIndex++
                } else {
                    currentIndex = 0
                }
                playCurrentAyah()
            }
            else -> {
                if (currentIndex + 1 < playlist.size) {
                    currentIndex++
                    playCurrentAyah()
                } else {
                    if (prefs.autoPlayNextSurah && currentSurahId < 114) {
                        val nextSurahId = currentSurahId + 1
                        currentSurahId = nextSurahId
                        onSurahCompleted?.invoke(nextSurahId, SurahReadingMode.VERSE_BY_VERSE)
                    } else {
                        _audioState.value = _audioState.value.copy(
                            isPlaying = false,
                            progress = 1f
                        )
                        notificationManager.dismissNotification()
                    }
                }
            }
        }
    }

    private fun safeIsMediaPlaying(): Boolean {
        return try {
            mediaPlayer?.isPlaying == true
        } catch (_: Exception) {
            false
        }
    }

    fun pause() {
        pendingPaused = true
        progressJob?.cancel()
        mediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) mp.pause()
            } catch (_: Exception) {}
        }
        _audioState.value = _audioState.value.copy(isPlaying = false, isLoading = false)
        if (_audioState.value.currentSurahId != null) {
            updateNotification(isPlaying = false)
        }
    }

    fun togglePlayPause() {
        val state = _audioState.value
        if (state.isPlaying || state.isLoading || safeIsMediaPlaying()) {
            pause()
            return
        }
        val mp = mediaPlayer
        if (mp != null) {
            pendingPaused = false
            try {
                mp.start()
                _audioState.value = _audioState.value.copy(isPlaying = true, isLoading = false, errorMessage = null)
                if (activeMode == SurahReadingMode.CONTINUOUS) startProgressTracker()
                updateNotification(isPlaying = true)
            } catch (_: Exception) {
                if (state.currentSurahId != null) {
                    if (activeMode == SurahReadingMode.CONTINUOUS) {
                        playFullSurah(state.currentSurahId, currentReciterId)
                    } else if (playlist.isNotEmpty()) {
                        playCurrentAyah()
                    }
                }
            }
        } else if (state.currentSurahId != null) {
            if (activeMode == SurahReadingMode.CONTINUOUS) {
                playFullSurah(state.currentSurahId, currentReciterId)
            } else if (playlist.isNotEmpty()) {
                playCurrentAyah()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        mediaPlayer?.let { mp ->
            try {
                val dur = mp.duration.toLong().coerceAtLeast(0L)
                val target = positionMs.coerceIn(0L, dur)
                mp.seekTo(target.toInt())
                _audioState.value = _audioState.value.copy(
                    currentPositionMs = target,
                    progress = if (dur > 0) (target.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
                )
            } catch (_: Exception) {}
        }
    }

    fun seekForward(deltaMs: Long = 10_000L) {
        mediaPlayer?.let { mp ->
            try {
                seekTo(mp.currentPosition.toLong() + deltaMs)
            } catch (_: Exception) {}
        }
    }

    fun seekBackward(deltaMs: Long = 10_000L) {
        mediaPlayer?.let { mp ->
            try {
                seekTo(mp.currentPosition.toLong() - deltaMs)
            } catch (_: Exception) {}
        }
    }

    fun nextAyah() {
        if (activeMode == SurahReadingMode.CONTINUOUS) {
            if (currentSurahId < 114) {
                val nextId = currentSurahId + 1
                onNavigateSurah?.invoke(nextId, SurahReadingMode.CONTINUOUS)
            }
            return
        }
        if (currentIndex + 1 < playlist.size) {
            currentIndex++
            playCurrentAyah()
        } else if (prefs.autoPlayNextSurah && currentSurahId < 114) {
            val nextSurahId = currentSurahId + 1
            currentSurahId = nextSurahId
            onSurahCompleted?.invoke(nextSurahId, SurahReadingMode.VERSE_BY_VERSE)
        }
    }

    fun previousAyah() {
        if (activeMode == SurahReadingMode.CONTINUOUS) {
            if (currentSurahId > 1) {
                val prevId = currentSurahId - 1
                onNavigateSurah?.invoke(prevId, SurahReadingMode.CONTINUOUS)
            }
            return
        }
        if (currentIndex - 1 >= 0) {
            currentIndex--
            playCurrentAyah()
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        prefs.playbackSpeed = speed
        _audioState.value = _audioState.value.copy(playbackSpeed = speed)
        applyPlaybackSpeed()
    }

    private fun applyPlaybackSpeed() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            mediaPlayer?.let { mp ->
                try {
                    val params = mp.playbackParams ?: PlaybackParams()
                    params.speed = _audioState.value.playbackSpeed
                    mp.playbackParams = params
                } catch (_: Exception) {}
            }
        }
    }

    fun setRepeatMode(mode: Int) {
        prefs.repeatMode = mode
        _audioState.value = _audioState.value.copy(repeatMode = mode)
    }

    fun cycleRepeatMode() {
        val nextMode = if (activeMode == SurahReadingMode.CONTINUOUS) {
            if (_audioState.value.repeatMode == 2) 0 else 2
        } else {
            (_audioState.value.repeatMode + 1) % 3
        }
        setRepeatMode(nextMode)
    }

    fun stop() {
        playbackGeneration++
        pendingPaused = false
        release()
        notificationManager.dismissNotification()
        _audioState.value = AudioState(
            mode = activeMode,
            playbackSpeed = prefs.playbackSpeed,
            repeatMode = prefs.repeatMode
        )
    }

    fun release() {
        progressJob?.cancel()
        progressJob = null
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
}
