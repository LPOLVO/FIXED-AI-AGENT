package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.launch

data class OnboardingFeaturePage(
    val title: String,
    val badge: String,
    val description: String
)

private val onboardingPages = listOf(
    OnboardingFeaturePage(
        title = "القرآن الكريم",
        badge = "المصحف الشريف",
        description = "اقرأ القرآن الكريم كاملاً بالتشكيل العثماني واضحاً ومريحاً للعين، مع التفسير والترجمة الموثوقة، والبحث السريع، وحفظ علامات التلاوة، والوضع الليلي المريح للقراءة."
    ),
    OnboardingFeaturePage(
        title = "القراء والتلاوات",
        badge = "استماع وتنزيل",
        description = "استمع إلى تلاوات خاشعة بصوت 8 من كبار القراء، مع تلاوة آية بآية أو قراءة متواصلة للسورة، وإمكانية تحميل السور والاستماع إليها دون الحاجة إلى إنترنت."
    ),
    OnboardingFeaturePage(
        title = "أذكار المسلم",
        badge = "الذكر والتحصين",
        description = "حافظ على وردك اليومي من أذكار الصباح والمساء، وأذكار ما بعد الصلاة، وأذكار النوم والاستيقاظ، والأدعية المأثورة مع عدّاد تسبيح ذكي وتشغيل صوتي متسلسل."
    ),
    OnboardingFeaturePage(
        title = "مواقيت الصلاة",
        badge = "المواقيت والأذان",
        description = "تابع مواقيت الصلاة بدقة حسب موقعك أو مدينتك مع عدّ تنازلي مباشر للصلاة القادمة، وإشعارات الأذان والتنبيهات الروحانية القابلة للتخصيص."
    ),
    OnboardingFeaturePage(
        title = "اتجاه القبلة",
        badge = "البوصلة الذكية",
        description = "حدّد اتجاه القبلة الشريفة بدقة أينما كنت عبر بوصلة ذكية متجاوبة وسهلة القراءة."
    ),
    OnboardingFeaturePage(
        title = "موسوعة الحديث الشريف",
        badge = "الكتب السبعة المعتمدة",
        description = "تصفح آلاف الأحاديث النبوية الموثوقة من أمهات كتب السنة السبعة بأسماء عربية واضحة وتنظيم ميسّر حسب الكتب والأبواب."
    ),
    OnboardingFeaturePage(
        title = "أسماء الله الحسنى",
        badge = "٩٩ اسماً عظيماً",
        description = "تعرّف على أسماء الله الحسنى التسعة والتسعين ومعانيها الجليلة باللغة العربية مع نطق صوتي واضح يعينك على التدبر والحفظ."
    ),
    OnboardingFeaturePage(
        title = "المساعد الإسلامي الذكي",
        badge = "إرشاد وموثوقية",
        description = "اسأل المساعد الإسلامي الذكي عن معاني الآيات والأذكار والأحاديث والعبادات، وتفاعل معه بالكتابة أو الصوت ليمنحك إجابات موثوقة وسريعة."
    ),
    OnboardingFeaturePage(
        title = "ابدأ رحلتك مع نور القرآن",
        badge = "انطلاق مبارك",
        description = "كل ما تحتاجه في عبادتك اليومية بين يديك الآن. اجعل الذكر وتلاوة القرآن رفيقك في كل حين."
    )
)

@Composable
fun OnboardingScreen(
    isReplay: Boolean,
    onComplete: () -> Unit,
    onDismissReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFeaturePages by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()
    val isDark = true

    val handleFinish = {
        if (isReplay) onDismissReplay() else onComplete()
    }

    BackHandler {
        if (showFeaturePages) {
            if (pagerState.currentPage > 0) {
                scope.launch {
                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                }
            } else {
                showFeaturePages = false
            }
        } else if (isReplay) {
            onDismissReplay()
        }
    }

    val backgroundBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(DarkBackground, EmeraldGreenDeep, DarkSurface)
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(WarmCreamBackground, WarmCreamSurfaceVariant, WarmCreamBackground)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("onboarding_screen")
    ) {
        AnimatedContent(
            targetState = showFeaturePages,
            transitionSpec = {
                fadeIn(tween(320)) togetherWith fadeOut(tween(240))
            },
            label = "onboarding_stage_transition"
        ) { inPager ->
            if (!inPager) {
                OnboardingWelcomeHero(
                    isDark = isDark,
                    onStartJourney = { showFeaturePages = true },
                    onSkip = handleFinish
                )
            } else {
                OnboardingPagerContent(
                    isDark = isDark,
                    pagerState = pagerState,
                    onSkip = handleFinish,
                    onPrevious = {
                        if (pagerState.currentPage > 0) {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        }
                    },
                    onNext = {
                        if (pagerState.currentPage + 1 < onboardingPages.size) {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            handleFinish()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun OnboardingWelcomeHero(
    isDark: Boolean,
    onStartJourney: () -> Unit,
    onSkip: () -> Unit
) {
    val goldColor = if (isDark) IslamicGoldLight else IslamicGoldDark

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Pinned Top Skip Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onSkip,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_skip")
            ) {
                Text(
                    text = "تخطي",
                    fontFamily = CairoArabicFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            WelcomeIslamicEmblem()

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "نور القرآن",
                fontFamily = AmiriQuranFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Noor Al-Qur'an",
                fontFamily = CairoArabicFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                letterSpacing = 1.2.sp,
                color = goldColor
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, goldColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "السَّلامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ",
                    fontFamily = AmiriQuranFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "مرحباً بك في نور القرآن",
                fontFamily = CairoArabicFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "رفيقك الإسلامي المتكامل، يجمع لك القرآن الكريم والأذكار ومواقيت الصلاة وكل ما تحتاجه في رحلتك الإيمانية، في تطبيق واحد.",
                fontFamily = CairoArabicFamily,
                fontSize = 15.sp,
                lineHeight = 25.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 500.dp)
            )
        }

        // Pinned Bottom Primary CTA Button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .padding(top = 10.dp, bottom = 6.dp)
        ) {
            Button(
                onClick = onStartJourney,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldGreenPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_start_journey")
            ) {
                Text(
                    text = "ابدأ رحلتك",
                    fontFamily = CairoArabicFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun OnboardingPagerContent(
    isDark: Boolean,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onSkip: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val currentPage = pagerState.currentPage
    val isLastPage = currentPage == onboardingPages.lastIndex
    val goldColor = if (isDark) IslamicGoldLight else IslamicGoldDark

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header: Step Badge + Skip Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Text(
                    text = "${currentPage + 1} / ${onboardingPages.size}",
                    fontFamily = CairoArabicFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            if (!isLastPage) {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_pager_skip")
                ) {
                    Text(
                        text = "تخطي",
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(48.dp))
            }
        }

        // Swipeable Feature Cards
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("onboarding_horizontal_pager")
        ) { pageIndex ->
            val page = onboardingPages[pageIndex]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                OnboardingFeatureIllustration(pageIndex = pageIndex)

                Spacer(modifier = Modifier.height(22.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = goldColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, goldColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = page.badge,
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = goldColor,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = page.title,
                    fontFamily = AmiriQuranFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    ),
                    border = BorderStroke(1.dp, goldColor.copy(alpha = 0.22f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.widthIn(max = 520.dp)
                ) {
                    Text(
                        text = page.description,
                        fontFamily = CairoArabicFamily,
                        fontSize = 15.sp,
                        lineHeight = 27.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                    )
                }
            }
        }

        // Animated Page Indicators
        Row(
            modifier = Modifier
                .padding(vertical = 14.dp)
                .testTag("onboarding_indicators"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(onboardingPages.size) { index ->
                val isSelected = index == currentPage
                val pillWidth by animateDpAsState(
                    targetValue = if (isSelected) 24.dp else 8.dp,
                    animationSpec = tween(220),
                    label = "dot_width"
                )
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(pillWidth)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) {
                                goldColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                            }
                        )
                )
            }
        }

        // Navigation Buttons Row: Previous (hidden on page 1) + Next / Finish
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentPage > 0) {
                OutlinedButton(
                    onClick = onPrevious,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(52.dp)
                        .testTag("onboarding_prev")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "السابق",
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Button(
                onClick = onNext,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldGreenPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1.3f)
                    .height(52.dp)
                    .testTag(if (isLastPage) "onboarding_finish" else "onboarding_next")
            ) {
                Text(
                    text = if (isLastPage) "ابدأ استخدام التطبيق" else "التالي",
                    fontFamily = CairoArabicFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                if (!isLastPage) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
