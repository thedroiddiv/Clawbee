package com.thedroiddiv.clawbee.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thedroiddiv.clawbee.shared.data.auth.CredentialValidator
import com.thedroiddiv.clawbee.shared.data.auth.ValidationResult
import com.thedroiddiv.clawbee.shared.domain.auth.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class OnboardingStep { CLAUDE_AUTH, GITHUB_AUTH, CONFIRMATION }

sealed class StepValidationState {
    data object Idle : StepValidationState()
    data object Loading : StepValidationState()
    data object Success : StepValidationState()
    data class Error(val message: String) : StepValidationState()
}

class OnboardingViewModel(
    private val authRepository: AuthRepository,
    private val credentialValidator: CredentialValidator,
) : ViewModel() {

    private val _currentStep = MutableStateFlow(OnboardingStep.CLAUDE_AUTH)
    val currentStep: StateFlow<OnboardingStep> = _currentStep.asStateFlow()

    private val _validationState = MutableStateFlow<StepValidationState>(StepValidationState.Idle)
    val validationState: StateFlow<StepValidationState> = _validationState.asStateFlow()

    fun validateAndSaveClaudeKey(apiKey: String) {
        if (apiKey.isBlank()) {
            _validationState.value = StepValidationState.Error("API key cannot be empty.")
            return
        }
        viewModelScope.launch {
            _validationState.value = StepValidationState.Loading
            when (val result = credentialValidator.validateClaudeApiKey(apiKey.trim())) {
                is ValidationResult.Success -> {
                    authRepository.saveClaudeApiKey(apiKey.trim())
                    _validationState.value = StepValidationState.Success
                    _currentStep.value = OnboardingStep.GITHUB_AUTH
                }
                is ValidationResult.Error -> {
                    _validationState.value = StepValidationState.Error(result.message)
                }
            }
        }
    }

    fun validateAndSaveGitHubPat(pat: String) {
        if (pat.isBlank()) {
            _validationState.value = StepValidationState.Error("Token cannot be empty.")
            return
        }
        viewModelScope.launch {
            _validationState.value = StepValidationState.Loading
            when (val result = credentialValidator.validateGitHubPat(pat.trim())) {
                is ValidationResult.Success -> {
                    authRepository.saveGitHubPat(pat.trim())
                    _validationState.value = StepValidationState.Success
                    _currentStep.value = OnboardingStep.CONFIRMATION
                }
                is ValidationResult.Error -> {
                    _validationState.value = StepValidationState.Error(result.message)
                }
            }
        }
    }

    fun skipGitHub() {
        _validationState.value = StepValidationState.Idle
        _currentStep.value = OnboardingStep.CONFIRMATION
    }

    fun resetValidationState() {
        _validationState.value = StepValidationState.Idle
    }

    fun goBack() {
        _validationState.value = StepValidationState.Idle
        _currentStep.value = when (_currentStep.value) {
            OnboardingStep.GITHUB_AUTH -> OnboardingStep.CLAUDE_AUTH
            OnboardingStep.CONFIRMATION -> OnboardingStep.GITHUB_AUTH
            else -> _currentStep.value
        }
    }
}
