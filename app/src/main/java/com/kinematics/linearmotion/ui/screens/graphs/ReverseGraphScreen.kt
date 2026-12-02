package com.kinematics.linearmotion.ui.screens.graphs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kinematics.linearmotion.ui.components.InteractiveGraphBuilderCanvas
import com.kinematics.linearmotion.ui.components.KinematicCanvasView
import com.kinematics.linearmotion.ui.theme.DisplacementCurveColor

@Composable
fun ReverseGraphScreen(
    viewModel: ReverseGraphViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Interactive v-t Graph Builder",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Drag the 4 nodes on the velocity-time graph to compute slope (a) and area (Δs, distance)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(onClick = viewModel::resetToTrapezoid, label = { Text("Trapezoid Profile") })
            AssistChip(onClick = viewModel::loadReversalWaveform, label = { Text("Reversal Wave") })
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Draggable Velocity-Time Curve v(t) [m/s]",
                    style = MaterialTheme.typography.titleMedium
                )
                InteractiveGraphBuilderCanvas(
                    controlPoints = state.controlPoints,
                    onPointDragged = viewModel::onPointDragged
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Derived Kinematics from Area & Slope",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                ReverseMetric("Net Displacement (Signed Area)", "${ReverseGraphViewModel.fmt(state.netDisplacement)} m")
                ReverseMetric("Total Distance (Unsigned Area)", "${ReverseGraphViewModel.fmt(state.totalDistance)} m")
                ReverseMetric("Average Velocity", "${ReverseGraphViewModel.fmt(state.averageVelocity)} m/s")
                ReverseMetric("Average Speed", "${ReverseGraphViewModel.fmt(state.averageSpeed)} m/s")

                state.segments.forEach { seg ->
                    Text(
                        text = "Seg ${seg.index} (${seg.timeRange}): a = ${ReverseGraphViewModel.fmt(seg.acceleration)} m/s², Δs = ${ReverseGraphViewModel.fmt(seg.displacementDelta)} m",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Integrated Displacement Curve s(t) [m]",
                    style = MaterialTheme.typography.titleMedium,
                    color = DisplacementCurveColor
                )
                KinematicCanvasView(
                    dataset = state.derivedDisplacementDataset,
                    canvasHeight = 180.dp,
                    curveColor = DisplacementCurveColor,
                    showShadedArea = false
                )
            }
        }
    }
}

@Composable
private fun ReverseMetric(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}