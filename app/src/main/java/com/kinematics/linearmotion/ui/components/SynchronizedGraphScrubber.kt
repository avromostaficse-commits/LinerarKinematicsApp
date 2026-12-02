package com.kinematics.linearmotion.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kinematics.linearmotion.domain.usecase.KinematicGraphBundle
import com.kinematics.linearmotion.ui.theme.AccelerationCurveColor
import com.kinematics.linearmotion.ui.theme.DisplacementCurveColor
import com.kinematics.linearmotion.ui.theme.SpeedCurveColor
import com.kinematics.linearmotion.ui.theme.VelocityCurveColor
import java.util.Locale
import kotlin.math.abs

@Composable
fun SynchronizedGraphScrubber(
    bundle: KinematicGraphBundle,
    scrubTime: Double,
    onScrubTimeChanged: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val minT = bundle.displacementTime.minTime
    val maxT = bundle.displacementTime.maxTime.let { if (it <= minT + 1e-9) minT + 1.0 else it }
    val clampedT = scrubTime.coerceIn(minT, maxT)
    val sliderFraction = ((clampedT - minT) / (maxT - minT)).toFloat().coerceIn(0f, 1f)

    val sVal = interpolateDatasetValue(bundle.displacementTime.points, clampedT)
    val vVal = interpolateDatasetValue(bundle.velocityTime.points, clampedT)
    val speedVal = interpolateDatasetValue(bundle.speedTime.points, clampedT)
    val aVal = interpolateDatasetValue(bundle.accelerationTime.points, clampedT)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Synchronized Time Probe",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "t = ${fmtScrub(clampedT)} s / ${fmtScrub(maxT)} s",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Slider(
                value = sliderFraction,
                onValueChange = { frac ->
                    onScrubTimeChanged(minT + frac.toDouble() * (maxT - minT))
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TelemetryChip("s", "${fmtScrub(sVal)} m", DisplacementCurveColor)
                TelemetryChip("v", "${fmtScrub(vVal)} m/s", VelocityCurveColor)
                TelemetryChip("|v|", "${fmtScrub(speedVal)} m/s", SpeedCurveColor)
                TelemetryChip("a", "${fmtScrub(aVal)} m/s²", AccelerationCurveColor)
            }
        }
    }
}

@Composable
private fun TelemetryChip(
    symbol: String,
    valueText: String,
    accentColor: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun fmtScrub(value: Double): String {
    val clean = if (abs(value) <= 1e-7) 0.0 else value
    return String.format(Locale.US, "%.3g", clean)
}