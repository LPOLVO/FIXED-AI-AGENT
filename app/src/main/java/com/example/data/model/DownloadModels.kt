package com.example.data.model

import androidx.compose.runtime.Immutable

enum class DownloadStatus {
    IDLE,
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED
}

@Immutable
data class SurahDownloadState(
    val surahId: Int,
    val reciterId: String,
    val status: DownloadStatus = DownloadStatus.IDLE,
    val progress: Float = 0f,              // 0.0 to 1.0
    val downloadedAyahs: Int = 0,
    val totalAyahs: Int = 0,
    val totalBytes: Long = 0L,
    val errorMessage: String? = null
)

@Immutable
data class StorageUsageInfo(
    val usedBytes: Long,
    val availableBytes: Long
) {
    val usedFormatted: String get() = formatBytes(usedBytes)
    val availableFormatted: String get() = formatBytes(availableBytes)

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes <= 0) return "0 بايت"
            val kb = bytes / 1024.0
            val mb = kb / 1024.0
            val gb = mb / 1024.0
            return when {
                gb >= 1.0 -> String.format(java.util.Locale.US, "%.2f جيجابايت", gb)
                mb >= 1.0 -> String.format(java.util.Locale.US, "%.1f ميجابايت", mb)
                kb >= 1.0 -> String.format(java.util.Locale.US, "%.0f كيلوبايت", kb)
                else -> "$bytes بايت"
            }
        }
    }
}

@Immutable
data class MultiReciterSurahDownloadState(
    val surahId: Int,
    val isDownloading: Boolean = false,
    val currentReciterName: String = "",
    val completedRecitersCount: Int = 0,
    val totalRecitersCount: Int = 8,
    val overallProgress: Float = 0f,
    val errorMessage: String? = null
)

@Immutable
data class DownloadedSurahSummary(
    val surah: SurahMeta,
    val downloadedReciters: List<Reciter>,
    val totalSizeBytes: Long
)
