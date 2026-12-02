package com.kinematics.linearmotion.ui.screens.twoparticle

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kinematics.linearmotion.ui.components.DualParticleCanvasView
import com.kinematics.linearmotion.ui.components.StepByStepSolutionCard
import kotlin.math.abs

@Composable
fun TwoParticleScreen(
    viewModel: TwoParticleViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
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
                    text = "Chase & Encounter",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Compare two 1D trajectories and find exact meeting points",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val encounters = state.result?.solution?.encounters
            val (badgeBg, badgeFg, badgeLabel) = when {
                state.errorMessage != null -> Triple(
                    MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.colorScheme.onErrorContainer,
                    "Invalid"
                )
                encounters == null -> Triple(
                    MaterialTheme.colorScheme.surfaceVariant,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    "—"
                )
                encounters.isEmpty() -> Triple(
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer,
                    "No Meet"
                )
                encounters.size == 1 -> Triple(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    "1 Meeting"
                )
                else -> Triple(
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                    "${encounters.size} Meetings"
                )
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = badgeBg
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Classic Scenarios
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(onClick = viewModel::applyPoliceChasePreset, label = { Text("Police Chase (Delayed)") })
            AssistChip(onClick = viewModel::applyDoublePassPreset, label = { Text("Double Pass (2 Roots)") })
            AssistChip(onClick = viewModel::applyHeadOnPreset, label = { Text("Head-On Trains") })
            AssistChip(onClick = viewModel::applyNearMissPreset, label = { Text("Near Miss") })
        }

        // Particle A Card
        ParticleParameterCard(
            title = state.nameA,
            accentColor = Color(0xFF0284C7),
            x0Text = state.x0AText,
            uText = state.uAText,
            aText = state.aAText,
            t0Text = state.t0AText,
            onX0Changed = viewModel::onX0AChanged,
            onUChanged = viewModel::onUAChanged,
            onAChanged = viewModel::onAAChanged,
            onT0Changed = viewModel::onT0AChanged
        )

        // Particle B Card
        ParticleParameterCard(
            title = state.nameB,
            accentColor = Color(0xFFD97706),
            x0Text = state.x0BText,
            uText = state.uBText,
            aText = state.aBText,
            t0Text = state.t0BText,
            onX0Changed = viewModel::onX0BChanged,
            onUChanged = viewModel::onUBChanged,
            onAChanged = viewModel::onABChanged,
            onT0Changed = viewModel::onT0BChanged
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

            // Encounter / Closest Approach Summary Card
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
                    Text(
                        text = if (sol.encounters.isNotEmpty()) "Encounter Outcome" else "Closest Approach Outcome",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (sol.encounters.isEmpty()) {
                        Text(
                            text = "Trajectories do not intersect for t ≥ ${TwoParticleViewModel.fmt(maxOf(sol.scenario.particleA.startTime, sol.scenario.particleB.startTime), sf)} s.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MetricLine(
                            "Minimum Separation (d_min)",
                            "${TwoParticleViewModel.fmt(sol.closestApproachDistance, sf)} m"
                        )
                        MetricLine(
                            "Time of Closest Approach",
                            "${TwoParticleViewModel.fmt(sol.closestApproachTime, sf)} s"
                        )
                    } else {
                        sol.encounters.forEachIndexed { idx, ev ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            }
                            if (sol.encounters.size > 1) {
                                Text(
                                    text = "Encounter #${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            MetricLine("Meeting Time (t)", "${TwoParticleViewModel.fmt(ev.time, sf)} s")
                            MetricLine("Meeting Position (x)", "${TwoParticleViewModel.fmt(ev.position, sf)} m")
                            MetricLine(
                                "${sol.scenario.particleA.name} Velocity",
                                "${TwoParticleViewModel.fmt(ev.particleAVelocity, sf)} m/s"
                            )
                            MetricLine(
                                "${sol.scenario.particleB.name} Velocity",
                                "${TwoParticleViewModel.fmt(ev.particleBVelocity, sf)} m/s"
                            )
                            MetricLine(
                                "Closing / Passing Speed |v_rel|",
                                "${TwoParticleViewModel.fmt(abs(ev.relativeVelocity), sf)} m/s"
                            )
                        }
                    }
                }
            }

            // Dual-Curve Position vs Time Canvas + Scrubber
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
                    Text(
                        text = "Dual Trajectory x(t) Plot",
                        style = MaterialTheme.typography.titleMedium
                    )

                    DualParticleCanvasView(
                        solution = sol,
                        maxTime = state.maxTime,
                        scrubTime = state.scrubTime,
                        onScrubTimeChanged = viewModel::onScrubTimeChanged
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Inspect Time: t = ${TwoParticleViewModel.fmt(state.scrubTime, sf)} s",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.primary
                        )
                        sol.encounters.firstOrNull()?.let { firstMeet ->
                            AssistChip(
                                onClick = { viewModel.onScrubTimeChanged(firstMeet.time) },
                                label = { Text("Jump to Meet") }
                            )
                        }
                    }

                    Slider(
                        value = state.scrubTime.toFloat().coerceIn(0f, state.maxTime.toFloat().coerceAtLeast(1f)),
                        onValueChange = { viewModel.onScrubTimeChanged(it.toDouble()) },
                        valueRange = 0f..state.maxTime.toFloat().coerceAtLeast(1f)
                    )

                    state.readoutAt(state.scrubTime)?.let { snap ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        MetricLine(
                            "${sol.scenario.particleA.name} (x, v)",
                            "${TwoParticleViewModel.fmt(snap.positionA, sf)} m, ${TwoParticleViewModel.fmt(snap.velocityA, sf)} m/s"
                        )
                        MetricLine(
                            "${sol.scenario.particleB.name} (x, v)",
                            "${TwoParticleViewModel.fmt(snap.positionB, sf)} m, ${TwoParticleViewModel.fmt(snap.velocityB, sf)} m/s"
                        )
                        MetricLine(
                            "Instantaneous Gap |x_A - x_B|",
                            "${TwoParticleViewModel.fmt(snap.separation, sf)} m"
                        )
                    }
                }
            }

            StepByStepSolutionCard(
                steps = sol.steps,
                initiallyExpanded = state.autoExpandDerivations
            )
        }
    }
}

@Composable
private fun ParticleParameterCard(
    title: String,
    accentColor: Color,
    x0Text: String,
    uText: String,
    aText: String,
    t0Text: String,
    onX0Changed: (String) -> Unit,
    onUChanged: (String) -> Unit,
    onAChanged: (String) -> Unit,
    onT0Changed: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactParamField(
                    label = "x₀ (m)",
                    value = x0Text,
                    onValueChange = onX0Changed,
                    modifier = Modifier.weight(1f)
                )
                CompactParamField(
                    label = "u (m/s)",
                    value = uText,
                    onValueChange = onUChanged,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactParamField(
                    label = "a (m/s²)",
                    value = aText,
                    onValueChange = onAChanged,
                    modifier = Modifier.weight(1f)
                )
                CompactParamField(
                    label = "Start t₀ (s)",
                    value = t0Text,
                    onValueChange = onT0Changed,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CompactParamField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

@Composable
private fun MetricLine(label: String, value: String) {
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