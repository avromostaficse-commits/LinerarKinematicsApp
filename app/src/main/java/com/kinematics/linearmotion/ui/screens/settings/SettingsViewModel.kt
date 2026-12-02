package com.kinematics.linearmotion.ui.screens.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kinematics.linearmotion.data.local.UserPreferencesDataStore
import com.kinematics.linearmotion.domain.model.AccelerationUnit
import com.kinematics.linearmotion.domain.model.DisplacementUnit
import com.kinematics.linearmotion.domain.model.TimeUnit
import com.kinematics.linearmotion.domain.model.UnitSystem
import com.kinematics.linearmotion.domain.model.VelocityUnit
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val defaultUnitSystem: UnitSystem = UnitSystem(),
    val significantFigures: Int = 4,
    val standardGravity: Double = 9.80665,
    val showAreaShading: Boolean = true,
    val autoExpandDerivations: Boolean = true
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesStore = UserPreferencesDataStore(application)

    val uiState: StateFlow<SettingsUiState> = preferencesStore.preferencesFlow
        .map { prefs ->
            SettingsUiState(
                defaultUnitSystem = prefs.defaultUnitSystem,
                significantFigures = prefs.significantFigures,
                standardGravity = prefs.standardGravity,
                showAreaShading = prefs.showAreaShading,
                autoExpandDerivations = prefs.autoExpandDerivations
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SettingsUiState()
        )

    fun onDisplacementUnitChanged(unit: DisplacementUnit) {
        viewModelScope.launch { preferencesStore.setDisplacementUnit(unit) }
    }

    fun onVelocityUnitChanged(unit: VelocityUnit) {
        viewModelScope.launch { preferencesStore.setVelocityUnit(unit) }
    }

    fun onAccelerationUnitChanged(unit: AccelerationUnit) {
        viewModelScope.launch { preferencesStore.setAccelerationUnit(unit) }
    }

    fun onTimeUnitChanged(unit: TimeUnit) {
        viewModelScope.launch { preferencesStore.setTimeUnit(unit) }
    }

    fun onSignificantFiguresChanged(sigFigs: Int) {
        viewModelScope.launch { preferencesStore.setSignificantFigures(sigFigs) }
    }

    fun onStandardGravityChanged(g: Double) {
        viewModelScope.launch { preferencesStore.setStandardGravity(g) }
    }

    fun onShowAreaShadingChanged(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setShowAreaShading(enabled) }
    }

    fun onAutoExpandDerivationsChanged(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setAutoExpandDerivations(enabled) }
    }
}