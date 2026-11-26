package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioState
import com.example.audio.QuranAudioPlayer
import com.example.data.model.Ayah
import com.example.data.model.DownloadStatus
import com.example.data.model.SurahMeta
import com.example.data.model.SurahReadingMode
import com.example.ui.MainViewModel
import com.example.ui.theme.AmiriQuranFamily
import com.example.ui.theme.CairoArabicFamily
import com.example.ui.theme.EmeraldGreenContainer
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.EmeraldGreenPrimary
import com.example.ui.theme.IslamicGold
import com.example.ui.theme.QuranAyahGold

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderScreen(
    surahId: Int,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val surah = remember(surahId) { viewModel.quranRepo.getSurahMeta(surahId) } ?: return
    val ayahs by viewModel.currentAyahs.collectAsState()
    val isLoading by viewModel.isAyahsLoading.collectAsState()
    val errorMessage by viewModel.readerErrorMessage.collectAsState()
    val fontSize by viewModel.quranFontSize.collectAsState()
    val readingMode by viewModel.activeReadingMode.collectAsState()
    val listState = rememberLazyListState()

    var showReciterDialog by remember { mutableStateOf(false) }
    var showDownloadDialog by remember { mutableStateOf(false) }

    val reciterId = viewModel.prefs.selectedReciterId
    val reciterName = remember(reciterId) {
        viewModel.quranRepo.reciters.find { it.id == reciterId }?.nameAr ?: "مشاري العفاسي"
    }

    val downloadedRecitersPerSurah by viewModel.downloadedRecitersPerSurah.collectAsState()
    val downloadedReciters = downloadedRecitersPerSurah[surah.id].orEmpty()

    val isCurrentReciterDownloaded by remember(viewModel, reciterId, surah.id) {
        viewModel.downloadManager.downloadStates
            .map { it["${reciterId}_${surah.id}"]?.status == DownloadStatus.COMPLETED }
            .distinctUntilChanged()
    }.collectAsState(initial = false)

    val isPlayingThisSurah by remember(viewModel, surah.id) {
        viewModel.audioPlayer.audioState
            .map { it.isPlaying && it.currentSurahId == surah.id }
            .distinctUntilChanged()
    }.collectAsState(initial = false)

    val activePlayingAyahNumber by remember(viewModel, surah.id) {
        viewModel.audioPlayer.audioState
            .map { if (it.isPlaying && it.currentSurahId == surah.id) it.currentAyahNumber else null }
            .distinctUntilChanged()
    }.collectAsState(initial = null)

    BackHandler {
        viewModel.navigateBack()
    }

    LaunchedEffect(surahId) {
        viewModel.loadSurahAyahs(surahId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "سورة ${surah.name}",
                            fontFamily = CairoArabicFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "${surah.nameEn} • ${surah.verses} آية • ${surah.typeAr}",
                            fontFamily = CairoArabicFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.navigateBack() },
                        modifier = Modifier.testTag("reader_back_button")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                },
                actions = {
                    // Font Size Minus
                    IconButton(
                        onClick = {
                            if (fontSize > 18f) viewModel.updateFontSize(fontSize - 2f)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.TextDecrease,
                            contentDescription = "تصغير الخط",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Font Size Plus
                    IconButton(
                        onClick = {
                            if (fontSize < 40f) viewModel.updateFontSize(fontSize + 2f)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.TextIncrease,
                            contentDescription = "تكبير الخط",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Download Button (isolated state collection)
                    ReaderDownloadActionIcon(
                        surahId = surah.id,
                        reciterId = reciterId,
                        downloadedCount = downloadedReciters.size,
                        viewModel = viewModel,
                        onClick = { showDownloadDialog = true }
                    )

                    // Reciter Selection
                    IconButton(
                        onClick = { showReciterDialog = true },
                        modifier = Modifier.testTag("reciter_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "اختيار القارئ",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            ReaderBottomAudioBar(
                viewModel = viewModel,
                fallbackSurah = surah,
                reciterName = reciterName
            )
        }
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .testTag("quran_reader_screen")
        ) {
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "جاري تحميل آيات سورة ${surah.name}...",
                            fontFamily = CairoArabicFamily,
                            fontSize = 14.sp
                        )
                    }
                }
            } else if (errorMessage != null && ayahs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = errorMessage ?: "خطأ",
                            fontFamily = CairoArabicFamily,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.loadSurahAyahs(surahId) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldGreenPrimary,
                                contentColor = Color.White
                            )
                        ) {
                            Text("إعادة المحاولة", fontFamily = CairoArabicFamily)
                        }
                    }
                }
            } else {
                val mushafChunks = remember(surah.id, ayahs) { ayahs.chunked(15) }
                val hasTranslations = remember(ayahs) { ayahs.any { it.translation.isNotBlank() } }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // ═══════════════════════════════════════════════════════════
                    // PREMIUM SURAH OPENING HEADER EXPERIENCE
                    // ═══════════════════════════════════════════════════════════
                    item(key = "surah_header_${surah.id}", contentType = "surah_header") {
                        SurahOpeningHeaderCard(
                            surah = surah,
                            reciterName = reciterName,
                            readingMode = readingMode,
                            isDownloaded = isCurrentReciterDownloaded,
                            downloadedRecitersCount = downloadedReciters.size,
                            isPlaying = isPlayingThisSurah,
                            onSelectReadingMode = { selectedMode ->
                                viewModel.setReadingMode(selectedMode, switchPlayingAudio = true)
                            },
                            onPlayFullSurah = {
                                val currentAudio = viewModel.audioPlayer.audioState.value
                                val sameTrackLoaded = currentAudio.currentSurahId == surah.id &&
                                    currentAudio.mode == readingMode &&
                                    (currentAudio.isPlaying || currentAudio.isLoading || currentAudio.currentPositionMs > 0 || currentAudio.currentAyahNumber != null)
                                if (sameTrackLoaded) {
                                    viewModel.audioPlayer.togglePlayPause()
                                } else if (readingMode == SurahReadingMode.CONTINUOUS) {
                                    viewModel.audioPlayer.playFullSurah(surah.id, reciterId)
                                } else if (ayahs.isNotEmpty()) {
                                    viewModel.audioPlayer.playAyah(ayahs.first(), surah.id, ayahs, reciterId)
                                }
                            },
                            onSelectReciter = { showReciterDialog = true },
                            onOpenDownloadOptions = { showDownloadDialog = true }
                        )
                    }

                    if (readingMode == SurahReadingMode.CONTINUOUS) {
                        val copyFullSurahAction = {
                            val fullText = buildString {
                                appendLine("سورة ${surah.name}")
                                ayahs.forEach { a ->
                                    append("${cleanAyahTextForMushaf(surah.id, a)} ﴿${toArabicIndicNumber(a.numberInSurah)}﴾ ")
                                }
                            }
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Surah ${surah.name}", fullText))
                            Toast.makeText(context, "تم نسخ نص سورة ${surah.name}", Toast.LENGTH_SHORT).show()
                        }
                        val shareFullSurahAction = {
                            val fullText = buildString {
                                appendLine("سورة ${surah.name}")
                                ayahs.forEach { a ->
                                    append("${cleanAyahTextForMushaf(surah.id, a)} ﴿${toArabicIndicNumber(a.numberInSurah)}﴾ ")
                                }
                                append("\n\nتطبيق نور القرآن")
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, fullText)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "مشاركة سورة ${surah.name}"))
                        }

                        // Mushaf Top Action Bar
                        item(key = "continuous_mushaf_header_${surah.id}", contentType = "mushaf_header") {
                            ContinuousMushafHeaderBar(
                                totalAyahs = ayahs.size,
                                isPlaying = isPlayingThisSurah && viewModel.audioPlayer.audioState.value.mode == SurahReadingMode.CONTINUOUS,
                                onTogglePlay = {
                                    val currentAudio = viewModel.audioPlayer.audioState.value
                                    if (currentAudio.currentSurahId == surah.id && currentAudio.mode == SurahReadingMode.CONTINUOUS && (currentAudio.isPlaying || currentAudio.currentPositionMs > 0L)) {
                                        viewModel.audioPlayer.togglePlayPause()
                                    } else {
                                        viewModel.audioPlayer.playFullSurah(surah.id, reciterId)
                                    }
                                },
                                onCopyFullSurah = copyFullSurahAction,
                                onShareFullSurah = shareFullSurahAction
                            )
                        }

                        // Chunked Continuous Mushaf Pages (15 verses per card -> 60fps layout/scroll even on Al-Baqarah 286 verses)
                        items(
                            count = mushafChunks.size,
                            key = { idx -> "mushaf_chunk_${surah.id}_$idx" },
                            contentType = { "mushaf_chunk" }
                        ) { chunkIdx ->
                            val chunk = mushafChunks[chunkIdx]
                            ContinuousMushafChunkCard(
                                surah = surah,
                                chunkAyahs = chunk,
                                pageNumber = chunkIdx + 1,
                                totalPages = mushafChunks.size,
                                fontSize = fontSize
                            )
                        }

                        // Optional expandable translations item at end of Surah
                        if (hasTranslations) {
                            item(key = "mushaf_translations_${surah.id}", contentType = "mushaf_translations") {
                                ContinuousMushafTranslationsCard(ayahs = ayahs)
                            }
                        }
                    } else {
                        // Verses List (Segmented / Verse-by-Verse Mode)
                        items(
                            items = ayahs,
                            key = { it.numberInSurah },
                            contentType = { "ayah_card" }
                        ) { ayah ->
                            val isPlayingThis = activePlayingAyahNumber == ayah.numberInSurah

                            AyahCard(
                                ayah = ayah,
                                surah = surah,
                                fontSize = fontSize,
                                isPlaying = isPlayingThis,
                                onPlay = {
                                    viewModel.audioPlayer.playAyah(ayah, surah.id, ayahs, reciterId)
                                },
                                onBookmark = {
                                    viewModel.toggleBookmark(surah.id, surah.name, ayah.numberInSurah, ayah.text)
                                },
                                onCopy = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText(
                                        "Quran Ayah",
                                        "«${ayah.text}» [سورة ${surah.name}: ${ayah.numberInSurah}]"
                                    )
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "تم نسخ الآية الكريمة", Toast.LENGTH_SHORT).show()
                                },
                                onShare = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "«${ayah.text}»\n[سورة ${surah.name}: ${ayah.numberInSurah}]\n${ayah.translation}\nتطبيق نور القرآن"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة الآية"))
                                }
                            )
                        }
                    }

                    // Navigation Between Surahs (Next & Prev buttons)
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (surah.id < 114) {
                                Button(
                                    onClick = { viewModel.openSurahReader(surah.id + 1) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldGreenPrimary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "السورة التالية ⬅️",
                                        fontFamily = CairoArabicFamily
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(1.dp))
                            }

                            if (surah.id > 1) {
                                OutlinedButton(
                                    onClick = { viewModel.openSurahReader(surah.id - 1) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "➡️ السورة السابقة",
                                        fontFamily = CairoArabicFamily
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Download Dialog for Surah Reader
    if (showDownloadDialog) {
        val multiStates by viewModel.multiReciterStates.collectAsState()
        val multiState = multiStates[surah.id]
        AlertDialog(
            onDismissRequest = { showDownloadDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "تحميل سورة ${surah.name}",
                    fontFamily = CairoArabicFamily,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "اختر طريقة التحميل للاستماع دون اتصال:",
                        fontFamily = CairoArabicFamily,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Option 1: Current Reciter
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isCurrentReciterDownloaded) {
                                    viewModel.deleteSurahDownload(surah.id)
                                    Toast.makeText(context, "تم حذف التحميل", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.downloadSurah(surah.id)
                                    Toast.makeText(context, "بدأ التحميل بصوت $reciterName", Toast.LENGTH_SHORT).show()
                                }
                                showDownloadDialog = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "1. بصوت $reciterName",
                                    fontFamily = CairoArabicFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (isCurrentReciterDownloaded) "محملة بالفعل (اضغط للحذف)" else "تحميل هذا القارئ فقط",
                                    fontFamily = CairoArabicFamily,
                                    fontSize = 11.sp,
                                    color = if (isCurrentReciterDownloaded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Icon(
                                imageVector = if (isCurrentReciterDownloaded) Icons.Default.DeleteOutline else Icons.Default.Download,
                                contentDescription = null,
                                tint = if (isCurrentReciterDownloaded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    // Option 2: All 8 Reciters
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (multiState?.isDownloading == true) {
                                    viewModel.cancelSurahAllRecitersDownload(surah.id)
                                    Toast.makeText(context, "تم إلغاء التحميل الجماعي", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.downloadSurahAllReciters(surah.id)
                                    Toast.makeText(context, "بدأ تحميل سورة ${surah.name} بجميع القراء (8 قراء)", Toast.LENGTH_SHORT).show()
                                }
                                showDownloadDialog = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "2. تحميل السورة بجميع القراء (8 قراء)",
                                    fontFamily = CairoArabicFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "حفظ تلاوات السورة بجميع الأصوات للاستماع دون إنترنت (${downloadedReciters.size} محملين)",
                                    fontFamily = CairoArabicFamily,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Icon(
                                imageVector = if (multiState?.isDownloading == true) Icons.Default.Close else Icons.Default.LibraryMusic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    // Option 3: Delete All (if any)
                    if (downloadedReciters.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                viewModel.deleteSurahAllReciters(surah.id)
                                Toast.makeText(context, "تم حذف كافة تنزيلات السورة", Toast.LENGTH_SHORT).show()
                                showDownloadDialog = false
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حذف جميع التنزيلات لهذه السورة (${downloadedReciters.size} قراء)", fontFamily = CairoArabicFamily, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDownloadDialog = false }) {
                    Text("إغلاق", fontFamily = CairoArabicFamily)
                }
            }
        )
    }

    // Reciter Selection Dialog
    if (showReciterDialog) {
        val downloadStates by viewModel.downloadManager.downloadStates.collectAsState()
        AlertDialog(
            onDismissRequest = { showReciterDialog = false },
            title = {
                Text(
                    text = "اختيار القارئ المفضل (8 قراء)",
                    fontFamily = CairoArabicFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 350.dp)) {
                    items(viewModel.quranRepo.reciters) { reciter ->
                        val isSelected = reciterId == reciter.id
                        val isReciterDownloaded = downloadStates["${reciter.id}_${surah.id}"]?.status == DownloadStatus.COMPLETED

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.prefs.selectedReciterId = reciter.id
                                    showReciterDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = reciter.nameAr,
                                        fontFamily = CairoArabicFamily,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isReciterDownloaded) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "محمل ✓",
                                                fontFamily = CairoArabicFamily,
                                                fontSize = 9.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = reciter.nameEn,
                                    fontFamily = CairoArabicFamily,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReciterDialog = false }) {
                    Text("إغلاق", fontFamily = CairoArabicFamily)
                }
            }
        )
    }
}

/**
 * Premium Surah Opening Header Card with Islamic Ornate Styling
 */
@Composable
fun SurahOpeningHeaderCard(
    surah: SurahMeta,
    reciterName: String,
    readingMode: SurahReadingMode,
    isDownloaded: Boolean,
    downloadedRecitersCount: Int,
    isPlaying: Boolean,
    onSelectReadingMode: (SurahReadingMode) -> Unit,
    onPlayFullSurah: () -> Unit,
    onSelectReciter: () -> Unit,
    onOpenDownloadOptions: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("surah_opening_header"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.5.dp,
                    brush = Brush.horizontalGradient(
                        listOf(IslamicGold.copy(alpha = 0.3f), IslamicGold, IslamicGold.copy(alpha = 0.3f))
                    ),
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Meta Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "رقم السورة: ${surah.id}",
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = surah.typeAr,
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${surah.verses} آية",
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Grand Calligraphy Surah Name
            Text(
                text = "سُورَةُ ${surah.name}",
                fontFamily = AmiriQuranFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Text(
                text = "${surah.nameEn} • ${surah.meaning}",
                fontFamily = CairoArabicFamily,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Reading Mode Switcher (Continuous vs Verse-by-Verse)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isContinuous = readingMode == SurahReadingMode.CONTINUOUS
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isContinuous) EmeraldGreenPrimary else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectReadingMode(SurahReadingMode.CONTINUOUS) }
                            .testTag("mode_continuous_tab")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = if (isContinuous) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "قراءة متواصلة",
                                fontFamily = CairoArabicFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isContinuous) Color.White else MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (!isContinuous) EmeraldGreenPrimary else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectReadingMode(SurahReadingMode.VERSE_BY_VERSE) }
                            .testTag("mode_verse_tab")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ViewAgenda,
                                contentDescription = null,
                                tint = if (!isContinuous) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "متقطعة (آية بآية)",
                                fontFamily = CairoArabicFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (!isContinuous) Color.White else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Audio & Download Bar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Play / Pause Full Surah Button
                    Button(
                        onClick = onPlayFullSurah,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGreenPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("header_play_surah_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPlaying) {
                                "إيقاف مؤقت"
                            } else if (readingMode == SurahReadingMode.CONTINUOUS) {
                                "استماع متواصل"
                            } else {
                                "استماع آية بآية"
                            },
                            fontFamily = CairoArabicFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }

                    // Reciter Selector Chip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.clickable(onClick = onSelectReciter)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = reciterName,
                                fontFamily = CairoArabicFamily,
                                fontSize = 11.sp,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Download Options Button
                    IconButton(
                        onClick = onOpenDownloadOptions,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isDownloaded || downloadedRecitersCount > 0) Icons.Default.CheckCircle else Icons.Default.CloudDownload,
                            contentDescription = "خيارات التحميل",
                            tint = if (isDownloaded || downloadedRecitersCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Basmala Calligraphy Header (Except Surah 9 At-Tawbah)
            if (surah.id != 9) {
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "❖",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        fontFamily = AmiriQuranFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "❖",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
fun AyahCard(
    ayah: Ayah,
    surah: SurahMeta,
    fontSize: Float,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onBookmark: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ayah_card_${ayah.numberInSurah}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPlaying) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isPlaying) 3.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Verse Header: Ayah Number & Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Ayah Number
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isPlaying) EmeraldGreenPrimary else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${ayah.numberInSurah}",
                            fontFamily = CairoArabicFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isPlaying) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Action Icons
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Play Ayah
                    IconButton(onClick = onPlay, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "تشغيل الآية",
                            tint = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Bookmark Ayah
                    IconButton(onClick = onBookmark, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (ayah.isBookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "حفظ الآية",
                            tint = if (ayah.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Copy Ayah
                    IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "نسخ",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Share Ayah
                    IconButton(onClick = onShare, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "مشاركة",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Arabic Quranic Verse Text
            Text(
                text = ayah.text,
                fontFamily = AmiriQuranFamily,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.8).sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Right,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )

            // English / Translation Text
            if (ayah.translation.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = ayah.translation,
                    fontFamily = CairoArabicFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Left,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Isolated download button in Reader TopAppBar so progress updates don't recompose the Surah verses list.
 */
@Composable
private fun ReaderDownloadActionIcon(
    surahId: Int,
    reciterId: String,
    downloadedCount: Int,
    viewModel: MainViewModel,
    onClick: () -> Unit
) {
    val dlStates by viewModel.downloadManager.downloadStates.collectAsState()
    val multiStates by viewModel.multiReciterStates.collectAsState()
    val currentDl = dlStates["${reciterId}_$surahId"]
    val multiState = multiStates[surahId]
    val isDownloaded = currentDl?.status == DownloadStatus.COMPLETED

    IconButton(onClick = onClick) {
        if (multiState?.isDownloading == true) {
            CircularProgressIndicator(
                progress = { multiState.overallProgress },
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.secondary,
                strokeWidth = 2.dp
            )
        } else if (currentDl?.status == DownloadStatus.DOWNLOADING) {
            CircularProgressIndicator(
                progress = { currentDl.progress },
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.dp
            )
        } else if (isDownloaded || downloadedCount > 0) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "خيارات التحميل",
                tint = MaterialTheme.colorScheme.primary
            )
        } else {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = "تحميل السورة",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Isolated audio player bottom bar so 400ms position ticks recompose ONLY this bar.
 */
@Composable
private fun ReaderBottomAudioBar(
    viewModel: MainViewModel,
    fallbackSurah: SurahMeta,
    reciterName: String
) {
    val audioState by viewModel.audioPlayer.audioState.collectAsState()
    if (!audioState.isPlaying && !audioState.isLoading && audioState.currentSurahId == null) return

    val playingSurah = audioState.currentSurahId?.let { viewModel.quranRepo.getSurahMeta(it) } ?: fallbackSurah
    val isContinuousAudio = audioState.mode == SurahReadingMode.CONTINUOUS

    Surface(
        color = EmeraldGreenDark,
        contentColor = Color.White,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = IslamicGold.copy(alpha = 0.2f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = IslamicGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val titleText = when {
                                isContinuousAudio -> "سورة ${playingSurah.name} • تلاوة متواصلة"
                                audioState.currentAyahNumber == 0 -> "سورة ${playingSurah.name} • البسملة"
                                else -> "سورة ${playingSurah.name} • الآية ${audioState.currentAyahNumber ?: 1}"
                            }
                            Text(
                                text = titleText,
                                fontFamily = CairoArabicFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (audioState.isLocalOffline) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = IslamicGold
                                ) {
                                    Text(
                                        text = "محلي",
                                        fontFamily = CairoArabicFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldGreenDark,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "القارئ: $reciterName",
                            fontFamily = CairoArabicFamily,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.audioPlayer.stop() },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "إغلاق",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(
                    onClick = { viewModel.audioPlayer.cycleRepeatMode() },
                    modifier = Modifier.size(44.dp)
                ) {
                    val icon = when (audioState.repeatMode) {
                        1 -> Icons.Default.RepeatOne
                        2 -> Icons.Default.Repeat
                        else -> Icons.AutoMirrored.Filled.PlaylistPlay
                    }
                    val tint = if (audioState.repeatMode > 0) IslamicGold else Color.White.copy(alpha = 0.7f)
                    Icon(imageVector = icon, contentDescription = "نمط التكرار", tint = tint, modifier = Modifier.size(22.dp))
                }

                if (isContinuousAudio) {
                    IconButton(
                        onClick = { viewModel.audioPlayer.seekBackward() },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay10,
                            contentDescription = "ترجيع ١٠ ثوان",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = { viewModel.audioPlayer.previousAyah() },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "الآية السابقة",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Box(contentAlignment = Alignment.Center) {
                    if (audioState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(46.dp),
                            color = IslamicGold,
                            strokeWidth = 2.dp
                        )
                    }
                    IconButton(
                        onClick = { viewModel.audioPlayer.togglePlayPause() },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(IslamicGold)
                            .testTag("player_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (audioState.isPlaying || audioState.isLoading) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "تشغيل/إيقاف",
                            tint = EmeraldGreenDark
                        )
                    }
                }

                if (isContinuousAudio) {
                    IconButton(
                        onClick = { viewModel.audioPlayer.seekForward() },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forward10,
                            contentDescription = "تقديم ١٠ ثوان",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = { viewModel.audioPlayer.nextAyah() },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "الآية التالية",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            if (isContinuousAudio && audioState.durationMs > 0L) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = QuranAudioPlayer.formatTimeMs(audioState.currentPositionMs),
                        fontFamily = CairoArabicFamily,
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Slider(
                        value = audioState.progress.coerceIn(0f, 1f),
                        onValueChange = { fraction ->
                            val targetMs = (fraction * audioState.durationMs).toLong()
                            viewModel.audioPlayer.seekTo(targetMs)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .height(24.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = IslamicGold,
                            activeTrackColor = IslamicGold,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        )
                    )
                    Text(
                        text = QuranAudioPlayer.formatTimeMs(audioState.durationMs),
                        fontFamily = CairoArabicFamily,
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            if (audioState.errorMessage != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = audioState.errorMessage ?: "",
                    fontFamily = CairoArabicFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Top control bar for Continuous Mushaf reading mode (preserves testTag("continuous_mushaf_card")).
 */
@Composable
fun ContinuousMushafHeaderBar(
    totalAyahs: Int,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onCopyFullSurah: () -> Unit,
    onShareFullSurah: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("continuous_mushaf_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "مصحف متواصل • $totalAyahs آية",
                    fontFamily = CairoArabicFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                        contentDescription = "تشغيل أو إيقاف التلاوة المتواصلة",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onCopyFullSurah,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "نسخ السورة",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onShareFullSurah,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "مشاركة السورة",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Paginated 15-verse Mushaf card so long Surahs (like Al-Baqarah) lay out & scroll at full 60+ FPS.
 */
@Composable
fun ContinuousMushafChunkCard(
    surah: SurahMeta,
    chunkAyahs: List<Ayah>,
    pageNumber: Int,
    totalPages: Int,
    fontSize: Float
) {
    val ayahNumberColor = MaterialTheme.colorScheme.primary
    val chunkAnnotatedText = remember(surah.id, chunkAyahs, ayahNumberColor) {
        buildAnnotatedString {
            chunkAyahs.forEachIndexed { index, ayah ->
                val cleaned = cleanAyahTextForMushaf(surah.id, ayah)
                append(cleaned)
                append(" ")
                withStyle(
                    SpanStyle(
                        color = ayahNumberColor,
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append("﴿${toArabicIndicNumber(ayah.numberInSurah)}﴾")
                }
                if (index < chunkAyahs.lastIndex) {
                    append(" ")
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            if (totalPages > 1) {
                val firstNum = chunkAyahs.firstOrNull()?.numberInSurah ?: 1
                val lastNum = chunkAyahs.lastOrNull()?.numberInSurah ?: 1
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الآيات $firstNum – $lastNum",
                        fontFamily = CairoArabicFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "صفحة $pageNumber / $totalPages",
                        fontFamily = CairoArabicFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = chunkAnnotatedText,
                fontFamily = AmiriQuranFamily,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 2.05f).sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ContinuousMushafTranslationsCard(ayahs: List<Ayah>) {
    var showTranslations by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            TextButton(
                onClick = { showTranslations = !showTranslations },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (showTranslations) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (showTranslations) "إخفاء الترجمة" else "عرض ترجمة الآيات",
                    fontFamily = CairoArabicFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (showTranslations) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    ayahs.forEach { ayah ->
                        if (ayah.translation.isNotBlank()) {
                            Text(
                                text = "${ayah.numberInSurah}. ${ayah.translation}",
                                fontFamily = CairoArabicFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Left,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

private val BISMILLAH_LEADING_REGEX = Regex(
    "^\\ufeff?\\s*ب[ِ\\u064B-\\u0670]*س[ْ\\u064B-\\u0670]*م[ِ\\u064B-\\u0670]*\\s+[اٱ]ل[ل\\u064B-\\u0670]*ه[ِ\\u064B-\\u0670]*\\s+[اٱ]لر[\\u064B-\\u0670]*ح[ْ\\u064B-\\u0670]*م[ٰ\\u064B-\\u0670]*ن[ِ\\u064B-\\u0670]*\\s+[اٱ]لر[\\u064B-\\u0670]*ح[ِ\\u064B-\\u0670]*ي[\\u064B-\\u0670]*م[ِ\\u064B-\\u0670]*\\s*"
)

internal fun cleanAyahTextForMushaf(surahId: Int, ayah: Ayah): String {
    if (surahId == 1 || surahId == 9 || ayah.numberInSurah != 1) {
        return ayah.text
    }
    return BISMILLAH_LEADING_REGEX.replaceFirst(ayah.text, "").ifBlank { ayah.text }
}

internal fun toArabicIndicNumber(number: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') digits[ch - '0'] else ch
    }.joinToString("")
}

