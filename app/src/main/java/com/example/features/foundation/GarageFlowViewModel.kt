package com.example.features.foundation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app.router.FoundationTab
import com.example.core.errors.AppResult
import com.example.core.services.ServiceRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FoundationUiState(
    val selectedTab: FoundationTab = FoundationTab.OVERVIEW,
    val glassEffectsEnabled: Boolean = true,
    val demoEmail: String = "",
    val demoEmailError: String? = null,
    val demoWorkshopCode: String = "GF-BAY-01",
    val isTestingConnection: Boolean = false,
    val lastConnectionMessage: String? = null,
    val snackbarMessage: String? = null
)

class GarageFlowViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(FoundationUiState())
    val uiState: StateFlow<FoundationUiState> = _uiState.asStateFlow()

    fun selectTab(tab: FoundationTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setGlassEffectsEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(
                glassEffectsEnabled = enabled,
                snackbarMessage = if (enabled) {
                    "Glassmorphism effects enabled"
                } else {
                    "Performance fallback mode enabled"
                }
            )
        }
    }

    fun onDemoEmailChange(value: String) {
        val error = when {
            value.isBlank() -> null
            !value.contains("@") || !value.contains(".") -> "Enter a valid work email address"
            else -> null
        }
        _uiState.update { it.copy(demoEmail = value, demoEmailError = error) }
    }

    fun onDemoWorkshopCodeChange(value: String) {
        _uiState.update { it.copy(demoWorkshopCode = value.uppercase()) }
    }

    fun testFirebaseServiceContract() {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConnection = true, lastConnectionMessage = null) }
            val result = ServiceRegistry.garageRepository.fetchGarageMetadata("garage_foundation")
            when (result) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            lastConnectionMessage = "Connected to Firebase."
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            lastConnectionMessage = result.failure.userMessage,
                            snackbarMessage = "${result.failure.technicalCode}: ${result.failure.userMessage}"
                        )
                    }
                }
            }
        }
    }

    fun postMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
