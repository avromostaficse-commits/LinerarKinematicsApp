package com.kinematics.linearmotion.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kinematics.linearmotion.domain.model.StageMotionType

data class EditableStageUiModel(
    val id: Int,
    val label: String,
    val motionType: StageMotionType,
    val displacementText: String = "",
    val initialVelocityText: String = "",
    val finalVelocityText: String = "",
    val accelerationText: String = "",
    val timeText: String = ""
)

@Composable
fun StageTimelineEditor(
    stages: List<EditableStageUiModel>,
    onStageUpdated: (Int, EditableStageUiModel) -> Unit,
    onAddStage: () -> Unit,
    onRemoveStage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        stages.forEachIndexed { index, stage ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedTextField(
                            value = stage.label,
                            onValueChange = { onStageUpdated(index, stage.copy(label = it)) },
                            singleLine = true,
                            label = { Text("Stage ${index + 1} Name") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )

                        if (stages.size > 1) {
                            IconButton(onClick = { onRemoveStage(index) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove stage ${index + 1}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    UnitSelectorDropdown(
                        label = "Motion Type",
                        options = StageMotionType.entries,
                        selectedOption = stage.motionType,
                        optionLabel = { it.displayName },
                        onOptionSelected = { newType ->
                            onStageUpdated(index, stage.copy(motionType = newType))
                        }
                    )

                    if (index > 0 && stage.initialVelocityText.isBlank()) {
                        Text(
                            text = "Initial velocity (u) automatically chains from Stage $index final velocity unless overridden.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SuvatVariableInputField(
                            symbol = "u",
                            label = "Init Vel",
                            valueText = stage.initialVelocityText,
                            unitSymbol = "m/s",
                            onValueChange = { onStageUpdated(index, stage.copy(initialVelocityText = it)) },
                            modifier = Modifier.weight(1f)
                        )
                        SuvatVariableInputField(
                            symbol = "v",
                            label = "Final Vel",
                            valueText = stage.finalVelocityText,
                            unitSymbol = "m/s",
                            onValueChange = { onStageUpdated(index, stage.copy(finalVelocityText = it)) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SuvatVariableInputField(
                            symbol = "a",
                            label = "Accel",
                            valueText = stage.accelerationText,
                            unitSymbol = "m/s²",
                            onValueChange = { onStageUpdated(index, stage.copy(accelerationText = it)) },
                            modifier = Modifier.weight(1f)
                        )
                        SuvatVariableInputField(
                            symbol = "t",
                            label = "Duration",
                            valueText = stage.timeText,
                            unitSymbol = "s",
                            onValueChange = { onStageUpdated(index, stage.copy(timeText = it)) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    SuvatVariableInputField(
                        symbol = "s",
                        label = "Stage Displacement",
                        valueText = stage.displacementText,
                        unitSymbol = "m",
                        onValueChange = { onStageUpdated(index, stage.copy(displacementText = it)) }
                    )
                }
            }
        }

        FilledTonalButton(
            onClick = onAddStage,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "  Add Motion Stage",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}