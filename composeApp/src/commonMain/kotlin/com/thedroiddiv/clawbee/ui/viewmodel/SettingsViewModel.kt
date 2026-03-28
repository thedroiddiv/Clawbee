package com.thedroiddiv.clawbee.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thedroiddiv.clawbee.shared.data.auth.CredentialValidator
import com.thedroiddiv.clawbee.shared.data.auth.ValidationResult
import com.thedroiddiv.clawbee.shared.domain.auth.AuthRepository
import com.thedroiddiv.clawbee.shared.domain.auth.AutoRefreshInterval
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class UpdateKeyState {
    data object Idle : UpdateKeyState()
    data object Loading : UpdateKeyState()
    data object Success : UpdateKeyState()
    data class Error(val message: String) : UpdateKeyState()
}

class SettingsViewModel(
    private val authRepository: AuthRepository,
    private val credentialValidator: CredentialValidator,
) : ViewModel() {

    private val _claudeKeyMasked = MutableStateFlow(maskedKey(authRepository.getClaudeApiKey()))
    val claudeKeyMasked: StateFlow<String?> = _claudeKeyMasked.asStateFlow()

    private val _isGitHubConnected = MutableStateFlow(authRepository.isGitHubAuthenticated())
    val isGitHubConnected: StateFlow<Boolean> = _isGitHubConnected.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateKeyState>(UpdateKeyState.Idle)
    val updateState: StateFlow<UpdateKeyState> = _updateState.asStateFlow()

    private val _autoRefreshInterval = MutableStateFlow(authRepository.getAutoRefreshInterval())
    val autoRefreshInterval: StateFlow<AutoRefreshInterval> = _autoRefreshInterval.asStateFlow()

    fun setAutoRefreshInterval(interval: AutoRefreshInterval) {
        authRepository.setAutoRefreshInterval(interval)
        _autoRefreshInterval.value = interval
    }

    fun revokeClaudeApiKey() {
        authRepository.clearClaudeApiKey()
        _claudeKeyMasked.value = null
    }

    fun revokeGitHubPat() {
        authRepository.clearGitHubPat()
        _isGitHubConnected.value = false
    }

    fun updateClaudeApiKey(newKey: String) {
        if (newKey.isBlank()) {
            _updateState.value = UpdateKeyState.Error("API key cannot be empty.")
            return
        }
        viewModelScope.launch {
            _updateState.value = UpdateKeyState.Loading
            when (val result = credentialValidator.validateClaudeApiKey(newKey.trim())) {
                is ValidationResult.Success -> {
                    authRepository.saveClaudeApiKey(newKey.trim())
                    _claudeKeyMasked.value = maskedKey(newKey.trim())
                    _updateState.value = UpdateKeyState.Success
                }
                is ValidationResult.Error -> {
                    _updateState.value = UpdateKeyState.Error(result.message)
                }
            }
        }
    }

    fun updateGitHubPat(newPat: String) {
        if (newPat.isBlank()) {
            _updateState.value = UpdateKeyState.Error("Token cannot be empty.")
            return
        }
        viewModelScope.launch {
            _updateState.value = UpdateKeyState.Loading
            when (val result = credentialValidator.validateGitHubPat(newPat.trim())) {
                is ValidationResult.Success -> {
                    authRepository.saveGitHubPat(newPat.trim())
                    _isGitHubConnected.value = true
                    _updateState.value = UpdateKeyState.Success
                }
                is ValidationResult.Error -> {
                    _updateState.value = UpdateKeyState.Error(result.message)
                }
            }
        }
    }

    fun resetUpdateState() {
        _updateState.value = UpdateKeyState.Idle
    }

    private fun maskedKey(key: String?): String? {
        if (key == null || key.length < 8) return key?.let { "••••" }
        return "••••••••${key.takeLast(4)}"
    }
}
