package com.example.data.download

import android.content.Context
import android.os.StatFs
import com.example.data.model.DownloadedSurahSummary
import com.example.data.model.DownloadStatus
import com.example.data.model.MultiReciterSurahDownloadState
import com.example.data.model.Reciter
import com.example.data.model.StorageUsageInfo
import com.example.data.model.SurahDownloadState
import com.example.data.repository.QuranRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class QuranDownloadManager(
    private val context: Context,
    private val quranRepository: QuranRepository
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val audioBaseDir = File(context.filesDir, "quran_audio").apply { mkdirs() }
    private val downloadScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Active download jobs per surahId
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val multiReciterJobs = ConcurrentHashMap<Int, Job>()

    // State flow for each surah: key = "reciter_surahId"
    private val _downloadStates = MutableStateFlow<Map<String, SurahDownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<String, SurahDownloadState>> = _downloadStates.asStateFlow()

    // Precomputed in-memory downloaded reciter counts & lists per surahId (zero disk I/O during Compose scrolling)
    private val _downloadedReciterCounts = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val downloadedReciterCounts: StateFlow<Map<Int, Int>> = _downloadedReciterCounts.asStateFlow()

    private val _downloadedRecitersPerSurah = MutableStateFlow<Map<Int, List<Reciter>>>(emptyMap())
    val downloadedRecitersPerSurah: StateFlow<Map<Int, List<Reciter>>> = _downloadedRecitersPerSurah.asStateFlow()

    // Multi-reciter batch state per surahId
    private val _multiReciterStates = MutableStateFlow<Map<Int, MultiReciterSurahDownloadState>>(emptyMap())
    val multiReciterStates: StateFlow<Map<Int, MultiReciterSurahDownloadState>> = _multiReciterStates.asStateFlow()

    // Batch download state (All 114 Surahs)
    private val _batchDownloadActive = MutableStateFlow(false)
    val batchDownloadActive: StateFlow<Boolean> = _batchDownloadActive.asStateFlow()

    private val _batchProgress = MutableStateFlow(0f)
    val batchProgress: StateFlow<Float> = _batchProgress.asStateFlow()

    private val _batchCompletedCount = MutableStateFlow(0)
    val batchCompletedCount: StateFlow<Int> = _batchCompletedCount.asStateFlow()

    init {
        downloadScope.launch {
            refreshAllRecitersSnapshot()
        }
    }

    fun stateKey(reciterId: String, surahId: Int) = "${reciterId}_$surahId"

    fun refreshStatesAsync(reciterId: String = "ar.alafasy") {
        downloadScope.launch {
            refreshStates(reciterId)
            recomputeReciterCountsSnapshot()
        }
    }

    fun refreshAllRecitersSnapshot() {
        val statesMap = _downloadStates.value.toMutableMap()
        val recitersMap = mutableMapOf<Int, MutableList<Reciter>>()
        val countsMap = mutableMapOf<Int, Int>()

        for (surah in quranRepository.allSurahs) {
            val completedForSurah = mutableListOf<Reciter>()
            for (reciter in quranRepository.reciters) {
                val key = stateKey(reciter.id, surah.id)
                val isComplete = isSurahDownloaded(surah.id, reciter.id)
                if (isComplete) {
                    completedForSurah.add(reciter)
                    val size = getSurahDownloadSize(surah.id, reciter.id)
                    statesMap[key] = SurahDownloadState(
                        surahId = surah.id,
                        reciterId = reciter.id,
                        status = DownloadStatus.COMPLETED,
                        progress = 1.0f,
                        downloadedAyahs = surah.verses,
                        totalAyahs = surah.verses,
                        totalBytes = size
                    )
                } else if (statesMap[key]?.status != DownloadStatus.DOWNLOADING) {
                    statesMap[key] = SurahDownloadState(
                        surahId = surah.id,
                        reciterId = reciter.id,
                        status = DownloadStatus.IDLE,
                        progress = 0f,
                        totalAyahs = surah.verses
                    )
                }
            }
            if (completedForSurah.isNotEmpty()) {
                recitersMap[surah.id] = completedForSurah
                countsMap[surah.id] = completedForSurah.size
            }
        }
        _downloadStates.value = statesMap
        _downloadedRecitersPerSurah.value = recitersMap
        _downloadedReciterCounts.value = countsMap
    }

    private fun recomputeReciterCountsSnapshot() {
        val recitersMap = mutableMapOf<Int, List<Reciter>>()
        val countsMap = mutableMapOf<Int, Int>()
        for (surah in quranRepository.allSurahs) {
            val reciters = getDownloadedRecitersForSurah(surah.id)
            if (reciters.isNotEmpty()) {
                recitersMap[surah.id] = reciters
                countsMap[surah.id] = reciters.size
            }
        }
        _downloadedRecitersPerSurah.value = recitersMap
        _downloadedReciterCounts.value = countsMap
    }

    fun isSurahDownloadedFast(surahId: Int, reciterId: String): Boolean {
        return _downloadStates.value[stateKey(reciterId, surahId)]?.status == DownloadStatus.COMPLETED
    }

    fun refreshStates(reciterId: String = "ar.alafasy") {
        val newMap = _downloadStates.value.toMutableMap()
        for (surah in quranRepository.allSurahs) {
            val key = stateKey(reciterId, surah.id)
            val isComplete = isSurahDownloaded(surah.id, reciterId)
            if (isComplete) {
                val size = getSurahDownloadSize(surah.id, reciterId)
                newMap[key] = SurahDownloadState(
                    surahId = surah.id,
                    reciterId = reciterId,
                    status = DownloadStatus.COMPLETED,
                    progress = 1.0f,
                    downloadedAyahs = surah.verses,
                    totalAyahs = surah.verses,
                    totalBytes = size
                )
            } else if (newMap[key]?.status != DownloadStatus.DOWNLOADING) {
                newMap[key] = SurahDownloadState(
                    surahId = surah.id,
                    reciterId = reciterId,
                    status = DownloadStatus.IDLE,
                    progress = 0f,
                    totalAyahs = surah.verses
                )
            }
        }
        _downloadStates.value = newMap
    }

    fun isSurahDownloaded(surahId: Int, reciterId: String): Boolean {
        val meta = quranRepository.getSurahMeta(surahId) ?: return false
        val surahDir = File(audioBaseDir, "$reciterId/surah_$surahId")
        if (!surahDir.exists() || !surahDir.isDirectory) return false

        for (i in 1..meta.verses) {
            val f = File(surahDir, "ayah_$i.mp3")
            if (!f.exists() || f.length() < 1024) {
                return false
            }
        }
        return true
    }

    fun getDownloadedAyahFile(surahId: Int, inSurahAyah: Int, reciterId: String): File? {
        val surahDir = File(audioBaseDir, "$reciterId/surah_$surahId")
        val file = File(surahDir, "ayah_$inSurahAyah.mp3")
        return if (file.exists() && file.length() > 1024) file else null
    }

    fun getDownloadedFullSurahFile(surahId: Int, reciterId: String): File? {
        val surahDir = File(audioBaseDir, "$reciterId/surah_$surahId")
        val file = File(surahDir, "surah_full.mp3")
        return if (file.exists() && file.length() > 4096) file else null
    }

    fun isContinuousSurahDownloaded(surahId: Int, reciterId: String): Boolean {
        return getDownloadedFullSurahFile(surahId, reciterId) != null
    }

    fun getSurahDownloadSize(surahId: Int, reciterId: String): Long {
        val surahDir = File(audioBaseDir, "$reciterId/surah_$surahId")
        if (!surahDir.exists()) return 0L
        var total = 0L
        surahDir.listFiles()?.forEach {
            total += it.length()
        }
        return total
    }

    fun getDownloadedRecitersForSurah(surahId: Int): List<Reciter> {
        return quranRepository.reciters.filter { reciter ->
            isSurahDownloaded(surahId, reciter.id)
        }
    }

    fun getAllDownloadedSurahsSummary(): List<DownloadedSurahSummary> {
        val result = mutableListOf<DownloadedSurahSummary>()
        for (surah in quranRepository.allSurahs) {
            val reciters = getDownloadedRecitersForSurah(surah.id)
            if (reciters.isNotEmpty()) {
                var totalSize = 0L
                for (r in reciters) {
                    totalSize += getSurahDownloadSize(surah.id, r.id)
                }
                result.add(
                    DownloadedSurahSummary(
                        surah = surah,
                        downloadedReciters = reciters,
                        totalSizeBytes = totalSize
                    )
                )
            }
        }
        return result
    }

    fun getStorageUsage(): StorageUsageInfo {
        var usedBytes = 0L
        fun countSize(dir: File) {
            dir.listFiles()?.forEach { f ->
                if (f.isDirectory) countSize(f) else usedBytes += f.length()
            }
        }
        countSize(audioBaseDir)

        val stat = StatFs(context.filesDir.absolutePath)
        val availableBytes = stat.availableBlocksLong * stat.blockSizeLong

        return StorageUsageInfo(usedBytes = usedBytes, availableBytes = availableBytes)
    }

    fun downloadSurah(surahId: Int, reciterId: String) {
        val meta = quranRepository.getSurahMeta(surahId) ?: return
        val key = stateKey(reciterId, surahId)

        activeJobs[key]?.cancel()

        val storage = getStorageUsage()
        if (storage.availableBytes < 15 * 1024 * 1024) {
            updateState(
                key,
                SurahDownloadState(
                    surahId = surahId,
                    reciterId = reciterId,
                    status = DownloadStatus.FAILED,
                    errorMessage = "المساحة المتبقية على الجهاز غير كافية للتحميل"
                )
            )
            return
        }

        val job = downloadScope.launch {
            updateState(
                key,
                SurahDownloadState(
                    surahId = surahId,
                    reciterId = reciterId,
                    status = DownloadStatus.DOWNLOADING,
                    progress = 0f,
                    downloadedAyahs = 0,
                    totalAyahs = meta.verses
                )
            )

            val surahDir = File(audioBaseDir, "$reciterId/surah_$surahId").apply { mkdirs() }
            val globalStart = calculateGlobalStartAyah(surahId)
            var downloadedCount = 0
            var failed = false
            var failureReason: String? = null

            for (inSurah in 1..meta.verses) {
                if (!isActive) break

                val globalAyah = globalStart + inSurah - 1
                val targetFile = File(surahDir, "ayah_$inSurah.mp3")

                if (targetFile.exists() && targetFile.length() > 1024) {
                    downloadedCount++
                    val prog = downloadedCount.toFloat() / meta.verses.toFloat()
                    updateState(
                        key,
                        SurahDownloadState(
                            surahId = surahId,
                            reciterId = reciterId,
                            status = DownloadStatus.DOWNLOADING,
                            progress = prog,
                            downloadedAyahs = downloadedCount,
                            totalAyahs = meta.verses
                        )
                    )
                    continue
                }

                val primaryUrl = quranRepository.getReciterAudioUrl(reciterId, globalAyah)
                var success = downloadSingleFile(primaryUrl, targetFile)
                if (!success) {
                    val fallbackUrl = quranRepository.getReciterFallbackAudioUrl(reciterId, globalAyah)
                    success = downloadSingleFile(fallbackUrl, targetFile)
                }

                if (success) {
                    downloadedCount++
                    val prog = downloadedCount.toFloat() / meta.verses.toFloat()
                    updateState(
                        key,
                        SurahDownloadState(
                            surahId = surahId,
                            reciterId = reciterId,
                            status = DownloadStatus.DOWNLOADING,
                            progress = prog,
                            downloadedAyahs = downloadedCount,
                            totalAyahs = meta.verses
                        )
                    )
                } else {
                    failed = true
                    failureReason = "تعذر تحميل بعض الآيات الصوتية، يرجى إعادة المحاولة"
                    break
                }
            }

            // Also download the continuous full-Surah MP3 file for seamless offline playback
            if (isActive && !failed) {
                val fullFile = File(surahDir, "surah_full.mp3")
                if (!fullFile.exists() || fullFile.length() <= 4096) {
                    val continuousPrimary = quranRepository.getContinuousSurahAudioUrl(reciterId, surahId)
                    var fullOk = downloadSingleFile(continuousPrimary, fullFile)
                    if (!fullOk) {
                        val continuousFallback = quranRepository.getContinuousSurahFallbackUrl(reciterId, surahId)
                        downloadSingleFile(continuousFallback, fullFile)
                    }
                }
            }

            if (!isActive) {
                updateState(
                    key,
                    SurahDownloadState(
                        surahId = surahId,
                        reciterId = reciterId,
                        status = DownloadStatus.IDLE
                    )
                )
            } else if (failed) {
                updateState(
                    key,
                    SurahDownloadState(
                        surahId = surahId,
                        reciterId = reciterId,
                        status = DownloadStatus.FAILED,
                        errorMessage = failureReason
                    )
                )
            } else {
                val totalSize = getSurahDownloadSize(surahId, reciterId)
                updateState(
                    key,
                    SurahDownloadState(
                        surahId = surahId,
                        reciterId = reciterId,
                        status = DownloadStatus.COMPLETED,
                        progress = 1.0f,
                        downloadedAyahs = meta.verses,
                        totalAyahs = meta.verses,
                        totalBytes = totalSize
                    )
                )
                recomputeReciterCountsSnapshot()
            }
            activeJobs.remove(key)
        }
        activeJobs[key] = job
    }

    fun downloadContinuousSurah(surahId: Int, reciterId: String) {
        val storage = getStorageUsage()
        if (storage.availableBytes < 15 * 1024 * 1024) return
        val fullKey = "${stateKey(reciterId, surahId)}_full"
        if (activeJobs[fullKey]?.isActive == true) return

        val job = downloadScope.launch {
            val surahDir = File(audioBaseDir, "$reciterId/surah_$surahId").apply { mkdirs() }
            val fullFile = File(surahDir, "surah_full.mp3")
            if (!fullFile.exists() || fullFile.length() <= 4096) {
                val primary = quranRepository.getContinuousSurahAudioUrl(reciterId, surahId)
                val ok = downloadSingleFile(primary, fullFile)
                if (!ok) {
                    val fallback = quranRepository.getContinuousSurahFallbackUrl(reciterId, surahId)
                    downloadSingleFile(fallback, fullFile)
                }
            }
            activeJobs.remove(fullKey)
        }
        activeJobs[fullKey] = job
    }

    /**
     * Download Surah with ALL 8 Available Reciters
     */
    fun downloadSurahAllReciters(surahId: Int) {
        val meta = quranRepository.getSurahMeta(surahId) ?: return
        val reciters = quranRepository.reciters

        multiReciterJobs[surahId]?.cancel()

        val job = downloadScope.launch {
            val total = reciters.size
            var completedCount = 0

            _multiReciterStates.value = _multiReciterStates.value + (surahId to MultiReciterSurahDownloadState(
                surahId = surahId,
                isDownloading = true,
                currentReciterName = reciters.first().name,
                completedRecitersCount = 0,
                totalRecitersCount = total,
                overallProgress = 0f
            ))

            for ((index, reciter) in reciters.withIndex()) {
                if (!isActive) break

                _multiReciterStates.value = _multiReciterStates.value + (surahId to MultiReciterSurahDownloadState(
                    surahId = surahId,
                    isDownloading = true,
                    currentReciterName = reciter.name,
                    completedRecitersCount = completedCount,
                    totalRecitersCount = total,
                    overallProgress = index.toFloat() / total.toFloat()
                ))

                if (isSurahDownloaded(surahId, reciter.id)) {
                    completedCount++
                    continue
                }

                downloadSurah(surahId, reciter.id)
                val currentJob = activeJobs[stateKey(reciter.id, surahId)]
                currentJob?.join()

                if (isSurahDownloaded(surahId, reciter.id)) {
                    completedCount++
                }
            }

            _multiReciterStates.value = _multiReciterStates.value + (surahId to MultiReciterSurahDownloadState(
                surahId = surahId,
                isDownloading = false,
                currentReciterName = "",
                completedRecitersCount = completedCount,
                totalRecitersCount = total,
                overallProgress = 1f
            ))
            multiReciterJobs.remove(surahId)
        }
        multiReciterJobs[surahId] = job
    }

    fun cancelSurahAllRecitersDownload(surahId: Int) {
        multiReciterJobs[surahId]?.cancel()
        multiReciterJobs.remove(surahId)
        for (reciter in quranRepository.reciters) {
            cancelDownload(surahId, reciter.id)
        }
        _multiReciterStates.value = _multiReciterStates.value - surahId
    }

    private fun downloadSingleFile(url: String, destFile: File): Boolean {
        return try {
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                response.close()
                return false
            }

            val body = response.body ?: return false
            val tempFile = File(destFile.parentFile, "${destFile.name}.tmp")
            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (tempFile.length() > 500) {
                tempFile.renameTo(destFile)
                true
            } else {
                tempFile.delete()
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun cancelDownload(surahId: Int, reciterId: String) {
        val key = stateKey(reciterId, surahId)
        activeJobs[key]?.cancel()
        activeJobs.remove(key)
        val meta = quranRepository.getSurahMeta(surahId)
        updateState(
            key,
            SurahDownloadState(
                surahId = surahId,
                reciterId = reciterId,
                status = DownloadStatus.IDLE,
                totalAyahs = meta?.verses ?: 0
            )
        )
    }

    fun deleteSurahDownload(surahId: Int, reciterId: String) {
        cancelDownload(surahId, reciterId)
        val key = stateKey(reciterId, surahId)
        val meta = quranRepository.getSurahMeta(surahId)
        updateState(
            key,
            SurahDownloadState(
                surahId = surahId,
                reciterId = reciterId,
                status = DownloadStatus.IDLE,
                progress = 0f,
                totalAyahs = meta?.verses ?: 0
            )
        )
        downloadScope.launch {
            val surahDir = File(audioBaseDir, "$reciterId/surah_$surahId")
            if (surahDir.exists()) {
                surahDir.deleteRecursively()
            }
            recomputeReciterCountsSnapshot()
        }
    }

    fun deleteSurahAllReciters(surahId: Int) {
        cancelSurahAllRecitersDownload(surahId)
        for (reciter in quranRepository.reciters) {
            cancelDownload(surahId, reciter.id)
            val key = stateKey(reciter.id, surahId)
            val meta = quranRepository.getSurahMeta(surahId)
            updateState(
                key,
                SurahDownloadState(
                    surahId = surahId,
                    reciterId = reciter.id,
                    status = DownloadStatus.IDLE,
                    progress = 0f,
                    totalAyahs = meta?.verses ?: 0
                )
            )
        }
        downloadScope.launch {
            for (reciter in quranRepository.reciters) {
                val surahDir = File(audioBaseDir, "${reciter.id}/surah_$surahId")
                if (surahDir.exists()) {
                    surahDir.deleteRecursively()
                }
            }
            recomputeReciterCountsSnapshot()
        }
    }

    /**
     * Download Complete Quran (all 114 Surahs sequentially)
     */
    fun downloadAllSurahs(reciterId: String) {
        if (_batchDownloadActive.value) return

        _batchDownloadActive.value = true
        downloadScope.launch {
            val allSurahs = quranRepository.allSurahs
            var completed = 0

            for (surah in allSurahs) {
                if (!_batchDownloadActive.value || !isActive) break

                if (isSurahDownloaded(surah.id, reciterId)) {
                    completed++
                    _batchCompletedCount.value = completed
                    _batchProgress.value = completed.toFloat() / 114f
                    continue
                }

                downloadSurah(surah.id, reciterId)
                val job = activeJobs[stateKey(reciterId, surah.id)]
                job?.join()

                if (isSurahDownloaded(surah.id, reciterId)) {
                    completed++
                }
                _batchCompletedCount.value = completed
                _batchProgress.value = completed.toFloat() / 114f
            }
            _batchDownloadActive.value = false
        }
    }

    fun cancelAllDownloads() {
        _batchDownloadActive.value = false
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        multiReciterJobs.values.forEach { it.cancel() }
        multiReciterJobs.clear()
        _multiReciterStates.value = emptyMap()
        refreshStates()
    }

    fun deleteAllDownloads(reciterId: String? = null) {
        cancelAllDownloads()
        downloadScope.launch {
            if (reciterId != null) {
                val dir = File(audioBaseDir, reciterId)
                dir.deleteRecursively()
            } else {
                audioBaseDir.deleteRecursively()
                audioBaseDir.mkdirs()
            }
            refreshAllRecitersSnapshot()
        }
    }

    private fun updateState(key: String, state: SurahDownloadState) {
        val current = _downloadStates.value.toMutableMap()
        current[key] = state
        _downloadStates.value = current
    }

    fun calculateGlobalStartAyah(surahId: Int): Int {
        var start = 1
        for (i in 1 until surahId) {
            val s = quranRepository.getSurahMeta(i)
            start += s?.verses ?: 0
        }
        return start
    }
}
