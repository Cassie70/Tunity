package com.juni7.tunity.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.juni7.tunity.R
import com.juni7.tunity.ui.theme.TunityTheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A semicircular visual tuning gauge component for pitch deviation.
 *
 * Displays pitch deviation from -50 cents (Flat / Low) on the left to +50 cents (Sharp / High) on the right.
 * The needle and indicator dynamically update and change color when in tune (green for |centsOffset| <= 5).
 */
@Composable
fun SemicircularTuningGauge(
    centsOffset: Float,
    isListening: Boolean,
    modifier: Modifier = Modifier,
    inTuneThreshold: Float = 5.0f,
) {
    val targetCents = if (isListening) centsOffset.coerceIn(-50f, 50f) else 0f
    val animatedCents by animateFloatAsState(
        targetValue = targetCents,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "centsOffsetAnimation"
    )

    val absCents = abs(animatedCents)
    val isInTune = isListening && (absCents <= inTuneThreshold)
    val isClose = isListening && (absCents <= 15.0f)

    val baseColor = when {
        !isListening -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        isInTune -> Color(0xFF4CAF50) // Vibrant Emerald Green
        isClose -> Color(0xFFFFB74D) // Warm Amber/Yellow
        else -> Color(0xFFEF5350) // Crimson Red
    }

    val animatedIndicatorColor by animateColorAsState(
        targetValue = baseColor,
        animationSpec = tween(300),
        label = "indicatorColorAnimation"
    )

    val trackBackgroundColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.8f),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.8f)
        ) {
            val width = size.width
            val height = size.height
            val strokeWidth = 22.dp.toPx()

            val cx = width / 2f
            val cy = height * 0.88f
            val radius = (width.coerceAtMost(height * 2.2f) / 2f) - strokeWidth * 1.5f

            val arcTopLeft = Offset(cx - radius, cy - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            // Sweep angles: 190° to 350° (160° total sweep, 80° on each side of 270°)
            val startAngle = 190f
            val sweepAngle = 160f
            val centerAngle = 270f

            // 1. Draw Background Track Arc
            drawArc(
                color = trackBackgroundColor,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // 2. Draw In-Tune Safe Zone (Green highlight arc around 270°)
            val inTuneZoneDegrees = (inTuneThreshold / 50f) * 80f
            drawArc(
                color = Color(0xFF4CAF50).copy(alpha = 0.45f),
                startAngle = centerAngle - inTuneZoneDegrees,
                sweepAngle = inTuneZoneDegrees * 2f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth * 1.15f, cap = StrokeCap.Butt)
            )

            // 3. Draw Tick Marks along arc
            val minorTicks = listOf(-40, -30, -20, -10, 10, 20, 30, 40)
            minorTicks.forEach { cents ->
                val tickAngleDeg = centerAngle + (cents / 50f) * 80f
                val rad = Math.toRadians(tickAngleDeg.toDouble())
                val innerR = radius - strokeWidth * 0.7f
                val outerR = radius + strokeWidth * 0.7f

                val p1 = Offset(
                    (cx + innerR * cos(rad)).toFloat(),
                    (cy + innerR * sin(rad)).toFloat()
                )
                val p2 = Offset(
                    (cx + outerR * cos(rad)).toFloat(),
                    (cy + outerR * sin(rad)).toFloat()
                )
                drawLine(
                    color = onSurfaceVariantColor.copy(alpha = 0.35f),
                    start = p1,
                    end = p2,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val majorTicks = listOf(-50, -25, 0, 25, 50)
            majorTicks.forEach { cents ->
                val tickAngleDeg = centerAngle + (cents / 50f) * 80f
                val rad = Math.toRadians(tickAngleDeg.toDouble())
                val innerR = radius - strokeWidth * 1.0f
                val outerR = radius + strokeWidth * 1.0f

                val isCenterTick = (cents == 0)
                val tickColor = if (isCenterTick) Color(0xFF4CAF50) else onSurfaceColor.copy(alpha = 0.7f)
                val tickWidth = if (isCenterTick) 4.dp.toPx() else 3.dp.toPx()

                val p1 = Offset(
                    (cx + innerR * cos(rad)).toFloat(),
                    (cy + innerR * sin(rad)).toFloat()
                )
                val p2 = Offset(
                    (cx + outerR * cos(rad)).toFloat(),
                    (cy + outerR * sin(rad)).toFloat()
                )
                drawLine(
                    color = tickColor,
                    start = p1,
                    end = p2,
                    strokeWidth = tickWidth,
                    cap = StrokeCap.Round
                )
            }

            // 4. Draw Needle & Indicator Circle
            val needleAngleDeg = centerAngle + (animatedCents / 50f) * 80f
            val needleRad = Math.toRadians(needleAngleDeg.toDouble())

            val needleLength = radius * 0.82f
            val indicatorPos = Offset(
                (cx + radius * cos(needleRad)).toFloat(),
                (cy + radius * sin(needleRad)).toFloat()
            )
            val needleEndPos = Offset(
                (cx + needleLength * cos(needleRad)).toFloat(),
                (cy + needleLength * sin(needleRad)).toFloat()
            )

            // Needle line
            drawLine(
                color = animatedIndicatorColor,
                start = Offset(cx, cy),
                end = needleEndPos,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Center pivot
            drawCircle(
                color = animatedIndicatorColor,
                radius = 10.dp.toPx(),
                center = Offset(cx, cy)
            )
            drawCircle(
                color = trackBackgroundColor,
                radius = 4.dp.toPx(),
                center = Offset(cx, cy)
            )

            // Indicator Knob along Arc
            if (isInTune) {
                drawCircle(
                    color = Color(0xFF4CAF50).copy(alpha = 0.35f),
                    radius = 20.dp.toPx(),
                    center = indicatorPos
                )
            }

            drawCircle(
                color = animatedIndicatorColor,
                radius = 12.dp.toPx(),
                center = indicatorPos
            )
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx(),
                center = indicatorPos
            )
        }

        // Labels & Cents readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.gauge_flat),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.gauge_in_tune),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = Color(0xFF4CAF50),
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.gauge_sharp),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val centsSign = if (centsOffset >= 0) "+" else ""
            val centsVal = centsOffset.roundToInt()
            val centsText = when {
                !isListening -> stringResource(R.string.cents_no_signal)
                isInTune -> stringResource(R.string.cents_in_tune_format, centsSign, centsVal)
                else -> stringResource(R.string.cents_offset_format, if (centsOffset > 0) "+" else "", centsVal)
            }

            Text(
                text = centsText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                color = animatedIndicatorColor,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SemicircularTuningGaugeInTunePreview() {
    TunityTheme {
        SemicircularTuningGauge(
            centsOffset = 2.0f,
            isListening = true
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SemicircularTuningGaugeFlatPreview() {
    TunityTheme {
        SemicircularTuningGauge(
            centsOffset = -28.0f,
            isListening = true
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SemicircularTuningGaugeSharpPreview() {
    TunityTheme {
        SemicircularTuningGauge(
            centsOffset = 35.0f,
            isListening = true
        )
    }
}
