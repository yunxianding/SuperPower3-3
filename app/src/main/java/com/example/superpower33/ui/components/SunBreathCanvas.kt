package com.example.superpower33.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.superpower33.R

enum class BreathPhase {
    INHALE,
    HOLD,
    EXHALE
}

@Composable
fun SunBreathCanvas(
    phase: BreathPhase,
    phaseProgress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp
) {
    val clampedProgress = phaseProgress.coerceIn(0f, 1f)
    val yellowFraction = when (phase) {
        BreathPhase.INHALE -> clampedProgress
        BreathPhase.HOLD -> 1f
        BreathPhase.EXHALE -> 1f - clampedProgress
    }

    val orangeCircleColor = Color(0xFFFF8A4C)
    val yellowCircleColor = Color(0xFFFFE460)
    val canvasDescription = stringResource(R.string.sun_breath_canvas_description)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = canvasDescription
            }
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val orangeRadius = this.size.minDimension * 0.42f
            val minYellowRadius = orangeRadius * 0.35f
            val yellowRadius = minYellowRadius + (orangeRadius - minYellowRadius) * yellowFraction

            drawCircle(
                color = orangeCircleColor,
                radius = orangeRadius,
                center = center
            )

            drawCircle(
                color = yellowCircleColor,
                radius = yellowRadius,
                center = center
            )
        }
    }
}
