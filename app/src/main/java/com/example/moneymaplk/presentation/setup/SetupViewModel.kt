package com.example.moneymaplk.presentation.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneymaplk.data.repository.FirebaseGoalRepository
import com.example.moneymaplk.data.repository.FirebaseUserRepository
import com.example.moneymaplk.data.repository.GoalRepository
import com.example.moneymaplk.data.repository.UserRepository
import com.example.moneymaplk.domain.calculation.FinanceCalculator
import com.example.moneymaplk.domain.model.CurrencyCode
import com.example.moneymaplk.domain.model.Goal
import com.example.moneymaplk.domain.validation.FinanceValidation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SetupViewModel(
    private val userRepository: UserRepository = FirebaseUserRepository(),
    private val goalRepository: GoalRepository = FirebaseGoalRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetupUiState())
    val uiState: StateFlow<SetupUiState> = _uiState.asStateFlow()

    fun checkAuthenticatedUser() {
        _uiState.update {
            it.copy(shouldReturnToLogin = userRepository.currentUserId == null)
        }
    }

    fun onPreferredCurrencyChange(value: String) {
        if (value == "LKR" || value == "USD") {
            _uiState.update { state ->
                state.copy(
                    preferredCurrency = value,
                    exchangeRateError = null,
                    goalAmountError = null,
                    errorMessage = null
                )
            }
        }
    }

    fun onExchangeRateChange(value: String) {
        _uiState.update {
            it.copy(
                exchangeRateToLkr = value,
                exchangeRateError = null,
                goalAmountError = null,
                errorMessage = null
            )
        }
    }

    fun onCurrentSavingsChange(value: String) {
        _uiState.update {
            it.copy(currentSavings = value, currentSavingsError = null, errorMessage = null)
        }
    }

    fun onMonthlySalaryChange(value: String) {
        _uiState.update {
            it.copy(monthlySalary = value, monthlySalaryError = null, errorMessage = null)
        }
    }

    fun onPlannedSavingsChange(value: String) {
        _uiState.update {
            it.copy(plannedSavingsAllocation = value, plannedSavingsError = null, errorMessage = null)
        }
    }

    fun onSafeToSpendBufferChange(value: String) {
        _uiState.update {
            it.copy(safeToSpendBuffer = value, safeToSpendBufferError = null, errorMessage = null)
        }
    }

    fun onGoalNameChange(value: String) {
        _uiState.update {
            it.copy(goalName = value, goalNameError = null, errorMessage = null)
        }
    }

    fun onGoalAmountChange(value: String) {
        _uiState.update {
            it.copy(
                goalAmount = value,
                goalAmountError = null,
                errorMessage = null
            )
        }
    }

    fun onGoalDeadlineChange(value: String) {
        _uiState.update {
            it.copy(goalDeadline = value, goalDeadlineError = null, errorMessage = null)
        }
    }

    fun saveSetup() {
        val validatedValues = validateSetup() ?: return
        val profile = userRepository.buildCurrentUserProfile(
            defaultCurrency = _uiState.value.preferredCurrency,
            currentSavingsLkr = validatedValues.currentSavingsLkr,
            monthlySalaryLkr = validatedValues.monthlySalaryLkr,
            plannedSavingsAllocationLkr = validatedValues.plannedSavingsLkr,
            safeToSpendBufferLkr = validatedValues.safeToSpendBufferLkr
        )

        if (profile == null) {
            _uiState.update { it.copy(shouldReturnToLogin = true) }
            return
        }

        val goal = Goal(
            goalId = profileGoalId(_uiState.value.goalName),
            userId = profile.uid,
            name = _uiState.value.goalName.trim(),
            targetAmountLkr = validatedValues.goalAmountLkr,
            savedAmountLkr = 0.0,
            deadline = _uiState.value.goalDeadline.trim()
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            userRepository.saveUserProfile(profile.copy(selectedGoalId = goal.goalId))
                .onSuccess {
                    goalRepository.saveDefaultGoal(goal)
                        .onSuccess {
                            _uiState.update {
                                it.copy(isSaving = false, saveSuccess = true, errorMessage = null)
                            }
                        }
                        .onFailure { throwable ->
                            _uiState.update {
                                it.copy(
                                    isSaving = false,
                                    errorMessage = throwable.message ?: "Could not save savings goal."
                                )
                            }
                        }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = throwable.message ?: "Could not save your profile."
                        )
                    }
                }
        }
    }

    fun clearSaveSuccess() {
        _uiState.update { it.copy(saveSuccess = false) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun resetSessionState() {
        _uiState.value = SetupUiState()
    }

    private fun validateSetup(): ValidatedSetupValues? {
        val state = _uiState.value
        val currencyResult = FinanceValidation.validateCurrencyCode(state.preferredCurrency)
        val currency = currencyResult.value ?: CurrencyCode.LKR
        val exchangeRateResult = FinanceValidation.validateExchangeRate(
            currency = currency,
            value = state.exchangeRateToLkr
        )
        val currentSavingsResult = FinanceValidation.validateNonNegativeAmount(state.currentSavings)
        val monthlySalaryResult = FinanceValidation.validatePositiveAmount(state.monthlySalary)
        val plannedSavingsResult = FinanceValidation.validateNonNegativeAmount(state.plannedSavingsAllocation)
        val safeToSpendBufferResult = FinanceValidation.validateNonNegativeAmount(state.safeToSpendBuffer)
        val goalAmountResult = FinanceValidation.validatePositiveAmount(state.goalAmount)

        val exchangeRateError = currencyResult.errorMessage ?: exchangeRateResult.errorMessage
        val currentSavingsError = currentSavingsResult.errorMessage
        val monthlySalaryError = monthlySalaryResult.errorMessage
        val plannedSavingsError = plannedSavingsResult.errorMessage
        val safeToSpendBufferError = safeToSpendBufferResult.errorMessage
        val goalNameError = if (state.goalName.isBlank()) {
            "Goal name is required"
        } else {
            null
        }
        val goalAmountError = goalAmountResult.errorMessage
        val goalDeadlineError = if (state.goalDeadline.isBlank()) {
            "Goal deadline is required"
        } else {
            null
        }

        val safeExchangeRate = exchangeRateResult.value ?: 1.0
        val currentSavingsLkr = FinanceCalculator.convertToLkr(
            originalAmount = currentSavingsResult.value ?: 0.0,
            originalCurrency = currency,
            exchangeRateToLkr = safeExchangeRate
        )
        val monthlySalaryLkr = FinanceCalculator.convertToLkr(
            originalAmount = monthlySalaryResult.value ?: 0.0,
            originalCurrency = currency,
            exchangeRateToLkr = safeExchangeRate
        )
        val plannedSavingsLkr = FinanceCalculator.convertToLkr(
            originalAmount = plannedSavingsResult.value ?: 0.0,
            originalCurrency = currency,
            exchangeRateToLkr = safeExchangeRate
        )
        val safeToSpendBufferLkr = FinanceCalculator.convertToLkr(
            originalAmount = safeToSpendBufferResult.value ?: 0.0,
            originalCurrency = currency,
            exchangeRateToLkr = safeExchangeRate
        )
        val goalAmountLkr = FinanceCalculator.convertToLkr(
            originalAmount = goalAmountResult.value ?: 0.0,
            originalCurrency = currency,
            exchangeRateToLkr = safeExchangeRate
        )
        _uiState.update {
            it.copy(
                exchangeRateError = exchangeRateError,
                currentSavingsError = currentSavingsError,
                monthlySalaryError = monthlySalaryError,
                plannedSavingsError = plannedSavingsError,
                safeToSpendBufferError = safeToSpendBufferError,
                goalNameError = goalNameError,
                goalAmountError = goalAmountError,
                goalDeadlineError = goalDeadlineError,
                errorMessage = null
            )
        }

        return if (
            exchangeRateError == null &&
            currentSavingsError == null &&
            monthlySalaryError == null &&
            plannedSavingsError == null &&
            safeToSpendBufferError == null &&
            goalNameError == null &&
            goalAmountError == null &&
            goalDeadlineError == null
        ) {
            ValidatedSetupValues(
                currentSavingsLkr = currentSavingsLkr,
                monthlySalaryLkr = monthlySalaryLkr,
                plannedSavingsLkr = plannedSavingsLkr,
                safeToSpendBufferLkr = safeToSpendBufferLkr,
                goalAmountLkr = goalAmountLkr
            )
        } else {
            null
        }
    }

    private fun profileGoalId(goalName: String): String {
        return goalName.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "default-goal" }
    }

}

private data class ValidatedSetupValues(
    val currentSavingsLkr: Double,
    val monthlySalaryLkr: Double,
    val plannedSavingsLkr: Double,
    val safeToSpendBufferLkr: Double,
    val goalAmountLkr: Double
)
