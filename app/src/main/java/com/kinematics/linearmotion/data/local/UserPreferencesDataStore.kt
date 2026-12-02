package com.kinematics.linearmotion.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kinematics.linearmotion.domain.model.AccelerationUnit
import com.kinematics.linearmotion.domain.model.DisplacementUnit
import com.kinematics.linearmotion.domain.model.TimeUnit
import com.kinematics.linearmotion.domain.model.UnitSystem
import com.kinematics.linearmotion.domain.model.VelocityUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kinematicsPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kinematics_preferences"
)

data class UserPreferences(
    val defaultUnitSystem: UnitSystem = UnitSystem(),
    val significantFigures: Int = 4,
    val standardGravity: Double = 9.80665,
    val showAreaShading: Boolean = true,
    val autoExpandDerivations: Boolean = true
)

class UserPreferencesDataStore(context: Context) {

    private val dataStore = context.applicationContext.kinematicsPreferencesDataStore
    private val defaultUnits = UnitSystem()

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        val sUnit = prefs[KEY_DISPLACEMENT_UNIT]?.let { raw ->
            DisplacementUnit.entries.find { it.name == raw }
        } ?: defaultUnits.displacementUnit

        val vUnit = prefs[KEY_VELOCITY_UNIT]?.let { raw ->
            VelocityUnit.entries.find { it.name == raw }
        } ?: defaultUnits.velocityUnit

        val aUnit = prefs[KEY_ACCELERATION_UNIT]?.let { raw ->
            AccelerationUnit.entries.find { it.name == raw }
        } ?: defaultUnits.accelerationUnit

        val tUnit = prefs[KEY_TIME_UNIT]?.let { raw ->
            TimeUnit.entries.find { it.name == raw }
        } ?: defaultUnits.timeUnit

        UserPreferences(
            defaultUnitSystem = UnitSystem(
                displacementUnit = sUnit,
                velocityUnit = vUnit,
                accelerationUnit = aUnit,
                timeUnit = tUnit
            ),
            significantFigures = prefs[KEY_SIG_FIGS] ?: 4,
            standardGravity = prefs[KEY_STANDARD_GRAVITY] ?: 9.80665,
            showAreaShading = prefs[KEY_SHOW_AREA_SHADING] ?: true,
            autoExpandDerivations = prefs[KEY_AUTO_EXPAND_DERIVATIONS] ?: true
        )
    }

    suspend fun setDisplacementUnit(unit: DisplacementUnit) {
        dataStore.edit { it[KEY_DISPLACEMENT_UNIT] = unit.name }
    }

    suspend fun setVelocityUnit(unit: VelocityUnit) {
        dataStore.edit { it[KEY_VELOCITY_UNIT] = unit.name }
    }

    suspend fun setAccelerationUnit(unit: AccelerationUnit) {
        dataStore.edit { it[KEY_ACCELERATION_UNIT] = unit.name }
    }

    suspend fun setTimeUnit(unit: TimeUnit) {
        dataStore.edit { it[KEY_TIME_UNIT] = unit.name }
    }

    suspend fun setSignificantFigures(sigFigs: Int) {
        dataStore.edit { it[KEY_SIG_FIGS] = sigFigs.coerceIn(2, 6) }
    }

    suspend fun setStandardGravity(g: Double) {
        dataStore.edit { it[KEY_STANDARD_GRAVITY] = g }
    }

    suspend fun setShowAreaShading(enabled: Boolean) {
        dataStore.edit { it[KEY_SHOW_AREA_SHADING] = enabled }
    }

    suspend fun setAutoExpandDerivations(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_EXPAND_DERIVATIONS] = enabled }
    }

    private companion object {
        val KEY_DISPLACEMENT_UNIT = stringPreferencesKey("displacement_unit")
        val KEY_VELOCITY_UNIT = stringPreferencesKey("velocity_unit")
        val KEY_ACCELERATION_UNIT = stringPreferencesKey("acceleration_unit")
        val KEY_TIME_UNIT = stringPreferencesKey("time_unit")
        val KEY_SIG_FIGS = intPreferencesKey("significant_figures")
        val KEY_STANDARD_GRAVITY = doublePreferencesKey("standard_gravity")
        val KEY_SHOW_AREA_SHADING = booleanPreferencesKey("show_area_shading")
        val KEY_AUTO_EXPAND_DERIVATIONS = booleanPreferencesKey("auto_expand_derivations")
    }
}