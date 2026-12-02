package com.kinematics.linearmotion.ui.screens.multistage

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kinematics.linearmotion.domain.model.GraphType
import com.kinematics.linearmotion.domain.usecase.KinematicGraphBundle
import com.kinematics.linearmotion.ui.components.GraphLegendAndMetricsBar
import com.kinematics.linearmotion.ui.components.KinematicCanvasView
import com.kinematics.linearmotion.ui.components.StageTimelineEditor
import com.kinematics.linearmotion.ui.components.SuvatVariableInputField
import com.kinematics.linearmotion.ui.components.SynchronizedGraphScrubber

@Composable
fun MultiStageScreen(
    onOpenGraphExplorer: (KinematicGraphBundle) -> Unit = {},
    viewModel: MultiStageViewModel = viewModel()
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
            text = "Multi-Stage Journey",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Chain consecutive acceleration, cruising, and braking phases with continuous velocity",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = viewModel::loadTrapezoidPreset,
                label = { Text("Train Accel-Cruise-Brake") }
            )
            AssistChip(
                onClick = viewModel::loadElevatorPreset,
                label = { Text("Elevator Ascent") }
            )
        }

        SuvatVariableInputField(
            symbol = "s₀",
            label = "Initial Position",
            valueText = state.initialPositionText,
            unitSymbol = "m",
            onValueChange = viewModel::onInitialPositionChanged
        )

        StageTimelineEditor(
            stages = state.stages,
            onStageUpdated = viewModel::onStageUpdated,
            onAddStage = viewModel::onAddStage,
            onRemoveStage = viewModel::onRemoveStage
        )

        state.errorMessage?.let { err ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        state.result?.let { res ->
            val sol = res.solution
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
                        text = "Journey Totals (${state.stages.size} Stages)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    JourneyMetricRow("Total Duration", "${MultiStageViewModel.fmt(sol.totalTime)} s")
                    JourneyMetricRow("Net Displacement", "${MultiStageViewModel.fmt(sol.netDisplacement)} m")
                    JourneyMetricRow("Total Distance Traveled", "${MultiStageViewModel.fmt(sol.totalDistance)} m")
                    JourneyMetricRow("Peak Velocity", "${MultiStageViewModel.fmt(sol.maxVelocity)} m/s")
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Piecewise Motion Graphs",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Button(
                            onClick = { onOpenGraphExplorer(res.graphs) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("All 4 Graphs")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GraphType.entries.forEach { type ->
                            val chipLabel = when (type) {
                                GraphType.DISPLACEMENT_TIME -> "s-t"
                                GraphType.VELOCITY_TIME -> "v-t"
                                GraphType.SPEED_TIME -> "|v|-t"
                                GraphType.ACCELERATION_TIME -> "a-t"
                            }
                            FilterChip(
                                selected = state.selectedGraphTab == type,
                                onClick = { viewModel.onGraphTabSelected(type) },
                                label = { Text(chipLabel) }
                            )
                        }
                    }

                    val activeDataset = res.graphs.datasetFor(state.selectedGraphTab)
                    KinematicCanvasView(
                        dataset = activeDataset,
                        scrubTime = state.scrubTime,
                        onScrubTimeChanged = viewModel::onScrubTimeChanged
                    )

                    GraphLegendAndMetricsBar(
                        dataset = activeDataset,
                        scrubTime = state.scrubTime
                    )

                    SynchronizedGraphScrubber(
                        bundle = res.graphs,
                        scrubTime = state.scrubTime,
                        onScrubTimeChanged = viewModel::onScrubTimeChanged
                    )
                }
            }
        }
    }
}

@Composable
private fun JourneyMetricRow(label: String, value: String) {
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