package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SurahReadingMode
import com.example.ui.MainViewModel
import com.example.ui.navigation.Screen
import com.example.ui.screens.*
import com.example.ui.theme.CairoArabicFamily
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.EmeraldGreenPrimary
import com.example.ui.theme.IslamicGold
import com.example.ui.theme.NoorAlQuranTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            NoorAlQuranTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val hasCompletedOnboarding by viewModel.hasCompletedOnboarding.collectAsState()
                    val isReplayingOnboarding by viewModel.isReplayingOnboarding.collectAsState()

                    when {
                        hasCompletedOnboarding == null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.app_logo),
                                    contentDescription = "نور القرآن",
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                )
                            }
                        }
                        hasCompletedOnboarding == false || isReplayingOnboarding -> {
                            OnboardingScreen(
                                isReplay = isReplayingOnboarding,
                                onComplete = { viewModel.completeOnboarding() },
                                onDismissReplay = { viewModel.dismissReplayedOnboarding() }
                            )
                        }
                        else -> {
                            val screenStack by viewModel.screenStack.collectAsState()
                            val currentScreen = screenStack.lastOrNull() ?: Screen.Home

                            BackHandler(enabled = screenStack.size > 1) {
                                viewModel.navigateBack()
                            }

                            val isTopLevel = currentScreen is Screen.Home ||
                                currentScreen is Screen.QuranList ||
                                currentScreen is Screen.Adhkar ||
                                currentScreen is Screen.PrayerTimes ||
                                currentScreen is Screen.Qibla

                            Scaffold(
                                contentWindowInsets = WindowInsets.safeDrawing,
                                topBar = {
                                    if (currentScreen !is Screen.Home && currentScreen !is Screen.QuranReader &&
                                        currentScreen !is Screen.HadithSections && currentScreen !is Screen.HadithReader
                                    ) {
                                TopAppBar(
                                    title = {
                                        Text(
                                            text = getScreenTitle(currentScreen),
                                            fontFamily = CairoArabicFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        )
                                    },
                                    navigationIcon = {
                                        if (screenStack.size > 1) {
                                            IconButton(
                                                onClick = { viewModel.navigateBack() },
                                                modifier = Modifier.testTag("app_bar_back_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                    contentDescription = "رجوع"
                                                )
                                            }
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                )
                            }
                        },
                        bottomBar = {
                            Column {
                                GlobalMiniPlayerSlot(
                                    viewModel = viewModel,
                                    isReaderScreen = currentScreen is Screen.QuranReader
                                )

                                if (isTopLevel) {
                                    val navColors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 6.dp,
                                        modifier = Modifier.testTag("bottom_nav_bar")
                                    ) {
                                        NavigationBarItem(
                                            selected = currentScreen is Screen.Home,
                                            onClick = { viewModel.navigateTo(Screen.Home) },
                                            icon = { Icon(Icons.Default.Home, contentDescription = "الرئيسية") },
                                            label = { Text("الرئيسية", fontFamily = CairoArabicFamily, fontSize = 11.sp) },
                                            colors = navColors,
                                            modifier = Modifier.testTag("nav_home")
                                        )
                                        NavigationBarItem(
                                            selected = currentScreen is Screen.QuranList,
                                            onClick = { viewModel.navigateTo(Screen.QuranList) },
                                            icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "المصحف") },
                                            label = { Text("المصحف", fontFamily = CairoArabicFamily, fontSize = 11.sp) },
                                            colors = navColors,
                                            modifier = Modifier.testTag("nav_quran")
                                        )
                                        NavigationBarItem(
                                            selected = currentScreen is Screen.Adhkar,
                                            onClick = { viewModel.navigateTo(Screen.Adhkar) },
                                            icon = { Icon(Icons.Default.FavoriteBorder, contentDescription = "الأذكار") },
                                            label = { Text("الأذكار", fontFamily = CairoArabicFamily, fontSize = 11.sp) },
                                            colors = navColors,
                                            modifier = Modifier.testTag("nav_adhkar")
                                        )
                                        NavigationBarItem(
                                            selected = currentScreen is Screen.PrayerTimes,
                                            onClick = { viewModel.navigateTo(Screen.PrayerTimes) },
                                            icon = { Icon(Icons.Default.AccessTime, contentDescription = "الصلاة") },
                                            label = { Text("الصلاة", fontFamily = CairoArabicFamily, fontSize = 11.sp) },
                                            colors = navColors,
                                            modifier = Modifier.testTag("nav_prayer")
                                        )
                                        NavigationBarItem(
                                            selected = currentScreen is Screen.Qibla,
                                            onClick = { viewModel.navigateTo(Screen.Qibla) },
                                            icon = { Icon(Icons.Default.Explore, contentDescription = "القبلة") },
                                            label = { Text("القبلة", fontFamily = CairoArabicFamily, fontSize = 11.sp) },
                                            colors = navColors,
                                            modifier = Modifier.testTag("nav_qibla")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            AnimatedContent(
                                targetState = currentScreen,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "screen_transition"
                            ) { screen ->
                                when (screen) {
                                    is Screen.Home -> HomeScreen(viewModel = viewModel)
                                    is Screen.QuranList -> QuranScreen(viewModel = viewModel)
                                    is Screen.QuranReader -> QuranReaderScreen(
                                        surahId = screen.surahId,
                                        viewModel = viewModel
                                    )
                                    is Screen.Adhkar -> AdhkarScreen(viewModel = viewModel)
                                    is Screen.Tasbih -> TasbihScreen(viewModel = viewModel)
                                    is Screen.PrayerTimes -> PrayerTimesScreen(viewModel = viewModel)
                                    is Screen.Qibla -> QiblaScreen(viewModel = viewModel)
                                    is Screen.NamesOfAllah -> NamesScreen(viewModel = viewModel)
                                    is Screen.HadithList -> HadithListScreen(viewModel = viewModel)
                                    is Screen.HadithSections -> HadithSectionsScreen(
                                        collectionId = screen.collectionId,
                                        collectionName = screen.collectionName,
                                        viewModel = viewModel
                                    )
                                    is Screen.HadithReader -> HadithReaderScreen(
                                        collectionId = screen.collectionId,
                                        sectionId = screen.sectionId,
                                        sectionName = screen.sectionName,
                                        viewModel = viewModel
                                    )
                                    is Screen.Calendar -> CalendarScreen(viewModel = viewModel)
                                    is Screen.Downloads -> DownloadsScreen(viewModel = viewModel)
                                    is Screen.IslamicAssistant -> IslamicAssistantScreen(viewModel = viewModel)
                                    is Screen.Settings -> SettingsScreen(viewModel = viewModel)
                                }
                            }
                        }
                    }
                        }
                    }
                }
            }
        }
    }

    private fun getScreenTitle(screen: Screen): String = when (screen) {
        is Screen.Home -> "نور القرآن"
        is Screen.QuranList -> "المصحف الشريف"
        is Screen.QuranReader -> "قراءة السورة"
        is Screen.Adhkar -> "أذكار المسلم"
        is Screen.Tasbih -> "مسبحة إلكترونية"
        is Screen.PrayerTimes -> "مواقيت الصلاة"
        is Screen.Qibla -> "اتجاه القبلة"
        is Screen.NamesOfAllah -> "أسماء الله الحسنى"
        is Screen.HadithList -> "موسوعة الحديث الشريف"
        is Screen.HadithSections -> screen.collectionName
        is Screen.HadithReader -> screen.sectionName
        is Screen.Calendar -> "التقويم الهجري"
        is Screen.Downloads -> "التنزيلات والاستماع دون إنترنت"
        is Screen.IslamicAssistant -> "المساعد الإسلامي الذكي"
        is Screen.Settings -> "الإعدادات"
    }
}

@Composable
private fun GlobalMiniPlayerSlot(
    viewModel: MainViewModel,
    isReaderScreen: Boolean
) {
    if (isReaderScreen) return

    val audioState by viewModel.audioPlayer.audioState.collectAsState()
    val activeSurahId = audioState.currentSurahId ?: return
    val shouldShow = audioState.isPlaying ||
        audioState.isLoading ||
        audioState.currentAyahNumber != null ||
        audioState.mode == SurahReadingMode.CONTINUOUS

    if (!shouldShow) return

    val surahName = viewModel.quranRepo.getSurahMeta(activeSurahId)?.name ?: "سورة"
    val modeSubtitle = when {
        audioState.mode == SurahReadingMode.CONTINUOUS -> "قراءة متواصلة"
        audioState.currentAyahNumber == 0 -> "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
        else -> "الآية ${audioState.currentAyahNumber ?: 1}"
    }

    Surface(
        color = EmeraldGreenDark,
        tonalElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { viewModel.openSurahReader(activeSurahId) }
            .testTag("global_mini_player")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = IslamicGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "سورة $surahName",
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = modeSubtitle,
                        fontFamily = CairoArabicFamily,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.audioPlayer.togglePlayPause() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mini_player_play_pause")
                ) {
                    if (audioState.isLoading) {
                        CircularProgressIndicator(
                            color = IslamicGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (audioState.isPlaying) "إيقاف مؤقت" else "تشغيل",
                            tint = IslamicGold
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.audioPlayer.stop() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mini_player_stop")
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = "إيقاف التلاوة",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
