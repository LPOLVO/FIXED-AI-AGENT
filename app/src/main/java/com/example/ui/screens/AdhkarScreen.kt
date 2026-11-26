package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.data.model.DhikrItem
import com.example.ui.MainViewModel
import com.example.ui.theme.AmiriQuranFamily
import com.example.ui.theme.CairoArabicFamily
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.EmeraldGreenPrimary
import com.example.ui.theme.IslamicGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhkarScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
    val categories = remember { viewModel.adhkarRepo.getCategories() }
    val selectedCategory by viewModel.selectedAdhkarCategory.collectAsState()
    val adhkarList by viewModel.adhkarList.collectAsState()
    val clipState by viewModel.clipPlayer.state.collectAsState()

    val isAdhkarAudioActive = clipState.scope == ClipAudioScope.ADHKAR && clipState.currentItemId != null

    BackHandler {
        viewModel.navigateBack()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("adhkar_screen")
    ) {
        // Categories Horizontal Bar
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { (catKey, catTitle) ->
                val isSelected = selectedCategory == catKey
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.selectAdhkarCategory(catKey) },
                    label = {
                        Text(
                            text = catTitle,
                            fontFamily = CairoArabicFamily,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldGreenPrimary,
                        selectedLabelColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        // Sequential Audio Player Header (Sheikh Hamad Al-Duraihem)
        val hasAdhkarAudio = remember(adhkarList) { adhkarList.any { !it.audioUrl.isNullOrBlank() } }
        if (hasAdhkarAudio) {
            Surface(
                color = if (isAdhkarAudioActive) EmeraldGreenDark else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("adhkar_sequential_bar")
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAdhkarAudioActive) {
                                    clipState.currentTitle
                                } else {
                                    "تشغيل أذكار القسم بتسلسل (${adhkarList.size})"
                                },
                                fontFamily = CairoArabicFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isAdhkarAudioActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "بصوت الشيخ حمد الدريهم" + if (isAdhkarAudioActive && clipState.totalCount > 1) {
                                    " • ${clipState.currentIndex + 1} / ${clipState.totalCount}"
                                } else "",
                                fontFamily = CairoArabicFamily,
                                fontSize = 11.sp,
                                color = if (isAdhkarAudioActive) IslamicGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isAdhkarAudioActive) {
                                if (clipState.isQueueMode) {
                                    IconButton(
                                        onClick = { viewModel.clipPlayer.playPrevious() },
                                        enabled = clipState.currentIndex > 0,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipNext,
                                            contentDescription = "الذكر السابق",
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
                                            contentDescription = "الذكر التالي",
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
                                    onClick = { viewModel.playAdhkarSequentially(0) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldGreenPrimary,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("adhkar_play_all_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "استماع متسلسل",
                                        fontFamily = CairoArabicFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    if (isAdhkarAudioActive && !clipState.errorMessage.isNullOrBlank()) {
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

        // Dhikr List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(
                items = adhkarList,
                key = { _, it -> it.id },
                contentType = { _, _ -> "dhikr" }
            ) { idx, item ->
                val isItemPlaying = isAdhkarAudioActive &&
                    clipState.currentItemId == "dhikr_${item.id}" &&
                    (clipState.isPlaying || clipState.isLoading)

                DhikrCard(
                    orderIndex = idx + 1,
                    item = item,
                    isAudioPlaying = isItemPlaying,
                    isAudioLoading = isItemPlaying && clipState.isLoading,
                    onPlayAudio = { viewModel.playDhikrSingle(item) },
                    onTap = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            vibrator?.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
                        } else {
                            @Suppress("DEPRECATION")
                            vibrator?.vibrate(30)
                        }
                        viewModel.incrementDhikrCount(item)
                    },
                    onReset = {
                        viewModel.resetDhikrCount(item)
                    },
                    onCopy = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Dhikr", item.arabic)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "تم نسخ الذكر", Toast.LENGTH_SHORT).show()
                    },
                    onShare = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${item.arabic}\n${item.translation}\nتطبيق نور القرآن")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "مشاركة الذكر"))
                    }
                )
            }
        }
    }
}

@Composable
fun DhikrCard(
    orderIndex: Int,
    item: DhikrItem,
    isAudioPlaying: Boolean,
    isAudioLoading: Boolean,
    onPlayAudio: () -> Unit,
    onTap: () -> Unit,
    onReset: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val isDone = item.currentCount >= item.repetitions

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_item_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        border = if (isAudioPlaying) BorderStroke(1.5.dp, EmeraldGreenPrimary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val badgeText = when {
                isDone -> "اكتمل الذكر ✓"
                item.repetitions == 1 -> "التكرار: مرة واحدة"
                item.repetitions == 2 -> "التكرار: مرتان"
                item.repetitions in 3..10 -> "التكرار: ${item.repetitions} مرات"
                else -> "التكرار: ${item.repetitions} مرة"
            }

            // Header with sequence order, target repetitions & actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "#$orderIndex",
                            fontFamily = CairoArabicFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDone) EmeraldGreenPrimary else MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = badgeText,
                            fontFamily = CairoArabicFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDone) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!item.audioUrl.isNullOrBlank()) {
                        IconButton(
                            onClick = onPlayAudio,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dhikr_audio_button_${item.id}")
                        ) {
                            if (isAudioLoading) {
                                CircularProgressIndicator(
                                    color = EmeraldGreenPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (isAudioPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                    contentDescription = if (isAudioPlaying) "إيقاف الصوت" else "استماع بصوت ${item.reciterName}",
                                    tint = EmeraldGreenPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "نسخ",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "مشاركة",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (item.currentCount > 0) {
                        IconButton(onClick = onReset, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "تصفير",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (item.title.isNotBlank()) {
                Text(
                    text = item.title,
                    fontFamily = CairoArabicFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Arabic text
            Text(
                text = item.arabic,
                fontFamily = AmiriQuranFamily,
                fontSize = 20.sp,
                lineHeight = 32.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth()
            )

            if (item.translation.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.translation,
                    fontFamily = CairoArabicFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Left,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tap Button
            Button(
                onClick = onTap,
                enabled = !isDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("dhikr_tap_button_${item.id}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldGreenPrimary,
                    contentColor = Color.White,
                    disabledContainerColor = EmeraldGreenPrimary.copy(alpha = 0.6f),
                    disabledContentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isDone) {
                            "اكتمل (${item.currentCount} من ${item.repetitions})"
                        } else {
                            "اضغط للتسبيح • ${item.currentCount} من ${item.repetitions}"
                        },
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}
