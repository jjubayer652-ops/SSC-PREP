package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralTertiary
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MintSecondary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ThreeDProgressHeroCard(
    studentName: String,
    todayMinutes: Long,
    goalMinutes: Long,
    examsCompleted: Int,
    averagePercentage: Int,
    modifier: Modifier = Modifier,
) {
    val safeGoal = goalMinutes.coerceAtLeast(15L)
    val rawProgress = (todayMinutes.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "goal_progress",
    )

    var dragRotX by remember { mutableFloatStateOf(0f) }
    var dragRotY by remember { mutableFloatStateOf(0f) }

    val infinite = rememberInfiniteTransition(label = "hero_3d")
    val autoTiltX by infinite.animateFloat(
        initialValue = -2.8f,
        targetValue = 2.8f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "autoTiltX",
    )
    val autoTiltY by infinite.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(tween(5200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "autoTiltY",
    )
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing), RepeatMode.Restart),
        label = "orbitAngle",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        dragRotX = 0f
                        dragRotY = 0f
                    },
                    onDragCancel = {
                        dragRotX = 0f
                        dragRotY = 0f
                    },
                ) { change, dragAmount ->
                    change.consume()
                    dragRotY = (dragRotY + dragAmount.x * 0.14f).coerceIn(-16f, 16f)
                    dragRotX = (dragRotX - dragAmount.y * 0.14f).coerceIn(-12f, 12f)
                }
            },
    ) {
        // Layered 3D depth card backplate
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 10.dp, start = 10.dp, end = 10.dp)
                .graphicsLayer {
                    rotationX = (autoTiltX + dragRotX) * 0.6f
                    rotationY = (autoTiltY + dragRotY) * 0.6f
                    cameraDistance = 14f * density
                }
                .clip(RoundedCornerShape(28.dp))
                .background(IndigoPrimary.copy(alpha = 0.22f)),
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    rotationX = autoTiltX + dragRotX
                    rotationY = autoTiltY + dragRotY
                    cameraDistance = 14f * density
                },
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF064E3B),
                                Color(0xFF0F766E),
                                Color(0xFF0D9488),
                            )
                        )
                    )
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color(0xFFFDE047),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Interactive 3D Goal Ring",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }

                        Text(
                            text = "Keep shining, ${studentName.substringBefore(" ")}!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )

                        val hrs = todayMinutes / 60
                        val mins = todayMinutes % 60
                        val goalHrs = safeGoal / 60
                        val goalRem = safeGoal % 60
                        Text(
                            text = "Today: ${hrs}h ${mins}m / ${goalHrs}h ${goalRem}m",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.94f),
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            HeroMiniStat(label = "Exams", value = "$examsCompleted")
                            HeroMiniStat(label = "Avg Score", value = if (examsCompleted > 0) "$averagePercentage%" else "--")
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // 3D Orbiting Ring & Sphere Progress Gauge
                    Box(
                        modifier = Modifier.size(118.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 12.dp.toPx()
                            val pad = strokeW / 2f + 10.dp.toPx()
                            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                            val topLeft = Offset(pad, pad)

                            // Background track ring
                            drawArc(
                                color = Color.White.copy(alpha = 0.22f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )

                            // Progress arc
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(Color(0xFFFDE047), Color(0xFF5EEAD4), Color(0xFFFFFFFF))
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )

                            // 3D orbiting glowing sphere
                            val rad = (orbitAngle * PI / 180.0).toFloat()
                            val rx = arcSize.width / 2f + 7.dp.toPx()
                            val ry = arcSize.height / 2f * 0.42f
                            val cx = size.width / 2f + rx * cos(rad)
                            val cy = size.height / 2f + ry * sin(rad)
                            drawCircle(
                                color = Color(0xFFFDE047).copy(alpha = 0.35f),
                                radius = 9.dp.toPx(),
                                center = Offset(cx, cy),
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 4.8.dp.toPx(),
                                center = Offset(cx, cy),
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(animatedProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Goal",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMiniStat(label: String, value: String) {
    Surface(
        color = Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
fun CongratulationsCelebrationCard(
    studentName: String,
    subjectTitle: String,
    percentage: Int,
    gpaLabel: String,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "celebration")
    val confettiPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "confettiPhase",
    )
    val badgePulse by infinite.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "badgePulse",
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF122B22),
                            Color(0xFF15322B),
                            Color(0xFF242314),
                        )
                    )
                ),
        ) {
            // Animated Confetti Canvas
            Canvas(modifier = Modifier.matchParentSize()) {
                val confettiColors = listOf(
                    IndigoPrimary,
                    CoralTertiary,
                    MintSecondary,
                    WarningAmber,
                    SuccessGreen,
                )
                for (i in 0 until 18) {
                    val xRatio = ((i * 37 + 13) % 100) / 100f
                    val baseOffset = (i * 0.17f) % 1f
                    val yProgress = (confettiPhase + baseOffset) % 1f
                    val x = size.width * xRatio + sin((yProgress * 6.28f + i).toDouble()).toFloat() * 14f
                    val y = size.height * yProgress
                    val color = confettiColors[i % confettiColors.size].copy(alpha = 0.45f)
                    if (i % 2 == 0) {
                        drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(x, y))
                    } else {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x, y),
                            size = Size(8.dp.toPx(), 4.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = badgePulse
                            scaleY = badgePulse
                        }
                        .clip(CircleShape)
                        .background(WarningAmber),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Congratulation trophy",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Outstanding Result, ${studentName.substringBefore(" ")}!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6EE7B7),
                        )
                    }
                    Text(
                        text = "You scored $percentage% ($gpaLabel) in $subjectTitle! Keep this momentum going for SSC!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE2E8F0),
                    )
                }
            }
        }
    }
}

@Composable
fun WeeklyStudyChart(
    dailyMinutes: List<Pair<String, Long>>,
    goalMinutes: Long,
    modifier: Modifier = Modifier,
) {
    val maxVal = (dailyMinutes.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(goalMinutes).coerceAtLeast(60L)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "7-Day Study Consistency",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Goal: ${goalMinutes / 60}h ${goalMinutes % 60}m/day",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintSecondary,
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
            ) {
                val count = dailyMinutes.size.coerceAtLeast(1)
                val slotW = size.width / count
                val barW = (slotW * 0.48f).coerceAtMost(28.dp.toPx())

                // Goal dashed reference line
                val goalY = size.height * (1f - (goalMinutes.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f))
                drawLine(
                    color = MintSecondary.copy(alpha = 0.45f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 2.dp.toPx(),
                )

                dailyMinutes.forEachIndexed { idx, (_, mins) ->
                    val ratio = (mins.toFloat() / maxVal.toFloat()).coerceIn(0.04f, 1f)
                    val barH = size.height * ratio
                    val x = idx * slotW + (slotW - barW) / 2f
                    val y = size.height - barH
                    val color = if (mins >= goalMinutes) SuccessGreen else IndigoPrimary
                    drawRoundRect(
                        color = color.copy(alpha = if (mins == 0L) 0.18f else 0.9f),
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(8.dp.toPx()),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                dailyMinutes.forEach { (dayLabel, mins) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (mins > 0) "${mins}m" else "-",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
