package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ClipAudioScope
import com.example.data.model.NameOfAllah
import com.example.ui.MainViewModel
import com.example.ui.theme.AmiriQuranFamily
import com.example.ui.theme.CairoArabicFamily
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.EmeraldGreenPrimary
import com.example.ui.theme.IslamicGold

@Composable
fun NamesScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val names by viewModel.namesList.collectAsState()
    val searchQuery by viewModel.namesSearchQuery.collectAsState()
    val clipState by viewModel.clipPlayer.state.collectAsState()
    var selectedName by remember { mutableStateOf<NameOfAllah?>(null) }

    val isNamesAudioActive = clipState.scope == ClipAudioScope.NAMES && clipState.currentItemId != null

    BackHandler {
        viewModel.navigateBack()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("names_screen")
    ) {
        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.searchNames(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("names_search_field"),
            placeholder = {
                Text(
                    text = "ابحث في أسماء الله الحسنى أو معانيها...",
                    fontFamily = CairoArabicFamily,
                    fontSize = 13.sp
                )
            },
            leadingIcon = {
                Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.searchNames("") }) {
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

        // Sequential Audio Player Header for 99 Names
        val hasNamesAudio = remember(names) { names.any { !it.audioUrl.isNullOrBlank() } }
        if (hasNamesAudio) {
            Surface(
                color = if (isNamesAudioActive) EmeraldGreenDark else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("names_sequential_bar")
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isNamesAudioActive) {
                                    clipState.currentTitle
                                } else {
                                    "تلاوة أسماء الله الحسنى بتسلسل"
                                },
                                fontFamily = CairoArabicFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isNamesAudioActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isNamesAudioActive && clipState.totalCount > 1) {
                                    "${clipState.currentSubtitle} • ${clipState.currentIndex + 1} / ${clipState.totalCount}"
                                } else {
                                    "استماع صوتي حقيقي لـ ${names.size} اسماً"
                                },
                                fontFamily = CairoArabicFamily,
                                fontSize = 11.sp,
                                color = if (isNamesAudioActive) IslamicGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isNamesAudioActive) {
                                if (clipState.isQueueMode) {
                                    IconButton(
                                        onClick = { viewModel.clipPlayer.playPrevious() },
                                        enabled = clipState.currentIndex > 0,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipNext,
                                            contentDescription = "الاسم السابق",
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
                                            contentDescription = "الاسم التالي",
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
                                    onClick = { viewModel.playNamesSequentially(0) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldGreenPrimary,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("names_play_all_button")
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

                    if (isNamesAudioActive && !clipState.errorMessage.isNullOrBlank()) {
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

        // 2-column grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(names, key = { it.number }, contentType = { "name" }) { name ->
                val isItemPlaying = isNamesAudioActive &&
                    clipState.currentItemId == "name_${name.number}" &&
                    (clipState.isPlaying || clipState.isLoading)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedName = name }
                        .testTag("name_card_${name.number}"),
                    shape = RoundedCornerShape(16.dp),
                    border = if (isItemPlaying) BorderStroke(1.5.dp, EmeraldGreenPrimary) else null,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${name.number}",
                                        fontFamily = CairoArabicFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }

                            if (!name.audioUrl.isNullOrBlank()) {
                                IconButton(
                                    onClick = { viewModel.playNameSingle(name) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("name_audio_button_${name.number}")
                                ) {
                                    if (isItemPlaying && clipState.isLoading) {
                                        CircularProgressIndicator(
                                            color = EmeraldGreenPrimary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isItemPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                            contentDescription = if (isItemPlaying) "إيقاف" else "استماع إلى ${name.arabic}",
                                            tint = EmeraldGreenPrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = name.arabic,
                            fontFamily = AmiriQuranFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = name.transliteration,
                            fontFamily = CairoArabicFamily,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = name.meaningEn,
                            fontFamily = CairoArabicFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    // Detail Dialog with Audio Play Button
    selectedName?.let { name ->
        val isDialogPlaying = isNamesAudioActive &&
            clipState.currentItemId == "name_${name.number}" &&
            (clipState.isPlaying || clipState.isLoading)

        AlertDialog(
            onDismissRequest = { selectedName = null },
            title = {
                Text(
                    text = name.arabic,
                    fontFamily = AmiriQuranFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "الاسم رقم ${name.number} من أسماء الله الحسنى",
                        fontFamily = CairoArabicFamily,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "النطق بالإنجليزية: ${name.transliteration}",
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "المعنى بالإنجليزية: ${name.meaningEn}",
                        fontFamily = CairoArabicFamily,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (!name.audioUrl.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { viewModel.playNameSingle(name) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldGreenPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isDialogPlaying) Icons.Default.Pause else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isDialogPlaying) "إيقاف التلاوة" else "استماع للنطق الصحيح",
                                fontFamily = CairoArabicFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedName = null }) {
                    Text("إغلاق", fontFamily = CairoArabicFamily)
                }
            }
        )
    }
}
