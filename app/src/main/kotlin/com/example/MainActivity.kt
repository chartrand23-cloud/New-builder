package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.render.WorldGLSurfaceView
import com.example.ui.BottomActionRow
import com.example.ui.BuildDrawer
import com.example.ui.CameraControlStack
import com.example.ui.FloatingLabelsLayer
import com.example.ui.GoalCard
import com.example.ui.HintPill
import com.example.ui.MinimapCard
import com.example.ui.PlacementBar
import com.example.ui.SelectionPanel
import com.example.ui.StartOverlay
import com.example.ui.TechTreeDrawer
import com.example.ui.ToastBanner
import com.example.ui.TopResourceBar
import com.example.ui.TownViewModel
import com.example.ui.WinOverlay
import com.example.ui.theme.TownBuilderTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TownViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TownBuilderTheme {
                TownBuilderScreen(viewModel)
            }
        }
    }
}

@Composable
fun TownBuilderScreen(viewModel: TownViewModel) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val floats by viewModel.floatsState.collectAsStateWithLifecycle()
    val minimap by viewModel.minimapState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glView = remember { WorldGLSurfaceView(context, viewModel.engine) }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(
        enabled = hud.showWinOverlay ||
            (hud.showHelpOverlay && hud.started) ||
            hud.placingBuilding != null ||
            hud.buildOpen ||
            hud.techOpen ||
            hud.selection.visible
    ) {
        viewModel.handleBack()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compactWidth = maxWidth < 640.dp
        val showHint = !compactWidth || hud.placingBuilding != null

        // Full-bleed 3D OpenGL World
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxSize()
        )

        // Projected 3D->2D floating resource labels
        FloatingLabelsLayer(floats = floats)

        // HUD Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Resource Bar
            TopResourceBar(
                hud = hud,
                compactWidth = compactWidth,
                onToggleSound = viewModel::onToggleSound,
                onHelpClick = viewModel::onHelpClick,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Next Goal Card (top-left below topbar)
            GoalCard(
                goal = hud.goal,
                compactWidth = compactWidth,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 8.dp, top = 56.dp)
            )

            // Hint Pill (top-center below topbar on wider screens or during placement)
            if (showHint && hud.hint.isNotBlank()) {
                HintPill(
                    hint = hud.hint,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 56.dp, start = 8.dp, end = 8.dp)
                )
            }

            // Camera Buttons (top-right below topbar)
            CameraControlStack(
                onZoomIn = viewModel::onZoomIn,
                onZoomOut = viewModel::onZoomOut,
                onRotateLeft = viewModel::onRotateLeft,
                onRotateRight = viewModel::onRotateRight,
                onHome = viewModel::onHomeClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 8.dp, top = 56.dp)
            )

            // Minimap (bottom-right above bottom action row, hidden when drawers open)
            if (!hud.buildOpen && !hud.techOpen) {
                MinimapCard(
                    snapshot = minimap,
                    compactWidth = compactWidth,
                    onJump = viewModel::onMinimapTap,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = 78.dp)
                )
            }

            // Toast Banner
            ToastBanner(
                visible = hud.toastVisible,
                message = hud.toastMsg,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 104.dp, start = 16.dp, end = 16.dp)
            )

            // Bottom Stack: Placement Bar / Selection Panel / Build & Research Drawers / Action Row
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hud.placingBuilding != null) {
                    PlacementBar(
                        placeText = hud.placeText,
                        canConfirm = hud.ghostPlaced && hud.ghostValid,
                        onConfirm = viewModel::onConfirmBuild,
                        onCancel = viewModel::onCancelBuild
                    )
                }

                if (hud.selection.visible && !hud.buildOpen && !hud.techOpen) {
                    SelectionPanel(
                        sel = hud.selection,
                        onAction = viewModel::onSelectionAction,
                        modifier = Modifier
                            .align(Alignment.Start)
                            .padding(end = if (compactWidth) 94.dp else 116.dp)
                    )
                }

                BuildDrawer(
                    visible = hud.buildOpen,
                    cards = hud.buildCards,
                    compactWidth = compactWidth,
                    onCardClick = viewModel::onBuildCardClick
                )

                TechTreeDrawer(
                    visible = hud.techOpen,
                    cards = hud.techCards,
                    researchBusy = hud.researchBusy,
                    compactWidth = compactWidth,
                    onStartResearch = viewModel::onStartResearch
                )

                BottomActionRow(
                    buildOpen = hud.buildOpen,
                    techOpen = hud.techOpen,
                    researchBusy = hud.researchBusy,
                    onToggleBuild = viewModel::onToggleBuild,
                    onToggleResearch = viewModel::onToggleResearch
                )
            }
        }

        // Start / How-to-Play Overlay
        StartOverlay(
            visible = hud.showHelpOverlay,
            startedOnce = hud.started,
            onPlayClick = if (hud.started) viewModel::onCloseHelp else viewModel::onStartClick
        )

        // Grand Town Victory Overlay
        WinOverlay(
            visible = hud.showWinOverlay,
            winText = hud.winText,
            onKeepBuilding = viewModel::onKeepBuildingClick
        )
    }
}
