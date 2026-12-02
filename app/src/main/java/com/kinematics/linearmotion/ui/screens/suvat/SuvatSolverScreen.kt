package com.kinematics.linearmotion.ui.screens.suvat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import com.kinematics.linearmotion.domain.model.AccelerationUnit
import com.kinematics.linearmotion.domain.model.DisplacementUnit
import com.kinematics.linearmotion.domain.model.GraphType
import com.kinematics.linearmotion.domain.model.TimeUnit
import com.kinematics.linearmotion.domain.model.VelocityUnit
import com.kinematics.linearmotion.domain.usecase.KinematicGraphBundle
import com.kinematics.linearmotion.ui.components.GraphLegendAndMetricsBar
import com.kinematics.linearmotion.ui.components.KinematicCanvasView
import com.kinematics.linearmotion.ui.components.StepByStepSolutionCard
import com.kinematics.linearmotion.ui.components.SuvatVariableInputField
import com.kinematics.linearmotion.ui.components.SynchronizedGraphScrubber
import com.kinematics.linearmotion.ui.components.UnitSelectorDropdown

@Composable
fun SuvatSolverScreen(
    onOpenGraphExplorer: (KinematicGraphBundle) -> Unit = {},
    viewModel: SuvatSolverViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val solved = state.result?.displayValues
    val sf = state.significantFigures

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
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
                    text = "1D SUVAT Solver",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Enter 3 known variables (or 4 consistent values) to solve",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val badgeBg = when {
                state.errorMessage != null -> MaterialTheme.colorScheme.errorContainer
                state.enteredCount >= 3 -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val badgeFg = when {
                state.errorMessage != null -> MaterialTheme.colorScheme.onErrorContainer
                state.enteredCount >= 3 -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val badgeText = when {
                state.errorMessage != null -> "${state.enteredCount} Vars • Conflict"
                state.enteredCount >= 3 -> "${state.enteredCount} Known • Solved"
                else -> "${state.enteredCount} / 3 Known"
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = badgeBg
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelLarge,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssistChip(
                onClick = viewModel::saveCurrentProblem,
                enabled = state.result != null,
                leadingIcon = { Icon(Icons.Default.BookmarkAdd, contentDescription = null) },
                label = { Text(if (state.justSavedFeedback) "Saved ✓" else "Save") }
            )
            FilterChip(
                selected = state.showSavedDrawer,
                onClick = viewModel::toggleSavedDrawer,
                leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null) },
                label = { Text("Saved (${state.savedProblems.size})") }
            )
            AssistChip(
                onClick = { viewModel.applyPreset("", "0", "24", "3", "") },
                label = { Text("Accel 0→24 m/s") }
            )
            AssistChip(
                onClick = { viewModel.applyPreset("50", "20", "0", "", "") },
                label = { Text("Emergency Brake") }
            )
            AssistChip(
                onClick = { viewModel.applyPreset("", "12", "", "-4", "6") },
                label = { Text("Direction Reversal") }
            )
            OutlinedButton(onClick = viewModel::clearAll) {
                Text("Clear")
            }
        }

        if (state.showSavedDrawer) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Saved Problems (Tap to Load)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.savedProblems.isEmpty()) {
                        Text(
                            text = "No saved problems yet. Solve a problem and tap Save above.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.savedProblems.forEachIndexed { idx, item ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.loadSavedProblem(item) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = item.summaryLine,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteSavedProblem(item.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete saved problem",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UnitSelectorDropdown(
                label = "s",
                options = DisplacementUnit.entries,
                selectedOption = state.unitSystem.displacementUnit,
                optionLabel = { it.symbol },
                onOptionSelected = viewModel::onDisplacementUnitChanged
            )
            UnitSelectorDropdown(
                label = "u,v",
                options = VelocityUnit.entries,
                selectedOption = state.unitSystem.velocityUnit,
                optionLabel = { it.symbol },
                onOptionSelected = viewModel::onVelocityUnitChanged
            )
            UnitSelectorDropdown(
                label = "a",
                options = AccelerationUnit.entries,
                selectedOption = state.unitSystem.accelerationUnit,
                optionLabel = { it.symbol },
                onOptionSelected = viewModel::onAccelerationUnitChanged
            )
            UnitSelectorDropdown(
                label = "t",
                options = TimeUnit.entries,
                selectedOption = state.unitSystem.timeUnit,
                optionLabel = { it.symbol },
                onOptionSelected = viewModel::onTimeUnitChanged
            )
        }

        SuvatVariableInputField(
            symbol = "s",
            label = "Displacement",
            valueText = state.displacementText,
            unitSymbol = state.unitSystem.displacementUnit.symbol,
            onValueChange = viewModel::onDisplacementChanged,
            solvedPlaceholder = if (state.displacementText.isBlank()) solved?.let { SuvatSolverViewModel.formatNumber(it.displacement, sf) } else null,
            isSolvedOutput = state.displacementText.isBlank() && solved != null
        )

        SuvatVariableInputField(
            symbol = "u",
            label = "Initial Velocity",
            valueText = state.initialVelocityText,
            unitSymbol = state.unitSystem.velocityUnit.symbol,
            onValueChange = viewModel::onInitialVelocityChanged,
            solvedPlaceholder = if (state.initialVelocityText.isBlank()) solved?.let { SuvatSolverViewModel.formatNumber(it.initialVelocity, sf) } else null,
            isSolvedOutput = state.initialVelocityText.isBlank() && solved != null
        )

        SuvatVariableInputField(
            symbol = "v",
            label = "Final Velocity",
            valueText = state.finalVelocityText,
            unitSymbol = state.unitSystem.velocityUnit.symbol,
            onValueChange = viewModel::onFinalVelocityChanged,
            solvedPlaceholder = if (state.finalVelocityText.isBlank()) solved?.let { SuvatSolverViewModel.formatNumber(it.finalVelocity, sf) } else null,
            isSolvedOutput = state.finalVelocityText.isBlank() && solved != null
        )

        SuvatVariableInputField(
            symbol = "a",
            label = "Acceleration",
            valueText = state.accelerationText,
            unitSymbol = state.unitSystem.accelerationUnit.symbol,
            onValueChange = viewModel::onAccelerationChanged,
            solvedPlaceholder = if (state.accelerationText.isBlank()) solved?.let { SuvatSolverViewModel.formatNumber(it.acceleration, sf) } else null,
            isSolvedOutput = state.accelerationText.isBlank() && solved != null
        )

        SuvatVariableInputField(
            symbol = "t",
            label = "Time Interval",
            valueText = state.timeText,
            unitSymbol = state.unitSystem.timeUnit.symbol,
            onValueChange = viewModel::onTimeChanged,
            solvedPlaceholder = if (state.timeText.isBlank()) solved?.let { SuvatSolverViewModel.formatNumber(it.time, sf) } else null,
            isSolvedOutput = state.timeText.isBlank() && solved != null
        )

        state.errorMessage?.let { err ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (state.enteredCount > 3) {
                        OutlinedButton(
                            onClick = viewModel::keepLatestThreeInputs,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Keep Latest 3 & Solve")
                        }
                    }
                }
            }
        }

        state.result?.let { res ->
            val sUnit = state.unitSystem.displacementUnit.symbol
            val vUnit = state.unitSystem.velocityUnit.symbol

            res.siSolution.directionReversal?.let { rev ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Direction Reversal Detected",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "Object momentarily stops and reverses at t = ${SuvatSolverViewModel.formatNumber(rev.reversalTime, sf)} s (s = ${SuvatSolverViewModel.formatNumber(rev.displacementAtReversal, sf)} m).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            res.alternateDisplayValues?.let { alt ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Alternate Quadratic Root: t₂ = ${SuvatSolverViewModel.formatNumber(alt.time, sf)} ${state.unitSystem.timeUnit.symbol} (v₂ = ${SuvatSolverViewModel.formatNumber(alt.finalVelocity, sf)} $vUnit)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(14.dp)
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
                        text = "Kinematic Summary",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    MetricRow("Net Displacement (s)", "${SuvatSolverViewModel.formatNumber(res.displayValues.displacement, sf)} $sUnit")
                    MetricRow("Total Distance Traveled", "${SuvatSolverViewModel.formatNumber(res.displayTotalDistance, sf)} $sUnit")
                    MetricRow("Average Velocity", "${SuvatSolverViewModel.formatNumber(res.displayAverageVelocity, sf)} $vUnit")
                    MetricRow("Average Speed", "${SuvatSolverViewModel.formatNumber(res.displayAverageSpeed, sf)} $vUnit")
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
                            text = "Motion Graphs",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Button(
                            onClick = { onOpenGraphExplorer(res.graphs) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Explore All 4")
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

            StepByStepSolutionCard(
                steps = res.siSolution.steps,
                initiallyExpanded = state.autoExpandDerivations
            )
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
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
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}