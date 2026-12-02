package com.kinematics.linearmotion.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.kinematics.linearmotion.domain.usecase.KinematicGraphBundle
import com.kinematics.linearmotion.ui.screens.graphs.GraphExplorerScreen
import com.kinematics.linearmotion.ui.screens.graphs.ReverseGraphScreen
import com.kinematics.linearmotion.ui.screens.multistage.MultiStageScreen
import com.kinematics.linearmotion.ui.screens.practice.PracticeQuizScreen
import com.kinematics.linearmotion.ui.screens.settings.SettingsScreen
import com.kinematics.linearmotion.ui.screens.suvat.SuvatSolverScreen
import com.kinematics.linearmotion.ui.screens.twoparticle.TwoParticleScreen
import com.kinematics.linearmotion.ui.screens.vertical.VerticalMotionScreen

enum class PrimaryTab(val label: String, val icon: ImageVector) {
    SUVAT("SUVAT", Icons.Default.Edit),
    GRAVITY("Gravity", Icons.Default.PlayArrow),
    STAGES("Stages", Icons.AutoMirrored.Filled.List),
    GRAPHS("Graphs", Icons.Default.Info),
    DRILL("Drill", Icons.Default.Check)
}

private enum class SecondaryScreen {
    NONE,
    TWO_PARTICLE,
    REVERSE_GRAPH,
    SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KinematicsNavHost() {
    var currentTab by remember { mutableStateOf(PrimaryTab.SUVAT) }
    var secondaryScreen by remember { mutableStateOf(SecondaryScreen.NONE) }
    var sharedGraphBundle by remember { mutableStateOf<KinematicGraphBundle?>(null) }

    BackHandler(enabled = secondaryScreen != SecondaryScreen.NONE) {
        secondaryScreen = SecondaryScreen.NONE
    }

    val openGraphExplorer: (KinematicGraphBundle) -> Unit = { bundle ->
        sharedGraphBundle = bundle
        secondaryScreen = SecondaryScreen.NONE
        currentTab = PrimaryTab.GRAPHS
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val titleText = when (secondaryScreen) {
                        SecondaryScreen.TWO_PARTICLE -> "Two-Particle Chase"
                        SecondaryScreen.REVERSE_GRAPH -> "v-t Graph Builder"
                        SecondaryScreen.SETTINGS -> "Preferences"
                        SecondaryScreen.NONE -> "Linear Kinematics Lab"
                    }
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    if (secondaryScreen != SecondaryScreen.NONE) {
                        IconButton(onClick = { secondaryScreen = SecondaryScreen.NONE }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    if (secondaryScreen == SecondaryScreen.NONE) {
                        TextButton(onClick = { secondaryScreen = SecondaryScreen.TWO_PARTICLE }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = "Two-Particle Chase"
                            )
                            Text(
                                text = "Chase",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        IconButton(onClick = { secondaryScreen = SecondaryScreen.SETTINGS }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            if (secondaryScreen == SecondaryScreen.NONE) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    PrimaryTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (secondaryScreen) {
                SecondaryScreen.TWO_PARTICLE -> TwoParticleScreen()
                SecondaryScreen.REVERSE_GRAPH -> ReverseGraphScreen()
                SecondaryScreen.SETTINGS -> SettingsScreen()
                SecondaryScreen.NONE -> {
                    when (currentTab) {
                        PrimaryTab.SUVAT -> SuvatSolverScreen(
                            onOpenGraphExplorer = openGraphExplorer
                        )
                        PrimaryTab.GRAVITY -> VerticalMotionScreen(
                            onOpenGraphExplorer = openGraphExplorer
                        )
                        PrimaryTab.STAGES -> MultiStageScreen(
                            onOpenGraphExplorer = openGraphExplorer
                        )
                        PrimaryTab.GRAPHS -> GraphExplorerScreen(
                            externalBundle = sharedGraphBundle,
                            onOpenReverseGraphBuilder = {
                                secondaryScreen = SecondaryScreen.REVERSE_GRAPH
                            }
                        )
                        PrimaryTab.DRILL -> PracticeQuizScreen()
                    }
                }
            }
        }
    }
}