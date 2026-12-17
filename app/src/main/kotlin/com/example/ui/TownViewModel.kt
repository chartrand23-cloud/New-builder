package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.audio.SoundEngine
import com.example.game.BuildingType
import com.example.game.GameEngine
import com.example.game.HudUiState
import com.example.game.MinimapSnapshot
import com.example.game.FloatUi
import kotlinx.coroutines.flow.StateFlow

class TownViewModel : ViewModel() {
    val sound = SoundEngine()
    val engine = GameEngine(sound)

    val hudState: StateFlow<HudUiState> = engine.hudState
    val floatsState: StateFlow<List<FloatUi>> = engine.floatsState
    val minimapState: StateFlow<MinimapSnapshot> = engine.minimapState

    fun onStartClick() = engine.startGame()
    fun onHelpClick() = engine.openHelp()
    fun onCloseHelp() = engine.closeHelp()
    fun onKeepBuildingClick() = engine.dismissWin()
    fun onToggleSound() = engine.toggleSound()
    fun onToggleBuild() = engine.toggleBuildOpen()
    fun onToggleResearch() = engine.toggleTechOpen()
    fun onBuildCardClick(type: BuildingType) = engine.onBuildCardClick(type)
    fun onConfirmBuild() = engine.confirmPlacing()
    fun onCancelBuild() = engine.cancelPlacing(reopenBuild = true)
    fun onStartResearch(techId: String) = engine.startResearch(techId)
    fun onSelectionAction(actionId: String) = engine.onSelectionAction(actionId)
    fun onZoomIn() = engine.zoomBy(0.82f)
    fun onZoomOut() = engine.zoomBy(1.22f)
    fun onRotateLeft() = engine.rotateBy(0.45f)
    fun onRotateRight() = engine.rotateBy(-0.45f)
    fun onHomeClick() = engine.resetCameraHome()
    fun onMinimapTap(nx: Float, nz: Float) = engine.jumpCameraTo(nx, nz)
    fun handleBack(): Boolean = engine.handleBackPress()

    override fun onCleared() {
        super.onCleared()
        sound.release()
    }
}
