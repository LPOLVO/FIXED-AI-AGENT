package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ClipAudioScope
import com.example.ui.MainViewModel
import com.example.ui.theme.AmiriQuranFamily
import com.example.ui.theme.CairoArabicFamily
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.EmeraldGreenPrimary
import com.example.ui.theme.IslamicGold

@Composable
fun HadithListScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val collections by viewModel.hadithCollections.collectAsState()
    val bookmarks by viewModel.hadithBookmarks.collectAsState()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showBookmarksTab by rememberSaveable { mutableStateOf(false) }

    val filteredCollections = remember(collections, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) collections
        else collections.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.author.contains(q, ignoreCase = true)
        }
    }

    BackHandler {
        if (showBookmarksTab) {
            showBookmarksTab = false
        } else {
            viewModel.navigateBack()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("hadith_list_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "موسوعة كتب الحديث الشريف",
                    fontFamily = CairoArabicFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !showBookmarksTab,
                        onClick = { showBookmarksTab = false },
                        label = {
                            Text(
                                text = "كتب السنة السبعة",
                                fontFamily = CairoArabicFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        },
                        modifier = Modifier.testTag("hadith_tab_books")
                    )
                    FilterChip(
                        selected = showBookmarksTab,
                        onClick = { showBookmarksTab = true },
                        label = {
                            Text(
                                text = "المحفوظة (${bookmarks.size})",
                                fontFamily = CairoArabicFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("hadith_tab_bookmarks")
                    )
                }

                if (!showBookmarksTab) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "ابحث عن كتاب حديث أو إمام...",
                                fontFamily = CairoArabicFamily,
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = "مسح البحث")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hadith_collection_search")
                    )
                }
            }
        }

        if (!showBookmarksTab) {
            items(filteredCollections, key = { it.id }) { col ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.openHadithCollection(col.id, col.name)
                        }
                        .testTag("hadith_col_${col.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.LibraryBooks,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = col.name,
                                    fontFamily = CairoArabicFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${col.author} • ${col.count} حديثاً",
                                    fontFamily = CairoArabicFamily,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!col.reciterName.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = EmeraldGreenPrimary.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Headphones,
                                                contentDescription = null,
                                                tint = EmeraldGreenPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "صوت حقيقي: ${col.reciterName}",
                                                fontFamily = CairoArabicFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.sp,
                                                color = EmeraldGreenPrimary
                                            )
                                        }
                                    }
                                }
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
        } else if (bookmarks.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "لا توجد أحاديث محفوظة بعد",
                            fontFamily = CairoArabicFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "اضغط على أيقونة الحفظ داخل أي حديث لإضافته إلى مفضلتك والرجوع إليه سريعاً.",
                            fontFamily = CairoArabicFamily,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = bookmarks,
                key = { idx, item -> "${item.collectionId}_${item.sectionId}_${item.hadithNumber}_$idx" }
            ) { _, saved ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${saved.sectionName} • حديث ${saved.hadithNumber}",
                                    fontFamily = CairoArabicFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Hadith", saved.text))
                                        Toast.makeText(context, "تم نسخ الحديث الشريف", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "نسخ",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.toggleHadithBookmark(
                                            collectionId = saved.collectionId,
                                            sectionId = saved.sectionId,
                                            sectionName = saved.sectionName,
                                            hadith = com.example.data.model.HadithItem(
                                                hadithNumber = saved.hadithNumber,
                                                text = saved.text,
                                                grade = saved.grade
                                            )
                                        )
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = "إزالة من المحفوظة",
                                        tint = IslamicGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = saved.text,
                            fontFamily = AmiriQuranFamily,
                            fontSize = 17.sp,
                            lineHeight = 29.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithSectionsScreen(
    collectionId: String,
    collectionName: String,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val sections by viewModel.currentHadithSections.collectAsState()
    val isLoading by viewModel.isHadithsLoading.collectAsState()
    var searchQuery by rememberSaveable(collectionId) { mutableStateOf("") }

    val filteredSections = remember(sections, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) sections
        else sections.filter {
            it.nameAr.contains(q, ignoreCase = true) ||
                it.descriptionAr.contains(q, ignoreCase = true) ||
                it.id == q
        }
    }

    BackHandler {
        viewModel.navigateBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = collectionName,
                            fontFamily = CairoArabicFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        if (sections.isNotEmpty()) {
                            Text(
                                text = "${sections.size} كتاباً وباباً",
                                fontFamily = CairoArabicFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBack() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .testTag("hadith_sections_screen")
        ) {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (sections.size > 4) {
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        text = "ابحث في أبواب وكتب $collectionName...",
                                        fontFamily = CairoArabicFamily,
                                        fontSize = 13.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.Search, contentDescription = null)
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(imageVector = Icons.Default.Close, contentDescription = "مسح البحث")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp)
                                    .testTag("hadith_sections_search")
                            )
                        }
                    }

                    items(filteredSections, key = { it.id }) { sec ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.openHadithReader(collectionId, sec.id, sec.nameAr)
                                }
                                .testTag("hadith_sec_${sec.id}"),
                            shape = RoundedCornerShape(15.dp),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.defaultMinSize(minWidth = 38.dp, minHeight = 38.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = if (sec.id == "all") "★" else sec.id,
                                                fontFamily = CairoArabicFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sec.nameAr,
                                            fontFamily = CairoArabicFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (sec.descriptionAr.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = sec.descriptionAr,
                                                fontFamily = CairoArabicFamily,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else if (sec.hadithCount != null && sec.hadithCount > 0) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${sec.hadithCount} حديثاً",
                                                fontFamily = CairoArabicFamily,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Icon(
                                    imageVector = Icons.Default.ArrowBackIosNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithReaderScreen(
    collectionId: String,
    sectionId: String,
    sectionName: String,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hadiths by viewModel.currentHadiths.collectAsState()
    val bookmarks by viewModel.hadithBookmarks.collectAsState()
    val isLoading by viewModel.isHadithsLoading.collectAsState()
    val clipState by viewModel.clipPlayer.state.collectAsState()
    var searchQuery by rememberSaveable(collectionId, sectionId) { mutableStateOf("") }

    val filteredHadiths = remember(hadiths, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) hadiths
        else hadiths.filter {
            it.text.contains(q, ignoreCase = true) ||
                it.title.contains(q, ignoreCase = true) ||
                it.hadithNumber.contains(q)
        }
    }

    val bookmarkedNumbers = remember(bookmarks, collectionId, sectionId) {
        bookmarks
            .filter { it.collectionId == collectionId && it.sectionId == sectionId }
            .map { it.hadithNumber }
            .toSet()
    }

    val isNawawi = collectionId == "ara-nawawi"
    val isHadithAudioActive = isNawawi &&
        clipState.scope == ClipAudioScope.HADITH_NAWAWI &&
        clipState.currentItemId != null

    BackHandler {
        viewModel.navigateBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = sectionName,
                            fontFamily = CairoArabicFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isLoading && hadiths.isNotEmpty()) {
                            Text(
                                text = "${hadiths.size} حديثاً",
                                fontFamily = CairoArabicFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBack() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .testTag("hadith_reader_screen")
        ) {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Search bar within the chapter
                    if (hadiths.size > 3) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "ابحث في متن أو رقم الحديث...",
                                    fontFamily = CairoArabicFamily,
                                    fontSize = 13.sp
                                )
                            },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(imageVector = Icons.Default.Close, contentDescription = "مسح البحث")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("hadith_reader_search")
                        )
                    }

                    // Audio banner strictly ONLY for الأربعون النووية (authentic human audio: الشيخ أحمد النفيس)
                    if (isNawawi && hadiths.any { !it.audioUrl.isNullOrBlank() }) {
                        Surface(
                            color = if (isHadithAudioActive) EmeraldGreenDark else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("nawawi_sequential_audio_bar")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isHadithAudioActive) {
                                                clipState.currentTitle
                                            } else {
                                                "استماع متسلسل للأربعين النووية"
                                            },
                                            fontFamily = CairoArabicFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isHadithAudioActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "بصوت الشيخ أحمد النفيس" + if (isHadithAudioActive && clipState.totalCount > 1) {
                                                " • ${clipState.currentIndex + 1} / ${clipState.totalCount}"
                                            } else "",
                                            fontFamily = CairoArabicFamily,
                                            fontSize = 11.sp,
                                            color = if (isHadithAudioActive) IslamicGold else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isHadithAudioActive) {
                                            if (clipState.isQueueMode) {
                                                IconButton(
                                                    onClick = { viewModel.clipPlayer.playPrevious() },
                                                    enabled = clipState.currentIndex > 0,
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.SkipNext,
                                                        contentDescription = "الحديث السابق",
                                                        tint = Color.White
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { viewModel.clipPlayer.togglePlayPause() },
                                                modifier = Modifier.size(44.dp)
                                            ) {
                                                if (clipState.isLoading) {
                                                    CircularProgressIndicator(
                                                        color = IslamicGold,
                                                        strokeWidth = 2.dp,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = if (clipState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                        contentDescription = if (clipState.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                                        tint = IslamicGold
                                                    )
                                                }
                                            }
                                            if (clipState.isQueueMode) {
                                                IconButton(
                                                    onClick = { viewModel.clipPlayer.playNext() },
                                                    enabled = clipState.currentIndex + 1 < clipState.totalCount,
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.SkipPrevious,
                                                        contentDescription = "الحديث التالي",
                                                        tint = Color.White
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { viewModel.clipPlayer.stop() },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Stop,
                                                    contentDescription = "إيقاف",
                                                    tint = Color.White
                                                )
                                            }
                                        } else {
                                            Button(
                                                onClick = { viewModel.playNawawiSequentially(0) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = EmeraldGreenPrimary,
                                                    contentColor = Color.White
                                                ),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.testTag("nawawi_play_all_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                    tint = Color.White
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "تشغيل الكل",
                                                    fontFamily = CairoArabicFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }

                                if (isHadithAudioActive && !clipState.errorMessage.isNullOrBlank()) {
                                    Text(
                                        text = clipState.errorMessage!!,
                                        fontFamily = CairoArabicFamily,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(
                            items = filteredHadiths,
                            key = { idx, it -> "${it.hadithNumber}_$idx" },
                            contentType = { _, _ -> "hadith" }
                        ) { _, hadith ->
                            val isItemPlaying = isHadithAudioActive &&
                                clipState.currentItemId == "hadith_nawawi_${hadith.hadithNumber}" &&
                                (clipState.isPlaying || clipState.isLoading)
                            val isSaved = bookmarkedNumbers.contains(hadith.hadithNumber)

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hadith_item_${hadith.hadithNumber}"),
                                shape = RoundedCornerShape(18.dp),
                                border = if (isItemPlaying) BorderStroke(1.5.dp, EmeraldGreenPrimary) else null,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "حديث رقم ${hadith.hadithNumber} • ${hadith.grade}",
                                                fontFamily = CairoArabicFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isNawawi && !hadith.audioUrl.isNullOrBlank()) {
                                                IconButton(
                                                    onClick = { viewModel.playHadithSingle(hadith, collectionId) },
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .testTag("hadith_audio_button_${hadith.hadithNumber}")
                                                ) {
                                                    if (isItemPlaying && clipState.isLoading) {
                                                        CircularProgressIndicator(
                                                            color = EmeraldGreenPrimary,
                                                            strokeWidth = 2.dp,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = if (isItemPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                                            contentDescription = if (isItemPlaying) "إيقاف" else "استماع بصوت الشيخ أحمد النفيس",
                                                            tint = EmeraldGreenPrimary,
                                                            modifier = Modifier.size(26.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            IconButton(
                                                onClick = {
                                                    viewModel.toggleHadithBookmark(
                                                        collectionId = collectionId,
                                                        sectionId = sectionId,
                                                        sectionName = sectionName,
                                                        hadith = hadith
                                                    )
                                                },
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .testTag("hadith_bookmark_${hadith.hadithNumber}")
                                            ) {
                                                Icon(
                                                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                    contentDescription = if (isSaved) "إزالة من المحفوظة" else "حفظ الحديث",
                                                    tint = if (isSaved) IslamicGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }

                                            IconButton(
                                                onClick = {
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    val clip = ClipData.newPlainText("Hadith", hadith.text)
                                                    clipboard.setPrimaryClip(clip)
                                                    Toast.makeText(context, "تم نسخ الحديث الشريف", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ContentCopy,
                                                    contentDescription = "نسخ",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }

                                            IconButton(
                                                onClick = {
                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_TEXT, "${hadith.text}\n[حديث رقم ${hadith.hadithNumber} - ${hadith.grade}]\nتطبيق نور القرآن")
                                                    }
                                                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة الحديث"))
                                                },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Share,
                                                    contentDescription = "مشاركة",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (hadith.title.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = hadith.title,
                                            fontFamily = CairoArabicFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = hadith.text,
                                        fontFamily = AmiriQuranFamily,
                                        fontSize = 18.sp,
                                        lineHeight = 31.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth()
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
