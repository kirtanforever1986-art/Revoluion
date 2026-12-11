package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    title: String = "Śrīpād Aindra Prabhu",
    onFinished: () -> Unit
) {
    val alphaAnim = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(0.92f) }

    val pulseTransition = rememberInfiniteTransition(label = "splash_aura")
    val auraAlpha by pulseTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_alpha"
    )
    val glowRadiusFactor by pulseTransition.animateFloat(
        initialValue = 0.46f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_radius"
    )

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { alphaAnim.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing)) }
            launch { scaleAnim.animateTo(1f, animationSpec = tween(820, easing = FastOutSlowInEasing)) }
        }
        delay(650L)
        onFinished()
    }

    val gold = MaterialTheme.colorScheme.primary
    val bg = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        gold.copy(alpha = auraAlpha),
                        gold.copy(alpha = auraAlpha * 0.36f),
                        gold.copy(alpha = auraAlpha * 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * glowRadiusFactor
                ),
                radius = size.minDimension * glowRadiusFactor,
                center = center
            )
            // Subtle sacred halo ring framing the Guru's name without clutter
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        gold.copy(alpha = 0.14f * alphaAnim.value),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.42f
                ),
                radius = size.minDimension * 0.38f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 36.sp,
                lineHeight = 44.sp,
                letterSpacing = (0.4f + 1.0f * alphaAnim.value).sp,
                shadow = Shadow(
                    color = gold.copy(alpha = 0.48f * alphaAnim.value),
                    offset = Offset.Zero,
                    blurRadius = 28f
                )
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .graphicsLayer {
                    alpha = alphaAnim.value
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                }
                .testTag("splash_title")
        )
    }
}
