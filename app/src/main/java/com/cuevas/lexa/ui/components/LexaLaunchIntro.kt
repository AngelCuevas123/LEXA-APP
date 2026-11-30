package com.cuevas.lexa.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val IntroGold = Color(0xFFD9B879)
private val IntroGoldLight = Color(0xFFF3DDAA)
private val IntroPink = Color(0xFFEC4899)

@Composable
fun LexaLaunchIntro() {
    val timeline = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        timeline.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 3200, easing = FastOutSlowInEasing)
        )
    }

    val ambientMotion = rememberInfiniteTransition(label = "lexa_ambient")
    val ambientGlow by ambientMotion.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Reverse),
        label = "ambient_glow"
    )

    val progress = timeline.value
    val logoReveal = reveal(progress, 0.72f, 0.96f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF182235),
                        Color(0xFF101722),
                        Color(0xFF0B111B)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Soft atmospheric light and quiet architectural rings.
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.43f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF53617A).copy(alpha = ambientGlow),
                        Color(0xFF26344A).copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.maxDimension * 0.62f
                ),
                radius = size.maxDimension * 0.62f,
                center = center
            )
            drawCircle(
                color = IntroGold.copy(alpha = 0.055f),
                radius = size.width * 0.39f,
                center = Offset(size.width / 2f, size.height * 0.43f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.025f),
                radius = size.width * 0.47f,
                center = Offset(size.width / 2f, size.height * 0.43f),
                style = Stroke(width = 1.dp.toPx())
            )
            val specks = listOf(
                Offset(0.13f, 0.28f), Offset(0.84f, 0.24f),
                Offset(0.19f, 0.66f), Offset(0.79f, 0.70f),
                Offset(0.29f, 0.18f), Offset(0.72f, 0.49f),
                Offset(0.09f, 0.51f), Offset(0.91f, 0.56f)
            )
            specks.forEachIndexed { index, point ->
                drawCircle(
                    color = if (index % 3 == 0) IntroGold else Color.White,
                    radius = if (index % 3 == 0) 1.7.dp.toPx() else 1.dp.toPx(),
                    center = Offset(size.width * point.x, size.height * point.y),
                    alpha = 0.22f
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(width = 340.dp, height = 270.dp)
                    .graphicsLayer {
                        alpha = reveal(progress, 0.02f, 0.26f)
                        translationY = (1f - reveal(progress, 0.15f, 0.9f)) * 12.dp.toPx()
                    }
            ) {
                val unit = minOf(size.width / 340f, size.height / 270f)
                val offsetX = (size.width - 340f * unit) / 2f
                val offsetY = (size.height - 270f * unit) / 2f
                fun point(x: Float, y: Float) = Offset(offsetX + x * unit, offsetY + y * unit)
                fun drawRevealLine(
                    start: Offset,
                    end: Offset,
                    amount: Float,
                    width: Float = 2.4f,
                    color: Color = IntroGold
                ) {
                    val fraction = amount.coerceIn(0f, 1f)
                    if (fraction <= 0f) return
                    val partialEnd = Offset(
                        start.x + (end.x - start.x) * fraction,
                        start.y + (end.y - start.y) * fraction
                    )
                    drawLine(
                        color = color.copy(alpha = fraction),
                        start = start,
                        end = partialEnd,
                        strokeWidth = width * unit,
                        cap = StrokeCap.Round
                    )
                }

                val pillar = reveal(progress, 0.04f, 0.50f)
                val base = reveal(progress, 0.19f, 0.55f)
                val beam = reveal(progress, 0.29f, 0.66f)
                val chains = reveal(progress, 0.53f, 0.79f)
                val bowls = reveal(progress, 0.69f, 0.91f)
                val details = reveal(progress, 0.84f, 1f)

                // Central column, crown and the finely stepped pedestal.
                drawRevealLine(point(170f, 48f), point(170f, 218f), pillar, 4.2f)
                drawRevealLine(point(159f, 218f), point(181f, 218f), base, 3.2f)
                drawRevealLine(point(149f, 228f), point(191f, 228f), base, 4.0f)
                drawRevealLine(point(139f, 238f), point(201f, 238f), base, 5.0f)
                drawRevealLine(point(155f, 55f), point(185f, 55f), pillar, 2.0f, IntroGoldLight)

                // Balanced crossbar with a small center jewel.
                drawRevealLine(point(170f, 66f), point(170f, 77f), beam, 3.0f)
                drawRevealLine(point(64f, 78f), point(276f, 78f), beam, 3.1f)
                drawRevealLine(point(78f, 78f), point(64f, 85f), beam * 0.8f, 1.5f)
                drawRevealLine(point(262f, 78f), point(276f, 85f), beam * 0.8f, 1.5f)

                // The two pans hang at exactly the same height: balance and justice.
                val leftPan = 88f
                val rightPan = 252f
                listOf(leftPan, rightPan).forEach { x ->
                    drawRevealLine(point(x - 34f, 83f), point(x - 34f, 147f), chains, 1.7f)
                    drawRevealLine(point(x + 34f, 83f), point(x + 34f, 147f), chains, 1.7f)
                    drawRevealLine(point(x - 34f, 83f), point(x, 91f), chains * 0.7f, 1.1f)
                    drawRevealLine(point(x + 34f, 83f), point(x, 91f), chains * 0.7f, 1.1f)

                    val panProgress = bowls.coerceIn(0f, 1f)
                    if (panProgress > 0f) {
                        drawArc(
                            color = IntroGoldLight.copy(alpha = panProgress),
                            startAngle = 0f,
                            sweepAngle = 180f * panProgress,
                            useCenter = false,
                            topLeft = point(x - 43f, 137f),
                            size = Size(86f * unit, 31f * unit),
                            style = Stroke(width = 2.3f * unit, cap = StrokeCap.Round)
                        )
                    }
                }

                // Fine details make the symbol feel like a crafted metal emblem.
                if (details > 0f) {
                    drawCircle(
                        color = IntroGoldLight.copy(alpha = details),
                        radius = 5.5f * unit,
                        center = point(170f, 43f)
                    )
                    drawCircle(
                        color = IntroPink.copy(alpha = details),
                        radius = 2.2f * unit,
                        center = point(170f, 43f)
                    )
                    drawCircle(
                        color = IntroGold.copy(alpha = details * 0.8f),
                        radius = 4.1f * unit,
                        center = point(170f, 78f),
                        style = Stroke(width = 1.5f * unit)
                    )
                    drawCircle(
                        color = IntroGoldLight.copy(alpha = details * 0.75f),
                        radius = 2.0f * unit,
                        center = point(88f, 153f)
                    )
                    drawCircle(
                        color = IntroGoldLight.copy(alpha = details * 0.75f),
                        radius = 2.0f * unit,
                        center = point(252f, 153f)
                    )
                    drawLine(
                        color = IntroPink.copy(alpha = details * 0.55f),
                        start = point(170f, 246f),
                        end = point(170f, 254f),
                        strokeWidth = 1.5f * unit,
                        cap = StrokeCap.Round
                    )
                }
            }

            Spacer(Modifier.height(1.dp))

            Text(
                text = "LEXA",
                modifier = Modifier.graphicsLayer {
                    alpha = logoReveal
                    translationY = (1f - logoReveal) * 18.dp.toPx()
                },
                color = Color(0xFFF6F1E8),
                fontSize = 39.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 10.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(7.dp))

            Box(
                modifier = Modifier
                    .size(width = 66.dp, height = 2.dp)
                    .graphicsLayer { alpha = logoReveal }
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, IntroPink, IntroGold, Color.Transparent)
                        )
                    )
            )

            Spacer(Modifier.height(13.dp))

            Text(
                text = "JUSTICIA  •  ORGANIZACIÓN  •  CONFIANZA",
                modifier = Modifier.graphicsLayer { alpha = logoReveal },
                color = Color(0xFFB8C0CE),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.55.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun reveal(value: Float, start: Float, end: Float): Float {
    return ((value - start) / (end - start)).coerceIn(0f, 1f)
}
