package com.kinematics.linearmotion.ui.screens.graphs

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kinematics.linearmotion.domain.model.GraphDataset
import com.kinematics.linearmotion.domain.usecase.KinematicGraphBundle
import com.kinematics.linearmotion.ui.components.GraphLegendAndMetricsBar
import com.kinematics.linearmotion.ui.components.KinematicCanvasView
import com.kinematics.linearmotion.ui.components.SynchronizedGraphScrubber
import com.kinematics.linearmotion.ui.theme.AccelerationCurveColor
import com.kinematics.linearmotion.ui.theme.DisplacementCurveColor
import com.kinematics.linearmotion.ui.theme.SpeedCurveColor
import com.kinematics.linearmotion.ui.theme.VelocityCurveColor

@Composable
fun GraphExplorerScreen(
    externalBundle: KinematicGraphBundle? = null,
    onOpenReverseGraphBuilder: () -> Unit = {},
    viewModel: GraphExplorerViewModel = viewModel()
) {
    LaunchedEffect(externalBundle) {
        if (externalBundle != null) {
            viewModel.setExternalBundle(externalBundle)
        }
    }

    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "4-Graph Calculus Lab",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = state.scenarioTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedButton(
                onClick = onOpenReverseGraphBuilder,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Draw v-t")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(onClick = viewModel::loadReversalSample, label = { Text("Reversal") })
            AssistChip(onClick = viewModel::loadUniformAccelSample, label = { Text("Accel") })
            AssistChip(onClick = viewModel::loadBrakingSample, label = { Text("Braking") })
            FilterChip(
                selected = state.showShadedAreas,
                onClick = { viewModel.onToggleShadedAreas(!state.showShadedAreas) },
                label = { Text("Area Shading") }
            )
        }

        SynchronizedGraphScrubber(
            bundle = state.bundle,
            scrubTime = state.scrubTime,
            onScrubTimeChanged = viewModel::onScrubTimeChanged
        )

        GraphPanelCard(
            title = "1. Displacement vs. Time — s(t) [m]",
            subtitle = "Gradient ds/dt equals instantaneous velocity v(t)",
            dataset = state.bundle.displacementTime,
            color = DisplacementCurveColor,
            scrubTime = state.scrubTime,
            onScrubTimeChanged = viewModel::onScrubTimeChanged,
            showShadedArea = false
        )

        GraphPanelCard(
            title = "2. Velocity vs. Time — v(t) [m/s]",
            subtitle = "Gradient dv/dt = a(t) | Signed Area = Δs",
            dataset = state.bundle.velocityTime,
            color = VelocityCurveColor,
            scrubTime = state.scrubTime,
            onScrubTimeChanged = viewModel::onScrubTimeChanged,
            showShadedArea = state.showShadedAreas
        )

        GraphPanelCard(
            title = "3. Speed vs. Time — |v(t)| [m/s]",
            subtitle = "Non-negative scalar magnitude | Area = Total Distance",
            dataset = state.bundle.speedTime,
            color = SpeedCurveColor,
            scrubTime = state.scrubTime,
            onScrubTimeChanged = viewModel::onScrubTimeChanged,
            showShadedArea = state.showShadedAreas
        )

        GraphPanelCard(
            title = "4. Acceleration vs. Time — a(t) [m/s²]",
            subtitle = "Signed Area ∫a dt equals net velocity change Δv",
            dataset = state.bundle.accelerationTime,
            color = AccelerationCurveColor,
            scrubTime = state.scrubTime,
            onScrubTimeChanged = viewModel::onScrubTimeChanged,
            showShadedArea = state.showShadedAreas
        )
    }
}

@Composable
private fun GraphPanelCard(
    title: String,
    subtitle: String,
    dataset: GraphDataset,
    color: Color,
    scrubTime: Double,
    onScrubTimeChanged: (Double) -> Unit,
    showShadedArea: Boolean
) {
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
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = color)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            KinematicCanvasView(
                dataset = dataset,
                canvasHeight = 175.dp,
                curveColor = color,
                scrubTime = scrubTime,
                onScrubTimeChanged = onScrubTimeChanged,
                showShadedArea = showShadedArea
            )
            GraphLegendAndMetricsBar(
                dataset = dataset,
                scrubTime = scrubTime
            )
        }
    }
}