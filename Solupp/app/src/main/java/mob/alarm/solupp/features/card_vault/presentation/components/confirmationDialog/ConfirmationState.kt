package mob.alarm.solupp.features.card_vault.presentation.components.confirmationDialog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class ConfirmationState {
    var showConfirmationSheet by mutableStateOf(false)
    var confirmationMessage by mutableStateOf("")
    var pendingAction by mutableStateOf<(() -> Unit)?>(null)
    
    fun showConfirmation(message: String, action: () -> Unit) {
        confirmationMessage = message
        pendingAction = action
        showConfirmationSheet = true
    }
    
    fun dismiss() {
        showConfirmationSheet = false
        pendingAction = null
    }
    
    fun confirm() {
        pendingAction?.invoke()
        pendingAction = null
        showConfirmationSheet = false
    }
}