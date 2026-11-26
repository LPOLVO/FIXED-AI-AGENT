package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DownloadStatus
import com.example.data.model.StorageUsageInfo
import com.example.data.model.SurahMeta
import com.example.data.model.SurahReadingMode
import com.example.ui.MainViewModel
import com.example.ui.navigation.Screen
import com.example.ui.theme.AmiriQuranFamily
import com.example.ui.theme.CairoArabicFamily
import com.example.ui.theme.EmeraldGreenContainer
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.EmeraldGreenPrimary
import com.example.ui.theme.IslamicGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("السور (114)", "الأجزاء (30)", "العلامات المحفوظة")
    val searchQuery by viewModel.surahSearchQuery.collectAsState()
    val surahs by viewModel.filteredSurahs.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val downloadStates by viewModel.downloadManager.downloadStates.collectAsState()
    val multiReciterStates by viewModel.multiReciterStates.collectAsState()
    val downloadedReciterCounts by viewModel.downloadedReciterCounts.collectAsState()
    val downloadedRecitersPerSurah by viewModel.downloadedRecitersPerSurah.collectAsState()
    val currentReciterId = viewModel.prefs.selectedReciterId
    val currentReciterName = remember(currentReciterId) {
        viewModel.quranRepo.reciters.find { it.id == currentReciterId }?.nameAr ?: "مشاري العفاسي"
    }
    val juzList = remember { viewModel.quranRepo.juzList }

    // Dialog state for Surah download options
    var selectedSurahForDownload by remember { mutableStateOf<SurahMeta?>(null) }

    // Dialog state for choosing Continuous vs Verse-by-Verse when selecting a Surah
    var pendingSurahSelection by remember { mutableStateOf<Pair<SurahMeta, Int>?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("quran_screen")
    ) {
        // Search & Downloads Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.filterSurahs(it) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("quran_search_field"),
                placeholder = {
                    Text(
                        text = "ابحث عن سورة...",
                        fontFamily = CairoArabicFamily,
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.filterSurahs("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Downloads Shortcut Button
            IconButton(
                onClick = { viewModel.navigateTo(Screen.Downloads) },
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .testTag("quran_downloads_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DownloadForOffline,
                    contentDescription = "التنزيلات",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Tab Row
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontFamily = CairoArabicFamily,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp,
                            color = if (selectedTab == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                // Surahs List
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(surahs, key = { it.id }, contentType = { "surah" }) { surah ->
                        val key = "${currentReciterId}_${surah.id}"
                        val dlState = downloadStates[key]
                        val multiState = multiReciterStates[surah.id]
                        val isDownloaded = dlState?.status == DownloadStatus.COMPLETED
                        val recitersCount = downloadedReciterCounts[surah.id] ?: 0

                        SurahItemCard(
                            surah = surah,
                            isDownloaded = isDownloaded,
                            downloadedRecitersCount = recitersCount,
                            downloadState = dlState,
                            isMultiDownloading = multiState?.isDownloading == true,
                            multiProgress = multiState?.overallProgress ?: 0f,
                            onDownloadClick = {
                                selectedSurahForDownload = surah
                            },
                            onClick = { pendingSurahSelection = surah to 1 }
                        )
                    }
                }
            }
            1 -> {
                // Juz List
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(juzList, key = { it.id }) { juz ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val surahMeta = viewModel.quranRepo.getSurahMeta(juz.startSurahId)
                                    if (surahMeta != null) {
                                        pendingSurahSelection = surahMeta to juz.startAyah
                                    } else {
                                        viewModel.openSurahReader(juz.startSurahId, juz.startAyah)
                                    }
                                }
                                .testTag("juz_item_${juz.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${juz.id}",
                                                fontFamily = CairoArabicFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column {
                                        Text(
                                            text = juz.name,
                                            fontFamily = CairoArabicFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "يبدأ من سورة ${juz.startSurahName} (الآية ${juz.startAyah})",
                                            fontFamily = CairoArabicFamily,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = Icons.Default.ArrowBackIosNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
            2 -> {
                // Bookmarks List
                if (bookmarks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "لا توجد علامات محفوظة",
                                fontFamily = CairoArabicFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "يمكنك حفظ أي آية للرجوع إليها لاحقاً من شاشة قراءة السورة",
                                fontFamily = CairoArabicFamily,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(bookmarks, key = { "${it.surahId}_${it.ayahNumber}" }) { bookmark ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.openSurahReader(bookmark.surahId, bookmark.ayahNumber)
                                    }
                                    .testTag("bookmark_item_${bookmark.surahId}_${bookmark.ayahNumber}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Bookmark,
                                            contentDescription = null,
                                            tint = IslamicGold,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "سورة ${bookmark.surahName} • الآية ${bookmark.ayahNumber}",
                                                fontFamily = CairoArabicFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (bookmark.ayahText.isNotBlank()) {
                                                Text(
                                                    text = bookmark.ayahText,
                                                    fontFamily = CairoArabicFamily,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            viewModel.prefs.removeBookmark(bookmark.surahId, bookmark.ayahNumber)
                                            viewModel.bookmarks.value = viewModel.prefs.getBookmarks()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "حذف العلامة",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Surah Download Options Dialog
    selectedSurahForDownload?.let { surah ->
        val isCurrentDownloaded = downloadStates["${currentReciterId}_${surah.id}"]?.status == DownloadStatus.COMPLETED
        val downloadedReciters = downloadedRecitersPerSurah[surah.id].orEmpty()
        val multiState = multiReciterStates[surah.id]

        AlertDialog(
            onDismissRequest = { selectedSurahForDownload = null },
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
                        text = "اختر نمط التحميل للاستماع دون اتصال بالإنترنت:",
                        fontFamily = CairoArabicFamily,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Option 1: Download current reciter
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isCurrentDownloaded) {
                                    viewModel.deleteSurahDownload(surah.id)
                                } else {
                                    viewModel.downloadSurah(surah.id)
                                }
                                selectedSurahForDownload = null
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "1. بصوت $currentReciterName",
                                    fontFamily = CairoArabicFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (isCurrentDownloaded) "محملة بالفعل (اضغط للحذف)" else "تحميل صوت القارئ الحالي فقط",
                                    fontFamily = CairoArabicFamily,
                                    fontSize = 11.sp,
                                    color = if (isCurrentDownloaded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Icon(
                                imageVector = if (isCurrentDownloaded) Icons.Default.DeleteOutline else Icons.Default.Download,
                                contentDescription = null,
                                tint = if (isCurrentDownloaded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    // Option 2: Download with ALL 8 Reciters
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (multiState?.isDownloading == true) {
                                    viewModel.cancelSurahAllRecitersDownload(surah.id)
                                } else {
                                    viewModel.downloadSurahAllReciters(surah.id)
                                }
                                selectedSurahForDownload = null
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
                                    text = "تحميل السورة بكافة الأصوات المتاحة (${downloadedReciters.size} محملين حالياً)",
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

                    // Option 3: Delete All Reciters for this surah (if any downloaded)
                    if (downloadedReciters.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                viewModel.deleteSurahAllReciters(surah.id)
                                selectedSurahForDownload = null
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
                TextButton(onClick = { selectedSurahForDownload = null }) {
                    Text("إغلاق", fontFamily = CairoArabicFamily)
                }
            }
        )
    }

    // Mode Selection Dialog when selecting a Surah (Continuous vs Verse-by-Verse)
    pendingSurahSelection?.let { (surah, initialAyah) ->
        AlertDialog(
            onDismissRequest = { pendingSurahSelection = null },
            icon = {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "سُورَةُ ${surah.name}",
                        fontFamily = AmiriQuranFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "اختر طريقة القراءة والاستماع",
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Option 1: Continuous Mode (قراءة متواصلة)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mode_option_continuous")
                            .clickable {
                                pendingSurahSelection = null
                                viewModel.openSurahReader(
                                    surahId = surah.id,
                                    initialAyah = initialAyah,
                                    mode = SurahReadingMode.CONTINUOUS,
                                    autoPlayAudio = false
                                )
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "قراءة متواصلة (بدون تقطيع)",
                                            fontFamily = CairoArabicFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "تلاوة السورة كاملة كملف متصل مع عرض المصحف المتصل",
                                            fontFamily = CairoArabicFamily,
                                            fontSize = 11.sp,
                                            lineHeight = 16.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        pendingSurahSelection = null
                                        viewModel.openSurahReader(
                                            surahId = surah.id,
                                            initialAyah = initialAyah,
                                            mode = SurahReadingMode.CONTINUOUS,
                                            autoPlayAudio = true
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldGreenPrimary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_continuous_play")
                                ) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("استماع متواصل", fontFamily = CairoArabicFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = {
                                        pendingSurahSelection = null
                                        viewModel.openSurahReader(
                                            surahId = surah.id,
                                            initialAyah = initialAyah,
                                            mode = SurahReadingMode.CONTINUOUS,
                                            autoPlayAudio = false
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_continuous_read")
                                ) {
                                    Text("قراءة متواصلة", fontFamily = CairoArabicFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }

                    // Option 2: Verse-by-Verse Mode (قراءة متقطعة - آية بآية)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mode_option_verse_by_verse")
                            .clickable {
                                pendingSurahSelection = null
                                viewModel.openSurahReader(
                                    surahId = surah.id,
                                    initialAyah = initialAyah,
                                    mode = SurahReadingMode.VERSE_BY_VERSE,
                                    autoPlayAudio = false
                                )
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.FormatListNumbered,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "قراءة متقطعة (آية بآية)",
                                        fontFamily = CairoArabicFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "تلاوة كل آية منفصلة مع البدء بالبسملة والترجمة والنسخ",
                                        fontFamily = CairoArabicFamily,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        pendingSurahSelection = null
                                        viewModel.openSurahReader(
                                            surahId = surah.id,
                                            initialAyah = initialAyah,
                                            mode = SurahReadingMode.VERSE_BY_VERSE,
                                            autoPlayAudio = true
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = IslamicGold, contentColor = EmeraldGreenDark),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_verse_play")
                                ) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("استماع آية بآية", fontFamily = CairoArabicFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        pendingSurahSelection = null
                                        viewModel.openSurahReader(
                                            surahId = surah.id,
                                            initialAyah = initialAyah,
                                            mode = SurahReadingMode.VERSE_BY_VERSE,
                                            autoPlayAudio = false
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_verse_read")
                                ) {
                                    Text("قراءة آية بآية", fontFamily = CairoArabicFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingSurahSelection = null }) {
                    Text("إلغاء", fontFamily = CairoArabicFamily)
                }
            }
        )
    }
}

@Composable
fun SurahItemCard(
    surah: SurahMeta,
    isDownloaded: Boolean,
    downloadedRecitersCount: Int,
    downloadState: com.example.data.model.SurahDownloadState?,
    isMultiDownloading: Boolean,
    multiProgress: Float,
    onDownloadClick: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("surah_item_${surah.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Surah Number
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${surah.id}",
                            fontFamily = CairoArabicFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = surah.name,
                            fontFamily = CairoArabicFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isDownloaded || downloadedRecitersCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (downloadedRecitersCount > 1) "$downloadedRecitersCount قراء ✓" else "بدون إنترنت ✓",
                                    fontFamily = CairoArabicFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${surah.nameEn} • ${surah.verses} آية • ${surah.typeAr}",
                        fontFamily = CairoArabicFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Download Status Action
            Box(
                modifier = Modifier.padding(start = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isMultiDownloading -> {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { multiProgress },
                                modifier = Modifier.size(36.dp),
                                color = MaterialTheme.colorScheme.secondary,
                                strokeWidth = 3.dp
                            )
                            IconButton(
                                onClick = onDownloadClick,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "إلغاء التحميل",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    downloadState?.status == DownloadStatus.DOWNLOADING -> {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { downloadState.progress },
                                modifier = Modifier.size(36.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp
                            )
                            IconButton(
                                onClick = onDownloadClick,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "إلغاء التحميل",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    isDownloaded || downloadedRecitersCount > 0 -> {
                        IconButton(
                            onClick = onDownloadClick,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "خيارات التحميل",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    downloadState?.status == DownloadStatus.FAILED -> {
                        IconButton(
                            onClick = onDownloadClick,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Replay,
                                contentDescription = "إعادة المحاولة",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    else -> {
                        IconButton(
                            onClick = onDownloadClick,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = "خيارات تحميل السورة",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
