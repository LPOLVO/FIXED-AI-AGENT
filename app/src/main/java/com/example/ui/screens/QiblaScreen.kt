package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainViewModel
import com.example.ui.theme.CairoArabicFamily
import com.example.ui.theme.EmeraldGreenContainer
import com.example.ui.theme.EmeraldGreenPrimary
import com.example.ui.theme.IslamicGold
import kotlin.math.roundToInt

@Composable
fun QiblaScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val compassState by viewModel.compassSensor.compassState.collectAsState()
    val qiblaAngle by viewModel.qiblaAngle.collectAsState()
    val schedule by viewModel.prayerSchedule.collectAsState()

    BackHandler {
        viewModel.navigateBack()
    }

    DisposableEffect(Unit) {
        viewModel.compassSensor.startListening(qiblaAngle.toFloat())
        onDispose {
            viewModel.compassSensor.stopListening()
        }
    }

    var targetContinuousAzimuth by remember { mutableFloatStateOf(compassState.azimuthDegrees) }
    LaunchedEffect(compassState.azimuthDegrees) {
        val raw = compassState.azimuthDegrees
        val prev = targetContinuousAzimuth
        val currentMod = ((prev % 360f) + 360f) % 360f
        var delta = raw - currentMod
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        targetContinuousAzimuth = prev + delta
    }

    val animatedAzimuth by animateFloatAsState(
        targetValue = targetContinuousAzimuth,
        animationSpec = tween(durationMillis = 180),
        label = "compass_azimuth"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("qibla_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Location Info
        Card(
            modifier = Modifier.fillMaxWidth(),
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
                Column {
                    Text(
                        text = "اتجاه القبلة من ${schedule?.cityName ?: "موقعك"}",
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "زاوية الكعبة المشرفة: ${qiblaAngle.roundToInt()}° من الشمال",
                        fontFamily = CairoArabicFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    Text(
                        text = "${qiblaAngle.roundToInt()}°",
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Alignment Status Banner
        if (compassState.isFacingQibla) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "أنت باتجاه القبلة الشريفة الآن!",
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "قم بتدوير الهاتف حتى تتطابق الإبرة مع أيقونة الكعبة المشرفة",
                    fontFamily = CairoArabicFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Compass Dial Canvas
        val kaabaGoldColor = remember { Color(0xFFD4AF37) }
        val kaabaDarkColor = remember { Color(0xFF1E3A2B) }
        val northNeedleColor = remember { Color(0xFF0D5C3A) }
        val northPath = remember { Path() }
        val southPath = remember { Path() }
        val tickCos = remember { DoubleArray(12) { Math.cos(Math.toRadians(it * 30.0 - 90.0)) } }
        val tickSin = remember { DoubleArray(12) { Math.sin(Math.toRadians(it * 30.0 - 90.0)) } }
        val qiblaRad = remember(qiblaAngle) { Math.toRadians(qiblaAngle - 90.0) }
        val qiblaCos = remember(qiblaRad) { Math.cos(qiblaRad).toFloat() }
        val qiblaSin = remember(qiblaRad) { Math.sin(qiblaRad).toFloat() }

        Box(
            modifier = Modifier
                .size(280.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .testTag("compass_dial"),
            contentAlignment = Alignment.Center
        ) {
            // Rotating Dial with North, East, South, West marks
            val rotationAngle = -animatedAzimuth
            val dialRingColor = MaterialTheme.colorScheme.outlineVariant
            val dialTickColor = MaterialTheme.colorScheme.onSurfaceVariant
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(rotationAngle)
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.width / 2f - 20.dp.toPx()
                val ringWidth = 4.dp.toPx()
                val majorTickLen = 14.dp.toPx()
                val minorTickLen = 8.dp.toPx()
                val majorStroke = 3.dp.toPx()
                val minorStroke = 1.5.dp.toPx()

                // Dial Outer Ring
                drawCircle(
                    color = dialRingColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = ringWidth)
                )

                // 12 hour ticks drawn via drawLine (zero Path heap allocations)
                for (i in 0 until 12) {
                    val isMajor = i % 3 == 0
                    val tickLen = if (isMajor) majorTickLen else minorTickLen
                    val cos = tickCos[i].toFloat()
                    val sin = tickSin[i].toFloat()
                    drawLine(
                        color = if (i == 0) Color.Red else dialTickColor,
                        start = Offset(
                            center.x + (radius - tickLen) * cos,
                            center.y + (radius - tickLen) * sin
                        ),
                        end = Offset(
                            center.x + radius * cos,
                            center.y + radius * sin
                        ),
                        strokeWidth = if (isMajor) majorStroke else minorStroke
                    )
                }

                // Kaaba marker at target Qibla bearing
                val kaabaOrbit = radius - 24.dp.toPx()
                val kaabaPos = Offset(
                    center.x + kaabaOrbit * qiblaCos,
                    center.y + kaabaOrbit * qiblaSin
                )
                drawCircle(
                    color = kaabaGoldColor,
                    radius = 12.dp.toPx(),
                    center = kaabaPos
                )
                drawCircle(
                    color = kaabaDarkColor,
                    radius = 8.dp.toPx(),
                    center = kaabaPos
                )
            }

            // Fixed Center Pointer Needle (zero per-frame Path allocations)
            Canvas(modifier = Modifier.size(200.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val needleHalfHeight = 70.dp.toPx()
                val needleHalfWidth = 12.dp.toPx()

                northPath.reset()
                northPath.moveTo(center.x, center.y - needleHalfHeight)
                northPath.lineTo(center.x - needleHalfWidth, center.y)
                northPath.lineTo(center.x + needleHalfWidth, center.y)
                northPath.close()
                drawPath(northPath, color = northNeedleColor)

                southPath.reset()
                southPath.moveTo(center.x, center.y + needleHalfHeight)
                southPath.lineTo(center.x - needleHalfWidth, center.y)
                southPath.lineTo(center.x + needleHalfWidth, center.y)
                southPath.close()
                drawPath(southPath, color = kaabaGoldColor)

                // Center pivot cap
                drawCircle(color = Color.White, radius = 9.dp.toPx(), center = center)
                drawCircle(color = northNeedleColor, radius = 6.dp.toPx(), center = center)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Sensor status info
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (compassState.hasSensor) "مستشعر البوصلة يعمل بنشاط وبدقة عالية" else "تم حساب القبلة فلكياً استناداً لموقع المدينة",
                fontFamily = CairoArabicFamily,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
