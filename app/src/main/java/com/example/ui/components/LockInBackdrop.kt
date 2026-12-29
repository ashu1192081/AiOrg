package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FocusTheme

@Composable
fun LockInBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    val focusColors = FocusTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-right electric violet ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(focusColors.auraViolet.copy(alpha = 0.24f), bgColor.copy(alpha = 0f)),
                    center = Offset(w * 0.92f, h * 0.08f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.92f, h * 0.08f)
            )

            // Mid-left acid mint soft glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(focusColors.auraMint.copy(alpha = 0.14f), bgColor.copy(alpha = 0f)),
                    center = Offset(w * 0.06f, h * 0.52f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.06f, h * 0.52f)
            )

            // Bottom-right warm coral aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(focusColors.auraCoral.copy(alpha = 0.14f), bgColor.copy(alpha = 0f)),
                    center = Offset(w * 0.88f, h * 0.92f),
                    radius = w * 0.70f
                ),
                radius = w * 0.70f,
                center = Offset(w * 0.88f, h * 0.92f)
            )

            // Subtle architectural dot grid texture
            val spacing = 26.dp.toPx()
            val dotRadius = 1.25.dp.toPx()
            val dotColor = focusColors.dotGridColor
            var y = spacing * 0.5f
            while (y < h) {
                var x = spacing * 0.5f
                while (x < w) {
                    drawCircle(
                        color = dotColor,
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                    x += spacing
                }
                y += spacing
            }
        }
        content()
    }
}
