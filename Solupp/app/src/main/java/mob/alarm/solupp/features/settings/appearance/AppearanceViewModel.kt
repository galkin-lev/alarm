package mob.alarm.solupp.features.settings.appearance

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mob.alarm.solupp.core.ui.theme.model.ThemeMode
import mob.alarm.solupp.features.settings.data.AppearanceRepository
import mob.alarm.solupp.features.settings.data.AppState

sealed interface AppearanceEvent {
    data class ThemeModeChanged(val mode: ThemeMode) : AppearanceEvent
    data class PresetChanged(val preset: String) : AppearanceEvent
    data class OpacityChanged(val opacity: Float) : AppearanceEvent
    data class AlarmImgChanged(val img: String) : AppearanceEvent
    data class AlarmImgAdded(val img: String) : AppearanceEvent
    data class AlarmImgRemoved(val img: String) : AppearanceEvent

    data class GradientToggle(val gradient: Boolean): AppearanceEvent
}

class AppearanceViewModel(
    private val repository: AppearanceRepository,
) : ViewModel() {

    // ✅ Start with loading = true
    private val _uiState = MutableStateFlow(AppState(isLoading = true))
    val uiState: StateFlow<AppState> = _uiState.asStateFlow()  // ← Expose THIS

    init {
        viewModelScope.launch {
            // ✅ Collect from repository and update _uiState
            repository.appearanceFlow.collect { state ->
                Log.d("AppearanceVM", "Received state: themeMode=${state.themeMode}")
                _uiState.value = state.copy(isLoading = false)  // ✅ Set loading = false
            }
        }
    }

    fun onEvent(event: AppearanceEvent) {
        Log.d("AppearanceVM", "onEvent: $event")
        viewModelScope.launch {
            val currentState = uiState.value

            when (event) {
                is AppearanceEvent.ThemeModeChanged -> {
                    if (currentState.themeMode != event.mode) {
                        Log.d("AppearanceVM", "Updating theme mode to: ${event.mode}")
                        repository.updateAppearance(themeMode = event.mode)
                    }
                }
                is AppearanceEvent.PresetChanged -> {
                    if (currentState.selectedPresetId != event.preset) {
                        repository.updateAppearance(selectedPresetId = event.preset)
                    }
                }
                is AppearanceEvent.OpacityChanged -> {
                    if (currentState.surfaceOpacity != event.opacity) {
                        repository.updateAppearance(surfaceOpacity = event.opacity)
                    }
                }
                is AppearanceEvent.GradientToggle -> {
                    repository.updateAppearance(gradient = !currentState.gradient)
                }
                is AppearanceEvent.AlarmImgChanged -> {
                    val newSelection = if (currentState.alarmImg == event.img) {
                        "" // Deselect
                    } else {
                        event.img // Select this image
                    }
                    Log.d("AppearanceVM", "Changing selection to: '$newSelection'")
                    repository.updateAppearance(alarmImg = newSelection)
                }
                is AppearanceEvent.AlarmImgAdded -> {
                    if (!currentState.alarmImgList.contains(event.img)) {
                        val newList = currentState.alarmImgList + event.img
                        repository.updateAppearance(alarmImgList = newList)
                    }
                }
                is AppearanceEvent.AlarmImgRemoved -> {
                    val newList = currentState.alarmImgList.filter { it != event.img }
                    Log.d("AppearanceVM", "Removing image: ${event.img}")
                    val newSelected = if (currentState.alarmImg == event.img) {
                        "" // Just deselect
                    } else {
                        currentState.alarmImg // Keep existing selection
                    }
                    repository.updateAppearance(
                        alarmImgList = newList,
                        alarmImg = newSelected
                    )
                    repository.deleteAlarmImage(event.img)
                }
            }
        }
    }
}