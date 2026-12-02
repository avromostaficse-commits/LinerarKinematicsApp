package com.kinematics.linearmotion.ui.screens.vertical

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
import androidx.compose.material3.Switch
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
import com.kinematics.linearmotion.domain.usecase.KinematicGraphBundle
import com.kinematics.linearmotion.ui.components.KinematicCanvasView
import com.kinematics.linearmotion.ui.components.StepByStepSolutionCard
import com.kinematics.linearmotion.ui.components.SuvatVariableInputField
import com.kinematics.linearmotion.ui.components.SynchronizedGraphScrubber
import com.kinematics.linearmotion.ui.theme.DisplacementCurveColor
import com.kinematics.linearmotion.ui.theme.VelocityCurveColor

@Composable
fun VerticalMotionScreen(
    onOpenGraphExplorer: (KinematicGraphBundle) -> Unit = {},
    viewModel: VerticalMotionViewModel = viewModel()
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
            text = "Free Fall & Vertical Throw",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Model 1D vertical trajectories under uniform gravitational acceleration",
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
                onClick = { viewModel.applyPreset("45", "0", "0", "", "") },
                label = { Text("Drop from 45 m") }
            )
            AssistChip(
                onClick = { viewModel.applyPreset("0", "", "25", "0", "") },
                label = { Text("Upward 25 m/s Apex") }
            )
            AssistChip(
                onClick = { viewModel.applyPreset("15", "", "12", "", "3") },
                label = { Text("Cliff Launch (3 s)") }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GravityPreset.entries.forEach { preset ->
                FilterChip(
                    selected = state.gravityPreset == preset,
                    onClick = { viewModel.onGravityPresetSelected(preset) },
                    label = { Text(preset.label) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SuvatVariableInputField(
                symbol = "g",
                label = "Gravity |g|",
                valueText = state.customGravityText,
                unitSymbol = "m/s²",
                onValueChange = viewModel::onCustomGravityChanged,
                modifier = Modifier.weight(1f)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (state.upwardPositive) "Up = +y" else "Down = +y",
                    style = MaterialTheme.typography.labelLarge
                )
                Switch(
                    checked = state.upwardPositive,
                    onCheckedChange = viewModel::onUpwardPositiveChanged
                )
            }
        }

        SuvatVariableInputField(
            symbol = "y₀",
            label = "Initial Height",
            valueText = state.initialHeightText,
            unitSymbol = "m",
            onValueChange = viewModel::onInitialHeightChanged
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SuvatVariableInputField(
                symbol = "u",
                label = "Launch Vel",
                valueText = state.initialVelocityText,
                unitSymbol = "m/s",
                onValueChange = viewModel::onInitialVelocityChanged,
                modifier = Modifier.weight(1f)
            )
            SuvatVariableInputField(
                symbol = "v",
                label = "Final Vel",
                valueText = state.finalVelocityText,
                unitSymbol = "m/s",
                onValueChange = viewModel::onFinalVelocityChanged,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SuvatVariableInputField(
                symbol = "y",
                label = "Target Height",
                valueText = state.targetHeightText,
                unitSymbol = "m",
                onValueChange = viewModel::onTargetHeightChanged,
                modifier = Modifier.weight(1f)
            )
            SuvatVariableInputField(
                symbol = "t",
                label = "Flight Time",
                valueText = state.timeText,
                unitSymbol = "s",
                onValueChange = viewModel::onTimeChanged,
                modifier = Modifier.weight(1f)
            )
        }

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
                        text = "Vertical Trajectory Telemetry",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    VerticalMetric("Maximum Height (y_max)", "${VerticalMotionViewModel.fmt(sol.maxHeight)} m")
                    VerticalMetric("Time to Apex (t_apex)", sol.timeToApex?.let { "${VerticalMotionViewModel.fmt(it)} s" } ?: "—")
                    VerticalMetric("Final Height (y)", "${VerticalMotionViewModel.fmt(sol.finalHeight)} m")
                    VerticalMetric("Ground Flight Time", sol.totalFlightTimeToGround?.let { "${VerticalMotionViewModel.fmt(it)} s" } ?: "—")
                    VerticalMetric("Ground Impact Velocity", sol.impactVelocity?.let { "${VerticalMotionViewModel.fmt(it)} m/s" } ?: "—")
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
                            text = "Altitude y(t) & Velocity v(t)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Button(
                            onClick = { onOpenGraphExplorer(res.graphs) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("All 4 Graphs")
                        }
                    }

                    Text(
                        text = "Height vs. Time y(t) [m]",
                        style = MaterialTheme.typography.labelLarge,
                        color = DisplacementCurveColor
                    )
                    KinematicCanvasView(
                        dataset = res.graphs.displacementTime,
                        canvasHeight = 180.dp,
                        curveColor = DisplacementCurveColor,
                        scrubTime = state.scrubTime,
                        onScrubTimeChanged = viewModel::onScrubTimeChanged
                    )

                    Text(
                        text = "Velocity vs. Time v(t) [m/s]",
                        style = MaterialTheme.typography.labelLarge,
                        color = VelocityCurveColor
                    )
                    KinematicCanvasView(
                        dataset = res.graphs.velocityTime,
                        canvasHeight = 180.dp,
                        curveColor = VelocityCurveColor,
                        scrubTime = state.scrubTime,
                        onScrubTimeChanged = viewModel::onScrubTimeChanged
                    )

                    SynchronizedGraphScrubber(
                        bundle = res.graphs,
                        scrubTime = state.scrubTime,
                        onScrubTimeChanged = viewModel::onScrubTimeChanged
                    )
                }
            }

            StepByStepSolutionCard(steps = sol.suvatSolution.steps)
        }
    }
}

@Composable
private fun VerticalMetric(label: String, value: String) {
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