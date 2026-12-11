package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Skip15Icon(
    isForward: Boolean,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = (size.toPx() * 0.082f).coerceAtLeast(1.8f)
            val pad = strokePx * 1.35f
            val topOffset = strokePx * 1.15f
            val arcDiameter = (this.size.minDimension - pad * 2f).coerceAtLeast(1f)
            val topLeft = Offset(
                x = (this.size.width - arcDiameter) / 2f,
                y = topOffset + (this.size.height - topOffset - arcDiameter) / 2f
            )
            val topCenter = Offset(
                x = topLeft.x + arcDiameter / 2f,
                y = topLeft.y
            )

            // Circular seek arc
            drawArc(
                color = tint,
                startAngle = -90f,
                sweepAngle = if (isForward) -265f else 265f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Arrowhead at top center pointing left (rewind) or right (forward)
            val arrowLen = arcDiameter * 0.22f
            val dir = if (isForward) 1f else -1f
            val tip = Offset(topCenter.x + dir * arrowLen * 0.55f, topCenter.y)
            val arrowPath = Path().apply {
                moveTo(tip.x - dir * arrowLen * 0.85f, tip.y - arrowLen * 0.72f)
                lineTo(tip.x, tip.y)
                lineTo(tip.x - dir * arrowLen * 0.85f, tip.y + arrowLen * 0.72f)
            }
            drawPath(
                path = arrowPath,
                color = tint,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        Text(
            text = "15",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = (size.value * 0.36f).sp,
                lineHeight = (size.value * 0.38f).sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp
            ),
            color = tint,
            modifier = Modifier.padding(top = (size.value * 0.07f).dp)
        )
    }
}
