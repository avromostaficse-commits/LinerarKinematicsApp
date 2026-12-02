package com.kinematics.linearmotion.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kinematics.linearmotion.domain.graph.AreaUnderCurveCalculator
import com.kinematics.linearmotion.domain.graph.TangentAndGradientCalculator
import com.kinematics.linearmotion.domain.model.GraphDataset
import com.kinematics.linearmotion.domain.model.GraphType
import java.util.Locale
import kotlin.math.abs

@Composable
fun GraphLegendAndMetricsBar(
    dataset: GraphDataset,
    scrubTime: Double,
    modifier: Modifier = Modifier
) {
    val areaCalc = remember { AreaUnderCurveCalculator() }
    val tangentCalc = remember { TangentAndGradientCalculator() }

    val tangent = remember(dataset, scrubTime) {
        tangentCalc.evaluateTangent(dataset, scrubTime)
    }
    val areaUpToScrub = remember(dataset, scrubTime) {
        areaCalc.computeArea(dataset, dataset.minTime, scrubTime.coerceIn(dataset.minTime, dataset.maxTime))
    }

    val areaMeaning = when (dataset.type) {
        GraphType.DISPLACEMENT_TIME -> "Absement (∫s dt)"
        GraphType.VELOCITY_TIME -> "Net Δs = ${fmtMetric(areaUpToScrub.signedArea)} m | Dist = ${fmtMetric(areaUpToScrub.unsignedArea)} m"
        GraphType.SPEED_TIME -> "Distance Traveled = ${fmtMetric(areaUpToScrub.unsignedArea)} m"
        GraphType.ACCELERATION_TIME -> "Velocity Change Δv = ${fmtMetric(areaUpToScrub.signedArea)} m/s"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Value @ t=${fmtMetric(tangent.time)}s: ${fmtMetric(tangent.valueAtTime)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Slope: ${fmtMetric(tangent.slope)} ${tangent.unitSymbol}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (dataset.type != GraphType.DISPLACEMENT_TIME) {
                Text(
                    text = "Area [0 → ${fmtMetric(tangent.time)}s]: $areaMeaning",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun fmtMetric(value: Double): String {
    val clean = if (abs(value) <= 1e-7) 0.0 else value
    return String.format(Locale.US, "%.3g", clean)
}