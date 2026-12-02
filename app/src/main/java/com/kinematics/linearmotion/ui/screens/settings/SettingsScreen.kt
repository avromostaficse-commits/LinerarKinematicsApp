package com.kinematics.linearmotion.ui.screens.settings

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kinematics.linearmotion.domain.model.AccelerationUnit
import com.kinematics.linearmotion.domain.model.DisplacementUnit
import com.kinematics.linearmotion.domain.model.TimeUnit
import com.kinematics.linearmotion.domain.model.VelocityUnit
import com.kinematics.linearmotion.ui.components.UnitSelectorDropdown

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel()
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
            text = "Physics & Lab Preferences",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Configure SI/imperial defaults, rounding precision, and graph overlays",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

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
                    text = "Default Unit System",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UnitSelectorDropdown(
                        label = "s",
                        options = DisplacementUnit.entries,
                        selectedOption = state.defaultUnitSystem.displacementUnit,
                        optionLabel = { it.symbol },
                        onOptionSelected = viewModel::onDisplacementUnitChanged
                    )
                    UnitSelectorDropdown(
                        label = "u,v",
                        options = VelocityUnit.entries,
                        selectedOption = state.defaultUnitSystem.velocityUnit,
                        optionLabel = { it.symbol },
                        onOptionSelected = viewModel::onVelocityUnitChanged
                    )
                    UnitSelectorDropdown(
                        label = "a",
                        options = AccelerationUnit.entries,
                        selectedOption = state.defaultUnitSystem.accelerationUnit,
                        optionLabel = { it.symbol },
                        onOptionSelected = viewModel::onAccelerationUnitChanged
                    )
                    UnitSelectorDropdown(
                        label = "t",
                        options = TimeUnit.entries,
                        selectedOption = state.defaultUnitSystem.timeUnit,
                        optionLabel = { it.symbol },
                        onOptionSelected = viewModel::onTimeUnitChanged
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
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Numerical Precision & Gravity",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Significant Figures",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 4, 5).forEach { sig ->
                        FilterChip(
                            selected = state.significantFigures == sig,
                            onClick = { viewModel.onSignificantFiguresChanged(sig) },
                            label = { Text("$sig sig figs") }
                        )
                    }
                }

                Text(
                    text = "Standard Earth Gravity (g)",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        9.80665 to "9.807 m/s² (SI)",
                        9.81 to "9.81 m/s² (Textbook)",
                        10.0 to "10.0 m/s² (Exam)"
                    ).forEach { (gVal, label) ->
                        FilterChip(
                            selected = state.standardGravity == gVal,
                            onClick = { viewModel.onStandardGravityChanged(gVal) },
                            label = { Text(label) }
                        )
                    }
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
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Visualization Defaults",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                SettingSwitchRow(
                    title = "Shade Area Under Curves",
                    subtitle = "Highlight ∫v dt and ∫a dt regions by default",
                    checked = state.showAreaShading,
                    onCheckedChange = viewModel::onShowAreaShadingChanged
                )
                SettingSwitchRow(
                    title = "Auto-Expand Step Derivations",
                    subtitle = "Show algebraic SUVAT equations immediately upon solving",
                    checked = state.autoExpandDerivations,
                    onCheckedChange = viewModel::onAutoExpandDerivationsChanged
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}