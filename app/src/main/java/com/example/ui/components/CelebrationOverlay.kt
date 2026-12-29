package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FocusTheme
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private data class ConfettiPiece(
    val angleRad: Float,
    val speed: Float,
    val radius: Float,
    val colorIndex: Int
)

@Composable
fun CelebrationOverlay(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    val pieces = remember {
        List(28) { i ->
            val angle = (i.toFloat() / 28f) * (2f * Math.PI.toFloat())
            val speed = 0.55f + (i % 5) * 0.14f
            val radius = 5f + (i % 4) * 2.2f
            ConfettiPiece(angle, speed, radius, i % 4)
        }
    }

    LaunchedEffect(message) {
        if (message != null) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(durationMillis = 1200, easing = LinearEasing))
            delay(900L)
            onDismiss()
        }
    }

    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        FocusTheme.colors.allowed,
        FocusTheme.colors.warning,
        FocusTheme.colors.strict
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (message != null && progress.value < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = progress.value
                val alpha = (1f - p).coerceIn(0f, 1f)
                val cx = size.width * 0.5f
                val cy = size.height * 0.22f
                val maxDist = size.width * 0.48f
                pieces.forEach { piece ->
                    val dist = maxDist * piece.speed * p
                    val gravity = 240f * p * p
                    val x = cx + cos(piece.angleRad) * dist
                    val y = cy + sin(piece.angleRad) * dist * 0.7f + gravity
                    drawCircle(
                        color = palette[piece.colorIndex].copy(alpha = alpha),
                        radius = piece.radius * dpToPx(1f),
                        center = Offset(x, y)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = message != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = FocusTheme.colors.allowed,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(
                        Icons.Filled.Celebration,
                        contentDescription = "Task completed celebration",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = message.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.dpToPx(dp: Float): Float = dp * density
