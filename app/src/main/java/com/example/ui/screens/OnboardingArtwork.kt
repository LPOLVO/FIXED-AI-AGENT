package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmiriQuranFamily
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.EmeraldGreenPrimary
import com.example.ui.theme.IslamicGold
import com.example.ui.theme.IslamicGoldLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WelcomeIslamicEmblem(modifier: Modifier = Modifier) {
    val goldColor = IslamicGoldLight
    val emeraldGlow = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier.size(196.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension / 2f - 6.dp.toPx()

            // Soft radial aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        goldColor.copy(alpha = 0.26f),
                        emeraldGlow.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerRadius
                ),
                radius = outerRadius,
                center = center
            )

            // 8-point Rub el Hizb geometric outer frame (two nested rotated squares)
            val squareHalf = outerRadius * 0.68f
            rotate(degrees = 0f, pivot = center) {
                drawRect(
                    color = goldColor.copy(alpha = 0.42f),
                    topLeft = Offset(center.x - squareHalf, center.y - squareHalf),
                    size = Size(squareHalf * 2f, squareHalf * 2f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
            rotate(degrees = 45f, pivot = center) {
                drawRect(
                    color = goldColor.copy(alpha = 0.55f),
                    topLeft = Offset(center.x - squareHalf, center.y - squareHalf),
                    size = Size(squareHalf * 2f, squareHalf * 2f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            // Concentric filigree rings
            drawCircle(
                color = goldColor.copy(alpha = 0.32f),
                radius = outerRadius * 0.88f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
            drawCircle(
                color = goldColor.copy(alpha = 0.65f),
                radius = outerRadius * 0.58f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Decorative crescent arc crowning the top-left
            drawArc(
                color = goldColor,
                startAngle = 205f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(center.x - outerRadius * 0.86f, center.y - outerRadius * 0.86f),
                size = Size(outerRadius * 1.72f, outerRadius * 1.72f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 10.dp,
            color = EmeraldGreenDark,
            modifier = Modifier.size(104.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_logo),
                contentDescription = "شعار تطبيق نور القرآن",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(28.dp))
            )
        }
    }
}

@Composable
fun OnboardingFeatureIllustration(
    pageIndex: Int,
    modifier: Modifier = Modifier
) {
    val goldColor = IslamicGoldLight
    val accentPrimary = MaterialTheme.colorScheme.primary
    val containerTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)

    val icon: ImageVector = when (pageIndex) {
        0 -> Icons.AutoMirrored.Filled.MenuBook
        1 -> Icons.Default.Headphones
        2 -> Icons.Default.Favorite
        3 -> Icons.Default.AccessTimeFilled
        4 -> Icons.Default.Explore
        5 -> Icons.AutoMirrored.Filled.LibraryBooks
        6 -> Icons.Default.Star
        7 -> Icons.Default.AutoAwesome
        else -> Icons.Default.Mosque
    }

    Box(
        modifier = modifier.size(188.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 8.dp.toPx()

            // Luminous backdrop disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        goldColor.copy(alpha = 0.24f),
                        accentPrimary.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Outer Rub el Hizb subtle star
            val half = radius * 0.72f
            drawRect(
                color = accentPrimary.copy(alpha = 0.28f),
                topLeft = Offset(center.x - half, center.y - half),
                size = Size(half * 2f, half * 2f),
                style = Stroke(width = 1.4.dp.toPx())
            )
            rotate(degrees = 45f, pivot = center) {
                drawRect(
                    color = goldColor.copy(alpha = 0.45f),
                    topLeft = Offset(center.x - half, center.y - half),
                    size = Size(half * 2f, half * 2f),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            when (pageIndex) {
                1 -> {
                    // Soundwave concentric arcs for reciters
                    for (step in listOf(0.58f, 0.72f, 0.86f)) {
                        drawArc(
                            color = goldColor.copy(alpha = 0.55f),
                            startAngle = -35f,
                            sweepAngle = 70f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius * step, center.y - radius * step),
                            size = Size(radius * step * 2f, radius * step * 2f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = goldColor.copy(alpha = 0.55f),
                            startAngle = 145f,
                            sweepAngle = 70f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius * step, center.y - radius * step),
                            size = Size(radius * step * 2f, radius * step * 2f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                2 -> {
                    // Tasbih geometric beads along circular ring
                    val beadRadius = radius * 0.80f
                    for (i in 0 until 12) {
                        val angle = (i * 30.0) * PI / 180.0
                        val bx = center.x + (beadRadius * cos(angle)).toFloat()
                        val by = center.y + (beadRadius * sin(angle)).toFloat()
                        drawCircle(
                            color = if (i % 3 == 0) goldColor else accentPrimary.copy(alpha = 0.55f),
                            radius = if (i % 3 == 0) 4.5.dp.toPx() else 3.dp.toPx(),
                            center = Offset(bx, by)
                        )
                    }
                }
                3 -> {
                    // Prayer solar horizon arc
                    drawArc(
                        color = goldColor.copy(alpha = 0.75f),
                        startAngle = 185f,
                        sweepAngle = 170f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius * 0.84f, center.y - radius * 0.78f),
                        size = Size(radius * 1.68f, radius * 1.68f),
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                4 -> {
                    // Qibla compass ticks & pointer triangle
                    val ring = radius * 0.84f
                    drawCircle(
                        color = goldColor.copy(alpha = 0.55f),
                        radius = ring,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    for (deg in 0 until 360 step 30) {
                        val rad = deg * PI / 180.0
                        val startR = ring * 0.86f
                        drawLine(
                            color = if (deg % 90 == 0) goldColor else accentPrimary.copy(alpha = 0.45f),
                            start = Offset(
                                center.x + (startR * cos(rad)).toFloat(),
                                center.y + (startR * sin(rad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (ring * cos(rad)).toFloat(),
                                center.y + (ring * sin(rad)).toFloat()
                            ),
                            strokeWidth = if (deg % 90 == 0) 2.5.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                8 -> {
                    // Welcoming pointed arch halo
                    val archPath = Path().apply {
                        moveTo(center.x - radius * 0.65f, center.y + radius * 0.62f)
                        lineTo(center.x - radius * 0.65f, center.y - radius * 0.1f)
                        quadraticTo(
                            center.x, center.y - radius * 0.95f,
                            center.x + radius * 0.65f, center.y - radius * 0.1f
                        )
                        lineTo(center.x + radius * 0.65f, center.y + radius * 0.62f)
                    }
                    drawPath(
                        path = archPath,
                        color = goldColor.copy(alpha = 0.65f),
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = containerTint,
            tonalElevation = 2.dp,
            modifier = Modifier.size(94.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (pageIndex == 6) {
                    Text(
                        text = "٩٩",
                        fontFamily = AmiriQuranFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = goldColor
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (pageIndex == 7 || pageIndex == 8) goldColor else accentPrimary,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }
        }
    }
}
